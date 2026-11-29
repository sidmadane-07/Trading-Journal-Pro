package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class TradeRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun tradesCollection(uid: String) =
        db.collection("users").document(uid).collection("trades")

    fun observeTrades(userId: String): Flow<List<TradeEntry>> = flow {
        require(userId.isNotBlank()) { "Authenticated user ID is required" }
        val path = "users/$userId/trades"
        emitAll(
            tradesCollection(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        TradeEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareByDescending<TradeEntry> { it.tradeDate }
                            .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    private fun validateDraft(draft: TradeDraft) {
        val trimmedSymbol = draft.symbol.trim()
        require(trimmedSymbol.length in 1..24) { "Instrument symbol must be between 1 and 24 characters." }
        require(draft.entryPrice > 0.0 && draft.entryPrice <= 1_000_000_000.0) { "Entry price must be greater than 0." }
        require(draft.exitPrice > 0.0 && draft.exitPrice <= 1_000_000_000.0) { "Exit price must be greater than 0." }
        require(draft.stopLoss > 0.0 && draft.stopLoss <= 1_000_000_000.0) { "Stop-loss level must be greater than 0." }
        require(draft.lotSize > 0.0 && draft.lotSize <= 1_000_000.0) { "Position size must be greater than 0." }
        require(draft.calculatedProfit in -1_000_000_000.0..1_000_000_000.0) { "Calculated P/L out of bounds." }
        require(draft.riskRewardRatio in 0.0..10_000.0) { "Risk-reward ratio out of bounds." }
        require(draft.durationMinutes in 0L..525_600L) { "Duration must be between 0 and 525,600 minutes." }
        require(Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$").matches(draft.tradeDate)) { "Invalid trade date format." }
        require(Regex("^[0-9]{4}-[0-9]{2}$").matches(draft.tradeMonth)) { "Invalid trade month format." }
        require(draft.notes.trim().length <= 1000) { "Notes must be 1,000 characters or fewer." }
    }

    suspend fun addTrade(draft: TradeDraft): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/trades"
        return try {
            val uid = requireUserId()
            validateDraft(draft)
            val docRef = tradesCollection(uid).document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "assetCategory" to draft.assetCategory.name,
                "symbol" to draft.symbol.trim().uppercase(),
                "direction" to draft.direction.name,
                "entryPrice" to draft.entryPrice,
                "exitPrice" to draft.exitPrice,
                "stopLoss" to draft.stopLoss,
                "lotSize" to draft.lotSize,
                "calculatedProfit" to draft.calculatedProfit,
                "riskRewardRatio" to draft.riskRewardRatio,
                "outcome" to draft.outcome.name,
                "durationMinutes" to draft.durationMinutes,
                "tradeDate" to draft.tradeDate,
                "tradeMonth" to draft.tradeMonth,
                "notes" to draft.notes.trim(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateTrade(tradeId: String, draft: TradeDraft): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/trades/$tradeId"
        return try {
            val uid = requireUserId()
            require(tradeId.isNotBlank()) { "Trade ID must not be blank for update." }
            validateDraft(draft)
            val docRef = tradesCollection(uid).document(tradeId)
            docPath = docRef.path
            val updates = mapOf(
                "assetCategory" to draft.assetCategory.name,
                "symbol" to draft.symbol.trim().uppercase(),
                "direction" to draft.direction.name,
                "entryPrice" to draft.entryPrice,
                "exitPrice" to draft.exitPrice,
                "stopLoss" to draft.stopLoss,
                "lotSize" to draft.lotSize,
                "calculatedProfit" to draft.calculatedProfit,
                "riskRewardRatio" to draft.riskRewardRatio,
                "outcome" to draft.outcome.name,
                "durationMinutes" to draft.durationMinutes,
                "tradeDate" to draft.tradeDate,
                "tradeMonth" to draft.tradeMonth,
                "notes" to draft.notes.trim(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateOutcomeAndDuration(
        tradeId: String,
        outcome: TradeOutcome,
        calculatedProfit: Double,
        durationMinutes: Long,
        notes: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/trades/$tradeId"
        return try {
            val uid = requireUserId()
            require(tradeId.isNotBlank()) { "Trade ID must not be blank for review update." }
            require(durationMinutes in 0L..525_600L) { "Duration must be between 0 and 525,600 minutes." }
            require(notes.trim().length <= 1000) { "Notes must be 1,000 characters or fewer." }
            val docRef = tradesCollection(uid).document(tradeId)
            docPath = docRef.path
            val updates = mapOf(
                "outcome" to outcome.name,
                "calculatedProfit" to calculatedProfit,
                "durationMinutes" to durationMinutes,
                "notes" to notes.trim(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteTrade(tradeId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/trades/$tradeId"
        return try {
            val uid = requireUserId()
            require(tradeId.isNotBlank()) { "Trade ID must not be blank for delete." }
            val docRef = tradesCollection(uid).document(tradeId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
