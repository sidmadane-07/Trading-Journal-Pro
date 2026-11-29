package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AssetCategory
import com.example.data.MonthlyStats
import com.example.data.TradeCalculator
import com.example.data.TradeDirection
import com.example.data.TradeEntry
import com.example.data.TradeOutcome
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalAurumColors
import java.util.Locale

@Composable
fun JournalTab(
    selectedMonthKey: String,
    monthStats: MonthlyStats,
    filteredTrades: List<TradeEntry>,
    selectedCategory: AssetCategory?,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectCategory: (AssetCategory?) -> Unit,
    onTradeClick: (TradeEntry) -> Unit,
    onAddTradeClick: () -> Unit,
    onOpenMonthlyPdf: () -> Unit,
    modifier: Modifier = Modifier
) {
    val aurum = LocalAurumColors.current
    val groupedByDay = remember(filteredTrades) {
        filteredTrades.groupBy { it.tradeDate }.entries.sortedByDescending { it.key }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Month Selector Pill
        item(key = "month_selector") {
            MonthSelectorBar(
                monthKey = selectedMonthKey,
                onPrevMonth = onPrevMonth,
                onNextMonth = onNextMonth
            )
        }

        // Hero Monthly Net P/L & Edge Summary Card
        item(key = "hero_summary") {
            MonthlyHeroSummaryCard(
                stats = monthStats,
                onOpenMonthlyPdf = onOpenMonthlyPdf
            )
        }

        // Asset Category Filter Chips
        item(key = "category_filters") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CategoryFilterPill(
                    label = "All Markets",
                    selected = selectedCategory == null,
                    accentColor = aurum.goldAccent,
                    onClick = { onSelectCategory(null) },
                    testTag = "filter_all"
                )
                AssetCategory.entries.forEach { cat ->
                    CategoryFilterPill(
                        label = cat.displayName,
                        selected = selectedCategory == cat,
                        accentColor = categoryColor(cat),
                        onClick = { onSelectCategory(if (selectedCategory == cat) null else cat) },
                        testTag = "filter_${cat.name.lowercase()}"
                    )
                }
            }
        }

        if (groupedByDay.isEmpty()) {
            item(key = "empty_state") {
                EmptyJournalStateCard(
                    monthKey = selectedMonthKey,
                    hasFilter = selectedCategory != null,
                    onClearFilter = { onSelectCategory(null) },
                    onAddTradeClick = onAddTradeClick
                )
            }
        } else {
            groupedByDay.forEach { (dateKey, dayTrades) ->
                val dayNet = dayTrades.sumOf { it.calculatedProfit }
                item(key = "day_header_$dateKey") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp, bottom = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = TradeCalculator.formatDateHeader(dateKey).uppercase(Locale.US),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Day ${TradeCalculator.formatCurrency(dayNet)}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = when {
                                    dayNet > 0.005 -> aurum.profit
                                    dayNet < -0.005 -> aurum.loss
                                    else -> aurum.breakeven
                                }
                            )
                        )
                    }
                }

                items(
                    items = dayTrades,
                    key = { it.id.ifBlank { "${it.tradeDate}_${it.symbol}_${it.entryPrice}_${it.exitPrice}" } }
                ) { trade ->
                    TradeLedgerCard(
                        trade = trade,
                        onClick = { onTradeClick(trade) }
                    )
                }
            }
        }
    }
}

@Composable
fun MonthSelectorBar(
    monthKey: String,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    modifier: Modifier = Modifier
) {
    val aurum = LocalAurumColors.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onPrevMonth,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("prev_month_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = stringResource(R.string.cd_prev_month),
                    tint = aurum.goldAccent
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = TradeCalculator.formatMonthDisplay(monthKey),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = monthKey,
                    style = MaterialTheme.typography.labelSmall,
                    color = aurum.mutedText
                )
            }
            IconButton(
                onClick = onNextMonth,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("next_month_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = stringResource(R.string.cd_next_month),
                    tint = aurum.goldAccent
                )
            }
        }
    }
}

@Composable
private fun MonthlyHeroSummaryCard(
    stats: MonthlyStats,
    onOpenMonthlyPdf: () -> Unit
) {
    val aurum = LocalAurumColors.current
    val pnlColor = when {
        stats.netProfit > 0.005 -> aurum.profit
        stats.netProfit < -0.005 -> aurum.loss
        else -> MaterialTheme.colorScheme.onSurface
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.2.dp, aurum.goldBorder)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Subtle luxury gold radial ambiance
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                MaterialTheme.colorScheme.surface,
                                MaterialTheme.colorScheme.surface
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column {
                        Text(
                            text = "MONTHLY NET P/L",
                            style = MaterialTheme.typography.labelSmall,
                            color = aurum.goldAccent
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = TradeCalculator.formatCurrency(stats.netProfit),
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = pnlColor
                        )
                    }

                    // Quick Month-End PDF Shortcut Pill
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, aurum.goldAccent.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onOpenMonthlyPdf)
                            .testTag("hero_export_pdf_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PictureAsPdf,
                                contentDescription = null,
                                tint = aurum.goldBright,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "PDF",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = aurum.goldBright
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.background.copy(alpha = 0.65f))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    HeroStatMetric(
                        label = "WIN RATE",
                        value = "${String.format(Locale.US, "%.0f", stats.winRate)}%",
                        sub = "${stats.winCount}W / ${stats.lossCount}L"
                    )
                    HeroStatMetric(
                        label = "AVG R:R",
                        value = TradeCalculator.formatRiskReward(stats.avgRiskReward),
                        sub = "${stats.totalTrades} trades",
                        accentColor = aurum.goldBright
                    )
                    HeroStatMetric(
                        label = "AVG HOLD",
                        value = TradeCalculator.formatDuration(stats.avgDurationMinutes),
                        sub = "Total ${TradeCalculator.formatDuration(stats.totalDurationMinutes)}"
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroStatMetric(
    label: String,
    value: String,
    sub: String,
    accentColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold
            ),
            color = accentColor
        )
        Text(
            text = sub,
            style = MaterialTheme.typography.bodySmall,
            color = LocalAurumColors.current.mutedText
        )
    }
}

