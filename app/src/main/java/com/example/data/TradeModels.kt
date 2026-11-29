package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

enum class AssetCategory(
    val displayName: String,
    val shortTag: String,
    val defaultSymbol: String,
    val presets: List<String>,
    val sizeUnitLabel: String,
    val defaultLotSize: Double
) {
    GOLD(
        displayName = "Gold",
        shortTag = "GOLD",
        defaultSymbol = "XAU/USD",
        presets = listOf("XAU/USD", "XAU/EUR", "XAU/GBP"),
        sizeUnitLabel = "Lots (100 oz/lot)",
        defaultLotSize = 0.10
    ),
    SILVER(
        displayName = "Silver",
        shortTag = "SILVER",
        defaultSymbol = "XAG/USD",
        presets = listOf("XAG/USD", "XAG/EUR"),
        sizeUnitLabel = "Lots (5,000 oz/lot)",
        defaultLotSize = 0.10
    ),
    FOREX(
        displayName = "Currency Pair",
        shortTag = "FOREX",
        defaultSymbol = "EUR/USD",
        presets = listOf("EUR/USD", "GBP/USD", "USD/JPY", "GBP/JPY", "AUD/USD", "USD/CHF", "USD/CAD"),
        sizeUnitLabel = "Lots (100k units/lot)",
        defaultLotSize = 0.10
    ),
    CRYPTO(
        displayName = "Crypto Coin",
        shortTag = "CRYPTO",
        defaultSymbol = "BTC/USD",
        presets = listOf("BTC/USD", "ETH/USD", "SOL/USD", "XRP/USD", "BNB/USD"),
        sizeUnitLabel = "Coins / Units",
        defaultLotSize = 0.10
    );

    companion object {
        fun fromRaw(raw: String): AssetCategory =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: GOLD
    }
}

enum class TradeDirection(val displayName: String, val badge: String) {
    LONG("Buy / Long", "LONG"),
    SHORT("Sell / Short", "SHORT");

    companion object {
        fun fromRaw(raw: String): TradeDirection =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: LONG
    }
}

enum class TradeOutcome(val displayName: String) {
    PROFIT("Profit"),
    LOSS("Loss"),
    BREAKEVEN("Breakeven");

    companion object {
        fun fromRaw(raw: String): TradeOutcome =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PROFIT
    }
}

@Keep
@IgnoreExtraProperties
data class TradeEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val assetCategory: String = AssetCategory.GOLD.name,
    val symbol: String = "XAU/USD",
    val direction: String = TradeDirection.LONG.name,
    val entryPrice: Double = 0.0,
    val exitPrice: Double = 0.0,
    val stopLoss: Double = 0.0,
    val lotSize: Double = 0.10,
    val calculatedProfit: Double = 0.0,
    val riskRewardRatio: Double = 0.0,
    val outcome: String = TradeOutcome.PROFIT.name,
    val durationMinutes: Long = 0L,
    val tradeDate: String = "",
    val tradeMonth: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: AssetCategory get() = AssetCategory.fromRaw(assetCategory)
    val directionEnum: TradeDirection get() = TradeDirection.fromRaw(direction)
    val outcomeEnum: TradeOutcome get() = TradeOutcome.fromRaw(outcome)
}

data class TradeDraft(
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
    val outcome: TradeOutcome,
    val durationMinutes: Long,
    val tradeDate: String,
    val tradeMonth: String,
    val notes: String
)

data class TradeCalculationResult(
    val priceDiff: Double,
    val riskDistance: Double,
    val calculatedProfit: Double,
    val riskRewardRatio: Double,
    val rMultiple: Double,
    val suggestedOutcome: TradeOutcome,
    val moveDisplay: String
)

data class CategoryPerformance(
    val category: AssetCategory,
    val tradeCount: Int,
    val winCount: Int,
    val lossCount: Int,
    val netProfit: Double,
    val avgRiskReward: Double
) {
    val winRate: Double
        get() = if (tradeCount > 0) (winCount.toDouble() / tradeCount) * 100.0 else 0.0
}

data class EquityPoint(
    val label: String,
    val cumulativeProfit: Double,
    val tradeProfit: Double
)

data class MonthlyStats(
    val monthKey: String,
    val totalTrades: Int,
    val winCount: Int,
    val lossCount: Int,
    val breakevenCount: Int,
    val winRate: Double,
    val netProfit: Double,
    val grossProfit: Double,
    val grossLoss: Double,
    val avgRiskReward: Double,
    val totalDurationMinutes: Long,
    val avgDurationMinutes: Long,
    val avgWinDurationMinutes: Long,
    val avgLossDurationMinutes: Long,
    val bestTrade: TradeEntry?,
    val worstTrade: TradeEntry?,
    val categoryBreakdown: List<CategoryPerformance>,
    val equityCurve: List<EquityPoint>
)

object TradeCalculator {

    fun inferDirection(entryPrice: Double, stopLoss: Double): TradeDirection? {
        if (entryPrice <= 0.0 || stopLoss <= 0.0 || entryPrice == stopLoss) return null
        return if (stopLoss < entryPrice) TradeDirection.LONG else TradeDirection.SHORT
    }

