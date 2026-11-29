package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CategoryPerformance
import com.example.data.MonthlyStats
import com.example.data.TradeCalculator
import com.example.ui.components.EquityCurveCanvas
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalAurumColors
import java.util.Locale

@Composable
fun AnalyticsTab(
    selectedMonthKey: String,
    stats: MonthlyStats,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    modifier: Modifier = Modifier
) {
    val aurum = LocalAurumColors.current

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "analytics_month_selector") {
            MonthSelectorBar(
                monthKey = selectedMonthKey,
                onPrevMonth = onPrevMonth,
                onNextMonth = onNextMonth
            )
        }

        // Cumulative Equity Curve Card
        item(key = "equity_curve_card") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, aurum.goldBorder)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "CUMULATIVE EQUITY CURVE",
                                style = MaterialTheme.typography.labelSmall,
                                color = aurum.goldAccent
                            )
                            Text(
                                text = TradeCalculator.formatMonthDisplay(selectedMonthKey),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = TradeCalculator.formatCurrency(stats.netProfit),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (stats.netProfit >= 0) aurum.profit else aurum.loss
                        )
                    }

                    EquityCurveCanvas(
                        points = stats.equityCurve,
                        netProfit = stats.netProfit
                    )
                }
            }
        }

        // Win/Loss Distribution & Hold Duration Insights
        item(key = "win_loss_duration") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "OUTCOME & HOLD TIME DISCIPLINE",
                        style = MaterialTheme.typography.labelSmall,
                        color = aurum.goldAccent
                    )

                    // Stacked proportional win/loss/BE bar
                    val total = stats.totalTrades.coerceAtLeast(1)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        if (stats.winCount > 0) {
                            Box(
                                modifier = Modifier
                                    .weight(stats.winCount.toFloat() / total)
                                    .fillMaxSize()
                                    .background(aurum.profit)
                            )
                        }
                        if (stats.breakevenCount > 0) {
                            Box(
                                modifier = Modifier
                                    .weight(stats.breakevenCount.toFloat() / total)
                                    .fillMaxSize()
                                    .background(aurum.breakeven)
                            )
                        }
                        if (stats.lossCount > 0) {
                            Box(
                                modifier = Modifier
                                    .weight(stats.lossCount.toFloat() / total)
                                    .fillMaxSize()
                                    .background(aurum.loss)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Profit: ${stats.winCount}",
                            style = MaterialTheme.typography.labelMedium,
                            color = aurum.profit
                        )
                        Text(
                            text = "Breakeven: ${stats.breakevenCount}",
                            style = MaterialTheme.typography.labelMedium,
                            color = aurum.breakeven
                        )
                        Text(
                            text = "Loss: ${stats.lossCount}",
                            style = MaterialTheme.typography.labelMedium,
                            color = aurum.loss
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AnalyticsSmallTile(
                            title = "AVG WIN HOLD",
                            value = TradeCalculator.formatDuration(stats.avgWinDurationMinutes),
                            valueColor = aurum.profit,
                            modifier = Modifier.weight(1f)
                        )
                        AnalyticsSmallTile(
                            title = "AVG LOSS HOLD",
                            value = TradeCalculator.formatDuration(stats.avgLossDurationMinutes),
                            valueColor = aurum.loss,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AnalyticsSmallTile(
                            title = "BEST TRADE",
                            value = stats.bestTrade?.let {
                                "${it.symbol} ${TradeCalculator.formatCurrency(it.calculatedProfit)}"
                            } ?: "--",
                            valueColor = aurum.profit,
                            modifier = Modifier.weight(1f)
                        )
                        AnalyticsSmallTile(
                            title = "WORST TRADE",
                            value = stats.worstTrade?.let {
                                "${it.symbol} ${TradeCalculator.formatCurrency(it.calculatedProfit)}"
                            } ?: "--",
                            valueColor = aurum.loss,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Performance by Market (Gold, Silver, Forex, Crypto)
        item(key = "market_breakdown_header") {
            Text(
                text = "PERFORMANCE BY ASSET CLASS",
                style = MaterialTheme.typography.labelSmall,
                color = aurum.goldAccent,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        items(stats.categoryBreakdown.size, key = { idx -> stats.categoryBreakdown[idx].category.name }) { idx ->
            CategoryPerformanceCard(perf = stats.categoryBreakdown[idx])
        }
    }
}

@Composable
private fun AnalyticsSmallTile(
    title: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.background.copy(alpha = 0.65f)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = valueColor
            )
        }
    }
}

@Composable
private fun CategoryPerformanceCard(perf: CategoryPerformance) {
    val aurum = LocalAurumColors.current
    val tint = categoryColor(perf.category)
    val pnlColor = when {
        perf.netProfit > 0.005 -> aurum.profit
        perf.netProfit < -0.005 -> aurum.loss
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = perf.category.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    color = tint
                )
                Text(
                    text = "${perf.tradeCount} trades • ${String.format(Locale.US, "%.0f", perf.winRate)}% win • R:R ${TradeCalculator.formatRiskReward(perf.avgRiskReward)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = TradeCalculator.formatCurrency(perf.netProfit),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = pnlColor
            )
        }
    }
}
