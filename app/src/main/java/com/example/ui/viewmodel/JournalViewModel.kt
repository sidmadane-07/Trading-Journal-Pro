package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AssetCategory
import com.example.data.TradeCalculator
import com.example.data.TradeDirection
import com.example.data.TradeDraft
import com.example.data.TradeEntry
import com.example.data.TradeOutcome
import com.example.data.TradeRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface TradesUiState {
    data object Loading : TradesUiState
    data class Success(val trades: List<TradeEntry>) : TradesUiState
    data class Error(val message: String) : TradesUiState
}

enum class JournalTabRoute {
    JOURNAL,
    ANALYTICS,
    REPORTS
}

data class PendingPostTradeReview(
    val editingTradeId: String? = null,
    val assetCategory: AssetCategory,
    val symbol: String,
    val direction: TradeDirection,
    val entryPrice: Double,
    val exitPrice: Double,
    val stopLoss: Double,
    val lotSize: Double,
    val calculatedProfit: Double,
    val riskRewardRatio: Double,
    val suggestedOutcome: TradeOutcome,
    val moveDisplay: String,
    val initialDurationMinutes: Long = 60L,
    val tradeDate: String,
    val tradeMonth: String,
    val notes: String,
    val isQuickReviewOnly: Boolean = false
)

data class GeneratedReportRecord(
    val monthKey: String,
    val fileName: String,
    val filePath: String,
    val tradeCount: Int,
    val netProfit: Double,
    val generatedAtLabel: String
)

data class JournalScreenState(
    val activeTab: JournalTabRoute = JournalTabRoute.JOURNAL,
    val selectedMonthKey: String = TradeCalculator.currentMonthKey(),
    val selectedCategoryFilter: AssetCategory? = null,
    val isTradeFormVisible: Boolean = false,
    val editingTrade: TradeEntry? = null,
    val pendingReview: PendingPostTradeReview? = null,
    val inspectedTrade: TradeEntry? = null,
    val isSaving: Boolean = false,
    val snackbarMessage: String? = null,
    val generatedReports: List<GeneratedReportRecord> = emptyList()
)