    fun calculateMetrics(
        category: AssetCategory,
        symbol: String,
        direction: TradeDirection,
        entryPrice: Double,
        exitPrice: Double,
        stopLoss: Double,
        lotSize: Double
    ): TradeCalculationResult {
        val safeLot = if (lotSize > 0.0) lotSize else category.defaultLotSize
        val priceDiff = when (direction) {
            TradeDirection.LONG -> exitPrice - entryPrice
            TradeDirection.SHORT -> entryPrice - exitPrice
        }
        val riskDistance = abs(entryPrice - stopLoss)
        val riskRewardRatio = if (riskDistance > 1e-9) {
            ((abs(priceDiff) / riskDistance) * 100.0).roundToInt() / 100.0
        } else {
            0.0
        }
        val rMultiple = if (riskDistance > 1e-9) {
            priceDiff / riskDistance
        } else {
            0.0
        }

        val rawProfit = when (category) {
            AssetCategory.GOLD -> priceDiff * safeLot * 100.0
            AssetCategory.SILVER -> priceDiff * safeLot * 5000.0
            AssetCategory.FOREX -> {
                val normalized = symbol.uppercase(Locale.US)
                if (normalized.endsWith("JPY") && exitPrice > 0.0) {
                    (priceDiff * safeLot * 100_000.0) / exitPrice
                } else {
                    priceDiff * safeLot * 100_000.0
                }
            }
            AssetCategory.CRYPTO -> priceDiff * safeLot
        }
        val roundedProfit = (rawProfit * 100.0).roundToInt() / 100.0

        val suggestedOutcome = when {
            roundedProfit > 0.005 -> TradeOutcome.PROFIT
            roundedProfit < -0.005 -> TradeOutcome.LOSS
            else -> TradeOutcome.BREAKEVEN
        }

        val moveDisplay = formatPriceMove(category, symbol, priceDiff)

        return TradeCalculationResult(
            priceDiff = priceDiff,
            riskDistance = riskDistance,
            calculatedProfit = roundedProfit,
            riskRewardRatio = riskRewardRatio,
            rMultiple = rMultiple,
            suggestedOutcome = suggestedOutcome,
            moveDisplay = moveDisplay
        )
    }

    fun alignProfitWithOutcome(calculatedProfit: Double, outcome: TradeOutcome): Double {
        val magnitude = abs(calculatedProfit)
        return when (outcome) {
            TradeOutcome.PROFIT -> magnitude
            TradeOutcome.LOSS -> -magnitude
            TradeOutcome.BREAKEVEN -> 0.0
        }
    }

    fun formatPriceMove(category: AssetCategory, symbol: String, diff: Double): String {
        val sign = if (diff >= 0) "+" else "-"
        val absDiff = abs(diff)
        return when (category) {
            AssetCategory.FOREX -> {
                val isJpy = symbol.uppercase(Locale.US).contains("JPY")
                val pips = if (isJpy) absDiff * 100.0 else absDiff * 10_000.0
                "$sign${String.format(Locale.US, "%.1f", pips)} pips"
            }
            AssetCategory.GOLD, AssetCategory.SILVER -> {
                "$sign${String.format(Locale.US, "%.2f", absDiff)} pts"
            }
            AssetCategory.CRYPTO -> {
                val decimals = if (absDiff >= 10.0) 2 else 4
                "$sign${String.format(Locale.US, "%.${decimals}f", absDiff)} pts"
            }
        }
    }

    fun formatCurrency(amount: Double, includeSign: Boolean = true): String {
        val formatter = DecimalFormat("#,##0.00")
        val absVal = formatter.format(abs(amount))
        return when {
            amount > 0.005 -> if (includeSign) "+$$absVal" else "$$absVal"
            amount < -0.005 -> "-$$absVal"
            else -> "$0.00"
        }
    }

    fun formatPrice(category: AssetCategory, symbol: String, price: Double): String {
        val decimals = when (category) {
            AssetCategory.FOREX -> if (symbol.uppercase(Locale.US).contains("JPY")) 3 else 5
            AssetCategory.GOLD -> 2
            AssetCategory.SILVER -> 3
            AssetCategory.CRYPTO -> when {
                price >= 100.0 -> 2
                price >= 1.0 -> 3
                else -> 5
            }
        }
        return String.format(Locale.US, "%.${decimals}f", price)
    }

    fun formatRiskReward(ratio: Double): String {
        return "1 : ${String.format(Locale.US, "%.2f", ratio)}"
    }

    fun formatDuration(totalMinutes: Long): String {
        if (totalMinutes <= 0L) return "0m"
        val days = totalMinutes / (24 * 60)
        val hours = (totalMinutes % (24 * 60)) / 60
        val mins = totalMinutes % 60
        return buildString {
            if (days > 0) append("${days}d ")
            if (hours > 0) append("${hours}h ")
            if (mins > 0 || (days == 0L && hours == 0L)) append("${mins}m")
        }.trim()
    }