@Composable
private fun CategoryFilterPill(
    label: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    testTag: String
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = accentColor.copy(alpha = 0.2f),
            selectedLabelColor = accentColor,
            containerColor = MaterialTheme.colorScheme.surface,
            labelColor = MaterialTheme.colorScheme.onSurfaceVariant
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
            selectedBorderColor = accentColor
        ),
        modifier = Modifier.testTag(testTag)
    )
}

@Composable
fun TradeLedgerCard(
    trade: TradeEntry,
    onClick: () -> Unit
) {
    val aurum = LocalAurumColors.current
    val cat = trade.categoryEnum
    val catTint = categoryColor(cat)
    val outcome = trade.outcomeEnum
    val outcomeColor = when (outcome) {
        TradeOutcome.PROFIT -> aurum.profit
        TradeOutcome.LOSS -> aurum.loss
        TradeOutcome.BREAKEVEN -> aurum.breakeven
    }
    val outcomeBg = when (outcome) {
        TradeOutcome.PROFIT -> aurum.profitContainer
        TradeOutcome.LOSS -> aurum.lossContainer
        TradeOutcome.BREAKEVEN -> aurum.breakevenContainer
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("trade_item_card_${trade.id}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(catTint.copy(alpha = 0.16f))
                            .border(1.dp, catTint.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (trade.directionEnum == TradeDirection.LONG) Icons.Filled.TrendingUp else Icons.Filled.TrendingDown,
                            contentDescription = null,
                            tint = catTint,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = trade.symbol,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = catTint.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = cat.shortTag,
                                    style = MaterialTheme.typography.labelSmall.copy(color = catTint),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = "${trade.directionEnum.displayName} • Size ${trade.lotSize}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = TradeCalculator.formatCurrency(trade.calculatedProfit),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = outcomeColor
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = outcomeBg
                    ) {
                        Text(
                            text = outcome.displayName.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = outcomeColor
                            ),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            // Execution Levels Strip (Entry / Exit / Stop-Loss)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.background.copy(alpha = 0.55f))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                PriceMiniCol("ENTRY", TradeCalculator.formatPrice(cat, trade.symbol, trade.entryPrice))
                PriceMiniCol("EXIT", TradeCalculator.formatPrice(cat, trade.symbol, trade.exitPrice))
                PriceMiniCol("STOP LOSS", TradeCalculator.formatPrice(cat, trade.symbol, trade.stopLoss), aurum.loss)
            }

            // Bottom badges: Risk:Reward + Duration + Note snippet
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "R:R ${TradeCalculator.formatRiskReward(trade.riskRewardRatio)}",
                            style = MaterialTheme.typography.labelSmall.copy(color = aurum.goldBright),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Timer,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = TradeCalculator.formatDuration(trade.durationMinutes),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                if (trade.notes.isNotBlank()) {
                    Text(
                        text = trade.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = aurum.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .padding(start = 10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PriceMiniCol(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = LocalAurumColors.current.mutedText
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.SemiBold
            ),
            color = valueColor
        )
    }
}

@Composable
private fun EmptyJournalStateCard(
    monthKey: String,
    hasFilter: Boolean,
    onClearFilter: () -> Unit,
    onAddTradeClick: () -> Unit
) {
    val aurum = LocalAurumColors.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, aurum.goldBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_empty_journal_1795938498887),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp)
                    .clip(RoundedCornerShape(18.dp))
            )

            Text(
                text = if (hasFilter) {
                    "No trades in this category for ${TradeCalculator.formatMonthDisplay(monthKey)}"
                } else {
                    stringResource(R.string.empty_journal_title)
                },
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )

            Text(
                text = stringResource(R.string.empty_journal_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Button(
                onClick = if (hasFilter) onClearFilter else onAddTradeClick,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .height(50.dp)
                    .testTag("empty_state_cta_button")
            ) {
                if (!hasFilter) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = if (hasFilter) "Show All Markets" else "Log Your First Trade",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

@Composable
fun categoryColor(category: AssetCategory): Color {
    val aurum = LocalAurumColors.current
    return when (category) {
        AssetCategory.GOLD -> aurum.categoryGold
        AssetCategory.SILVER -> aurum.categorySilver
        AssetCategory.FOREX -> aurum.categoryForex
        AssetCategory.CRYPTO -> aurum.categoryCrypto
    }
}