class JournalViewModel(
    private val repository: TradeRepository,
    private val currentUserId: String
) : ViewModel() {

    val tradesState: StateFlow<TradesUiState> = repository.observeTrades(currentUserId)
        .map<List<TradeEntry>, TradesUiState> { TradesUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing trades", rootError)
            emit(TradesUiState.Error(rootError.message ?: "Unable to sync your trading journal."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = TradesUiState.Loading
        )

    private val _screenState = MutableStateFlow(JournalScreenState())
    val screenState: StateFlow<JournalScreenState> = _screenState.asStateFlow()

    fun selectTab(tab: JournalTabRoute) {
        _screenState.update { it.copy(activeTab = tab) }
    }

    fun selectMonth(monthKey: String) {
        _screenState.update { it.copy(selectedMonthKey = monthKey) }
    }

    fun shiftMonth(delta: Int) {
        _screenState.update { state ->
            state.copy(selectedMonthKey = TradeCalculator.shiftMonthKey(state.selectedMonthKey, delta))
        }
    }

    fun selectCategoryFilter(category: AssetCategory?) {
        _screenState.update { it.copy(selectedCategoryFilter = category) }
    }

    fun openNewTradeForm() {
        _screenState.update {
            it.copy(
                isTradeFormVisible = true,
                editingTrade = null,
                inspectedTrade = null
            )
        }
    }

    fun openEditTradeForm(trade: TradeEntry) {
        _screenState.update {
            it.copy(
                isTradeFormVisible = true,
                editingTrade = trade,
                inspectedTrade = null
            )
        }
    }

    fun closeTradeForm() {
        _screenState.update { it.copy(isTradeFormVisible = false, editingTrade = null) }
    }

    fun inspectTrade(trade: TradeEntry) {
        _screenState.update { it.copy(inspectedTrade = trade) }
    }

    fun closeInspectedTrade() {
        _screenState.update { it.copy(inspectedTrade = null) }
    }

    fun openQuickOutcomeReview(trade: TradeEntry) {
        val calc = TradeCalculator.calculateMetrics(
            category = trade.categoryEnum,
            symbol = trade.symbol,
            direction = trade.directionEnum,
            entryPrice = trade.entryPrice,
            exitPrice = trade.exitPrice,
            stopLoss = trade.stopLoss,
            lotSize = trade.lotSize
        )
        _screenState.update {
            it.copy(
                inspectedTrade = null,
                pendingReview = PendingPostTradeReview(
                    editingTradeId = trade.id,
                    assetCategory = trade.categoryEnum,
                    symbol = trade.symbol,
                    direction = trade.directionEnum,
                    entryPrice = trade.entryPrice,
                    exitPrice = trade.exitPrice,
                    stopLoss = trade.stopLoss,
                    lotSize = trade.lotSize,
                    calculatedProfit = trade.calculatedProfit,
                    riskRewardRatio = trade.riskRewardRatio,
                    suggestedOutcome = trade.outcomeEnum,
                    moveDisplay = calc.moveDisplay,
                    initialDurationMinutes = trade.durationMinutes.coerceAtLeast(1L),
                    tradeDate = trade.tradeDate,
                    tradeMonth = trade.tradeMonth,
                    notes = trade.notes,
                    isQuickReviewOnly = true
                )
            )
        }
    }

    fun proceedToPostTradeReview(review: PendingPostTradeReview) {
        _screenState.update {
            it.copy(
                isTradeFormVisible = false,
                editingTrade = null,
                pendingReview = review
            )
        }
    }

    fun dismissPostTradeReview() {
        _screenState.update { it.copy(pendingReview = null) }
    }

    fun confirmAndSaveTrade(
        review: PendingPostTradeReview,
        confirmedOutcome: TradeOutcome,
        durationMinutes: Long,
        notes: String
    ) {
        viewModelScope.launch {
            _screenState.update { it.copy(isSaving = true) }
            val alignedProfit = TradeCalculator.alignProfitWithOutcome(
                review.calculatedProfit,
                confirmedOutcome
            )

            val result = if (review.editingTradeId != null && review.isQuickReviewOnly) {
                repository.updateOutcomeAndDuration(
                    tradeId = review.editingTradeId,
                    outcome = confirmedOutcome,
                    calculatedProfit = alignedProfit,
                    durationMinutes = durationMinutes,
                    notes = notes
                )
            } else {
                val draft = TradeDraft(
                    editingTradeId = review.editingTradeId,
                    assetCategory = review.assetCategory,
                    symbol = review.symbol,
                    direction = review.direction,
                    entryPrice = review.entryPrice,
                    exitPrice = review.exitPrice,
                    stopLoss = review.stopLoss,
                    lotSize = review.lotSize,
                    calculatedProfit = alignedProfit,
                    riskRewardRatio = review.riskRewardRatio,
                    outcome = confirmedOutcome,
                    durationMinutes = durationMinutes,
                    tradeDate = review.tradeDate,
                    tradeMonth = review.tradeMonth,
                    notes = notes
                )
                if (review.editingTradeId != null) {
                    repository.updateTrade(review.editingTradeId, draft)
                } else {
                    repository.addTrade(draft)
                }
            }

            result.fold(
                onSuccess = {
                    val actionLabel = if (review.editingTradeId != null) "updated" else "logged"
                    _screenState.update {
                        it.copy(
                            isSaving = false,
                            pendingReview = null,
                            selectedMonthKey = review.tradeMonth,
                            snackbarMessage = "${review.symbol} trade $actionLabel (${confirmedOutcome.displayName} • ${TradeCalculator.formatDuration(durationMinutes)})"
                        )
                    }
                },
                onFailure = { err ->
                    _screenState.update {
                        it.copy(
                            isSaving = false,
                            snackbarMessage = err.localizedMessage ?: "Could not save trade entry."
                        )
                    }
                }
            )
        }
    }

    fun deleteTrade(trade: TradeEntry) {
        viewModelScope.launch {
            _screenState.update { it.copy(isSaving = true, inspectedTrade = null) }
            repository.deleteTrade(trade.id).fold(
                onSuccess = {
                    _screenState.update {
                        it.copy(
                            isSaving = false,
                            snackbarMessage = "Removed ${trade.symbol} entry from journal"
                        )
                    }
                },
                onFailure = { err ->
                    _screenState.update {
                        it.copy(
                            isSaving = false,
                            snackbarMessage = err.localizedMessage ?: "Failed to delete trade entry."
                        )
                    }
                }
            )
        }
    }

    fun recordGeneratedReport(record: GeneratedReportRecord) {
        _screenState.update { state ->
            val updated = listOf(record) + state.generatedReports.filterNot { it.monthKey == record.monthKey }
            state.copy(
                generatedReports = updated.take(12),
                snackbarMessage = "Generated ${record.fileName}"
            )
        }
    }

    fun showMessage(message: String) {
        _screenState.update { it.copy(snackbarMessage = message) }
    }

    fun clearSnackbar() {
        _screenState.update { it.copy(snackbarMessage = null) }
    }

    private companion object {
        const val TAG = "JournalViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
