package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.TradeCalculator
import com.example.data.TradeEntry
import com.example.data.TradeOutcome
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalAurumColors

@Composable
fun TradeDetailDialog(
    trade: TradeEntry,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onUpdateReview: () -> Unit,
    onDelete: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    val aurum = LocalAurumColors.current
    val cat = trade.categoryEnum
    val outcome = trade.outcomeEnum

    val outcomeColor = when (outcome) {
        TradeOutcome.PROFIT -> aurum.profit
        TradeOutcome.LOSS -> aurum.loss
        TradeOutcome.BREAKEVEN -> aurum.breakeven
    }
    val outcomeContainer = when (outcome) {
        TradeOutcome.PROFIT -> aurum.profitContainer
        TradeOutcome.LOSS -> aurum.lossContainer
        TradeOutcome.BREAKEVEN -> aurum.breakevenContainer
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.2.dp, aurum.goldBorder)
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = trade.symbol,
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = outcomeContainer
                            ) {
                                Text(
                                    text = outcome.displayName.uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = outcomeColor
                                    ),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Text(
                            text = "${cat.displayName} • ${trade.directionEnum.displayName} • ${TradeCalculator.formatDateHeader(trade.tradeDate)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.cd_close_sheet),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Hero P/L + R:R + Duration strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    DetailMetricCol(
                        label = "NET P/L",
                        value = TradeCalculator.formatCurrency(trade.calculatedProfit),
                        valueColor = outcomeColor
                    )
                    DetailMetricCol(
                        label = "RISK : REWARD",
                        value = TradeCalculator.formatRiskReward(trade.riskRewardRatio),
                        valueColor = aurum.goldBright
                    )
                    DetailMetricCol(
                        label = "DURATION",
                        value = TradeCalculator.formatDuration(trade.durationMinutes),
                        valueColor = MaterialTheme.colorScheme.onSurface
                    )
                }

                // Price levels grid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    DetailMetricCol(
                        label = "ENTRY",
                        value = TradeCalculator.formatPrice(cat, trade.symbol, trade.entryPrice),
                        valueColor = MaterialTheme.colorScheme.onSurface
                    )
                    DetailMetricCol(
                        label = "EXIT",
                        value = TradeCalculator.formatPrice(cat, trade.symbol, trade.exitPrice),
                        valueColor = MaterialTheme.colorScheme.onSurface
                    )
                    DetailMetricCol(
                        label = "STOP LOSS",
                        value = TradeCalculator.formatPrice(cat, trade.symbol, trade.stopLoss),
                        valueColor = aurum.loss
                    )
                    DetailMetricCol(
                        label = "SIZE",
                        value = trade.lotSize.toString(),
                        valueColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (trade.notes.isNotBlank()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "TRADE NOTES",
                            style = MaterialTheme.typography.labelSmall,
                            color = aurum.goldAccent
                        )
                        Text(
                            text = trade.notes,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // Action buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onUpdateReview,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("update_review_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, aurum.goldBorder)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Timer,
                            contentDescription = null,
                            tint = aurum.goldAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Review", color = aurum.goldBright)
                    }
                    Button(
                        onClick = onEdit,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("edit_trade_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Edit")
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(aurum.lossContainer)
                            .testTag("delete_trade_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = stringResource(R.string.cd_delete_trade),
                            tint = aurum.loss
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailMetricCol(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color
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
            color = valueColor
        )
    }
}