    fun todayDateString(): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return fmt.format(Date())
    }

    fun currentMonthKey(): String {
        val fmt = SimpleDateFormat("yyyy-MM", Locale.US)
        return fmt.format(Date())
    }

    fun monthKeyFromDate(tradeDate: String): String {
        return if (tradeDate.length >= 7) tradeDate.substring(0, 7) else currentMonthKey()
    }

    fun shiftMonthKey(monthKey: String, deltaMonths: Int): String {
        return try {
            val fmt = SimpleDateFormat("yyyy-MM", Locale.US)
            val parsed = fmt.parse(monthKey) ?: Date()
            val cal = Calendar.getInstance().apply {
                time = parsed
                add(Calendar.MONTH, deltaMonths)
            }
            fmt.format(cal.time)
        } catch (_: Exception) {
            currentMonthKey()
        }
    }

    fun formatMonthDisplay(monthKey: String): String {
        return try {
            val inFmt = SimpleDateFormat("yyyy-MM", Locale.US)
            val outFmt = SimpleDateFormat("MMMM yyyy", Locale.US)
            val date = inFmt.parse(monthKey) ?: Date()
            outFmt.format(date)
        } catch (_: Exception) {
            monthKey
        }
    }

    fun formatDateHeader(tradeDate: String): String {
        return try {
            val inFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val outFmt = SimpleDateFormat("EEEE, MMM d", Locale.US)
            val date = inFmt.parse(tradeDate) ?: return tradeDate
            outFmt.format(date)
        } catch (_: Exception) {
            tradeDate
        }
    }

    fun computeMonthlyStats(monthKey: String, trades: List<TradeEntry>): MonthlyStats {
        val sortedChronological = trades.sortedWith(
            compareBy<TradeEntry> { it.tradeDate }
                .thenBy { it.createdAt?.seconds ?: 0L }
        )

        val winTrades = sortedChronological.filter { it.outcomeEnum == TradeOutcome.PROFIT }
        val lossTrades = sortedChronological.filter { it.outcomeEnum == TradeOutcome.LOSS }
        val breakevenTrades = sortedChronological.filter { it.outcomeEnum == TradeOutcome.BREAKEVEN }

        val totalTrades = sortedChronological.size
        val winRate = if (totalTrades > 0) (winTrades.size.toDouble() / totalTrades) * 100.0 else 0.0
        val netProfit = sortedChronological.sumOf { it.calculatedProfit }
        val grossProfit = winTrades.sumOf { abs(it.calculatedProfit) }
        val grossLoss = lossTrades.sumOf { abs(it.calculatedProfit) }
        val avgRr = if (totalTrades > 0) sortedChronological.map { it.riskRewardRatio }.average() else 0.0
        val totalDuration = sortedChronological.sumOf { it.durationMinutes }
        val avgDuration = if (totalTrades > 0) totalDuration / totalTrades else 0L
        val avgWinDuration = if (winTrades.isNotEmpty()) winTrades.sumOf { it.durationMinutes } / winTrades.size else 0L
        val avgLossDuration = if (lossTrades.isNotEmpty()) lossTrades.sumOf { it.durationMinutes } / lossTrades.size else 0L

        val bestTrade = sortedChronological.maxByOrNull { it.calculatedProfit }
        val worstTrade = sortedChronological.minByOrNull { it.calculatedProfit }

        val breakdown = AssetCategory.entries.map { cat ->
            val catTrades = sortedChronological.filter { it.categoryEnum == cat }
            CategoryPerformance(
                category = cat,
                tradeCount = catTrades.size,
                winCount = catTrades.count { it.outcomeEnum == TradeOutcome.PROFIT },
                lossCount = catTrades.count { it.outcomeEnum == TradeOutcome.LOSS },
                netProfit = catTrades.sumOf { it.calculatedProfit },
                avgRiskReward = if (catTrades.isNotEmpty()) catTrades.map { it.riskRewardRatio }.average() else 0.0
            )
        }

        var runningTotal = 0.0
        val curve = sortedChronological.mapIndexed { index, entry ->
            runningTotal += entry.calculatedProfit
            val shortDay = if (entry.tradeDate.length >= 10) entry.tradeDate.substring(5) else "#${index + 1}"
            EquityPoint(
                label = shortDay,
                cumulativeProfit = runningTotal,
                tradeProfit = entry.calculatedProfit
            )
        }

        return MonthlyStats(
            monthKey = monthKey,
            totalTrades = totalTrades,
            winCount = winTrades.size,
            lossCount = lossTrades.size,
            breakevenCount = breakevenTrades.size,
            winRate = winRate,
            netProfit = netProfit,
            grossProfit = grossProfit,
            grossLoss = grossLoss,
            avgRiskReward = avgRr,
            totalDurationMinutes = totalDuration,
            avgDurationMinutes = avgDuration,
            avgWinDurationMinutes = avgWinDuration,
            avgLossDurationMinutes = avgLossDuration,
            bestTrade = bestTrade,
            worstTrade = worstTrade,
            categoryBreakdown = breakdown,
            equityCurve = curve
        )
    }
}
