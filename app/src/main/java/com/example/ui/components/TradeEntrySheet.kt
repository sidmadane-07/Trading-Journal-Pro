package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AssetCategory
import com.example.data.TradeCalculator
import com.example.data.TradeDirection
import com.example.data.TradeEntry
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalAurumColors
import com.example.ui.viewmodel.PendingPostTradeReview
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TradeEntryScreen(
    editingTrade: TradeEntry?,
    onDismiss: () -> Unit,
    onContinueToReview: (PendingPostTradeReview) -> Unit
) {
    BackHandler(onBack = onDismiss)

    val aurum = LocalAurumColors.current
    var selectedCategory by remember(editingTrade) {
        mutableStateOf(editingTrade?.categoryEnum ?: AssetCategory.GOLD)
    }
    var symbolText by remember(editingTrade) {
        mutableStateOf(editingTrade?.symbol ?: AssetCategory.GOLD.defaultSymbol)
    }
    var direction by remember(editingTrade) {
        mutableStateOf(editingTrade?.directionEnum ?: TradeDirection.LONG)
    }
    var directionManuallySet by remember(editingTrade) {
        mutableStateOf(editingTrade != null)
    }
    var entryText by remember(editingTrade) {
        mutableStateOf(editingTrade?.entryPrice?.toString() ?: "")
    }
    var exitText by remember(editingTrade) {
        mutableStateOf(editingTrade?.exitPrice?.toString() ?: "")
    }
    var stopLossText by remember(editingTrade) {
        mutableStateOf(editingTrade?.stopLoss?.toString() ?: "")
    }
    var lotSizeText by remember(editingTrade) {
        mutableStateOf(
            editingTrade?.lotSize?.toString() ?: AssetCategory.GOLD.defaultLotSize.toString()
        )
    }
    var tradeDate by remember(editingTrade) {
        mutableStateOf(editingTrade?.tradeDate?.takeIf { it.length == 10 } ?: TradeCalculator.todayDateString())
    }
    var notesText by remember(editingTrade) {
        mutableStateOf(editingTrade?.notes ?: "")
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val parsedEntry = entryText.replace(",", ".").toDoubleOrNull()
    val parsedExit = exitText.replace(",", ".").toDoubleOrNull()
    val parsedStopLoss = stopLossText.replace(",", ".").toDoubleOrNull()
    val parsedLot = lotSizeText.replace(",", ".").toDoubleOrNull() ?: selectedCategory.defaultLotSize

    val liveCalculation = remember(
        selectedCategory, symbolText, direction, parsedEntry, parsedExit, parsedStopLoss, parsedLot
    ) {
        if (parsedEntry != null && parsedExit != null && parsedStopLoss != null &&
            parsedEntry > 0.0 && parsedExit > 0.0 && parsedStopLoss > 0.0 && parsedLot > 0.0
        ) {
            TradeCalculator.calculateMetrics(
                category = selectedCategory,
                symbol = symbolText.ifBlank { selectedCategory.defaultSymbol },
                direction = direction,
                entryPrice = parsedEntry,
                exitPrice = parsedExit,
                stopLoss = parsedStopLoss,
                lotSize = parsedLot
            )
        } else null
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
                .widthIn(max = 640.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = if (editingTrade == null) "Log New Trade" else "Edit Trade Entry",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Enter Entry, Exit & Stop-Loss for instant P/L & R:R",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("close_trade_form_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.cd_close_sheet),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Asset Class Selection
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "MARKET CATEGORY",
                        style = MaterialTheme.typography.labelSmall,
                        color = aurum.goldAccent
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AssetCategory.entries.forEach { category ->
                            val selected = selectedCategory == category
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    selectedCategory = category
                                    if (editingTrade == null || symbolText.isBlank() || AssetCategory.entries.any { it.presets.contains(symbolText) }) {
                                        symbolText = category.defaultSymbol
                                    }
                                    if (editingTrade == null) {
                                        lotSizeText = category.defaultLotSize.toString()
                                    }
                                },
                                label = {
                                    Text(
                                        text = category.displayName,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = aurum.goldBright,
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = MaterialTheme.colorScheme.outline,
                                    selectedBorderColor = aurum.goldAccent
                                ),
                                modifier = Modifier.testTag("category_chip_${category.name.lowercase()}")
                            )
                        }
                    }

                    // Quick instrument presets
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        selectedCategory.presets.forEach { preset ->
                            val isSelected = symbolText.equals(preset, ignoreCase = true)
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) aurum.goldAccent.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) aurum.goldAccent else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { symbolText = preset }
                            ) {
                                Text(
                                    text = preset,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = if (isSelected) aurum.goldBright else MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }

                // Instrument & Date Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = symbolText,
                        onValueChange = { if (it.length <= 24) symbolText = it.uppercase(Locale.US) },
                        label = { Text("Instrument") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1.1f)
                            .testTag("symbol_input"),
                        shape = RoundedCornerShape(14.dp),
                        colors = aurumTextFieldColors()
                    )

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .weight(0.9f)
                            .height(60.dp)
                            .padding(top = 4.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { showDatePicker = true }
                            .testTag("trade_date_picker_button")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "Date",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = tradeDate,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Icon(
                                imageVector = Icons.Filled.CalendarToday,
                                contentDescription = "Pick trade date",
                                tint = aurum.goldAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // 2. Trade Direction (Long / Short)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "DIRECTION",
                        style = MaterialTheme.typography.labelSmall,
                        color = aurum.goldAccent
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        DirectionToggleButton(
                            label = "Buy / Long",
                            selected = direction == TradeDirection.LONG,
                            accentColor = aurum.profit,
                            containerColor = aurum.profitContainer,
                            icon = Icons.Filled.TrendingUp,
                            onClick = {
                                direction = TradeDirection.LONG
                                directionManuallySet = true
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("direction_long_button")
                        )
                        DirectionToggleButton(
                            label = "Sell / Short",
                            selected = direction == TradeDirection.SHORT,
                            accentColor = aurum.loss,
                            containerColor = aurum.lossContainer,
                            icon = Icons.Filled.TrendingDown,
                            onClick = {
                                direction = TradeDirection.SHORT
                                directionManuallySet = true
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("direction_short_button")
                        )
                    }
                }

                // 3. Entry Point, Exit Point, Stop-Loss Level & Position Size (NO commissions / swap!)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "EXECUTION LEVELS",
                        style = MaterialTheme.typography.labelSmall,
                        color = aurum.goldAccent
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = entryText,
                            onValueChange = { input ->
                                entryText = input
                                validationError = null
                                if (!directionManuallySet) {
                                    val e = input.replace(",", ".").toDoubleOrNull()
                                    val sl = stopLossText.replace(",", ".").toDoubleOrNull()
                                    if (e != null && sl != null) {
                                        TradeCalculator.inferDirection(e, sl)?.let { direction = it }
                                    }
                                }
                            },
                            label = { Text(stringResource(R.string.label_entry_price)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFamily),
                            shape = RoundedCornerShape(14.dp),
                            colors = aurumTextFieldColors(),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("entry_price_input")
                        )
                        OutlinedTextField(
                            value = exitText,
                            onValueChange = { input ->
                                exitText = input
                                validationError = null
                            },
                            label = { Text(stringResource(R.string.label_exit_price)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFamily),
                            shape = RoundedCornerShape(14.dp),
                            colors = aurumTextFieldColors(),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("exit_price_input")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = stopLossText,
                            onValueChange = { input ->
                                stopLossText = input
                                validationError = null
                                if (!directionManuallySet) {
                                    val e = entryText.replace(",", ".").toDoubleOrNull()
                                    val sl = input.replace(",", ".").toDoubleOrNull()
                                    if (e != null && sl != null) {
                                        TradeCalculator.inferDirection(e, sl)?.let { direction = it }
                                    }
                                }
                            },
                            label = { Text(stringResource(R.string.label_stop_loss)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFamily),
                            shape = RoundedCornerShape(14.dp),
                            colors = aurumTextFieldColors(),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("stop_loss_input")
                        )
                        OutlinedTextField(
                            value = lotSizeText,
                            onValueChange = { input ->
                                lotSizeText = input
                                validationError = null
                            },
                            label = { Text(selectedCategory.sizeUnitLabel.substringBefore(" ")) },
                            supportingText = {
                                Text(
                                    text = selectedCategory.sizeUnitLabel,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFamily),
                            shape = RoundedCornerShape(14.dp),
                            colors = aurumTextFieldColors(),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("lot_size_input")
                        )
                    }
                }

                // 4. Live Automatic Profit & Risk-Reward Preview Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    border = BorderStroke(1.dp, aurum.goldBorder)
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
                            Text(
                                text = "AUTO-CALCULATED METRICS",
                                style = MaterialTheme.typography.labelSmall,
                                color = aurum.goldAccent
                            )
                            if (liveCalculation != null) {
                                Text(
                                    text = liveCalculation.moveDisplay,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (liveCalculation.calculatedProfit >= 0) aurum.profit else aurum.loss
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.label_calculated_pnl),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                val pnlText = liveCalculation?.let {
                                    TradeCalculator.formatCurrency(it.calculatedProfit)
                                } ?: "--"
                                val pnlColor = when {
                                    liveCalculation == null -> MaterialTheme.colorScheme.onSurfaceVariant
                                    liveCalculation.calculatedProfit > 0.005 -> aurum.profit
                                    liveCalculation.calculatedProfit < -0.005 -> aurum.loss
                                    else -> aurum.breakeven
                                }
                                Text(
                                    text = pnlText,
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = pnlColor
                                )
                            }

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.label_risk_reward),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = liveCalculation?.let {
                                        TradeCalculator.formatRiskReward(it.riskRewardRatio)
                                    } ?: "--",
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = aurum.goldBright
                                )
                            }
                        }
                    }
                }

                // 5. Optional Setup Notes
                OutlinedTextField(
                    value = notesText,
                    onValueChange = { if (it.length <= 1000) notesText = it },
                    label = { Text(stringResource(R.string.label_notes)) },
                    placeholder = { Text("e.g., London open retest, clean rejection wick") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(14.dp),
                    colors = aurumTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("trade_notes_input")
                )

                if (validationError != null) {
                    Text(
                        text = validationError.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = aurum.loss
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
            }

            // Bottom Sticky Primary CTA -> Always leads to Post-Trade Outcome & Duration Prompt
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            ) {
                Button(
                    onClick = {
                        val trimmedSymbol = symbolText.trim()
                        val e = parsedEntry
                        val x = parsedExit
                        val sl = parsedStopLoss
                        val lot = parsedLot
                        when {
                            trimmedSymbol.isEmpty() -> validationError = "Please enter an instrument symbol (e.g., XAU/USD)."
                            e == null || e <= 0.0 -> validationError = "Please enter a valid Entry Point greater than 0."
                            x == null || x <= 0.0 -> validationError = "Please enter a valid Exit Point greater than 0."
                            sl == null || sl <= 0.0 -> validationError = "Please enter a valid Stop-Loss level greater than 0."
                            e == sl -> validationError = "Stop-Loss must differ from Entry Point to calculate Risk : Reward."
                            lot <= 0.0 -> validationError = "Position size must be greater than 0."
                            else -> {
                                val metrics = TradeCalculator.calculateMetrics(
                                    category = selectedCategory,
                                    symbol = trimmedSymbol,
                                    direction = direction,
                                    entryPrice = e,
                                    exitPrice = x,
                                    stopLoss = sl,
                                    lotSize = lot
                                )
                                onContinueToReview(
                                    PendingPostTradeReview(
                                        editingTradeId = editingTrade?.id,
                                        assetCategory = selectedCategory,
                                        symbol = trimmedSymbol.uppercase(Locale.US),
                                        direction = direction,
                                        entryPrice = e,
                                        exitPrice = x,
                                        stopLoss = sl,
                                        lotSize = lot,
                                        calculatedProfit = metrics.calculatedProfit,
                                        riskRewardRatio = metrics.riskRewardRatio,
                                        suggestedOutcome = metrics.suggestedOutcome,
                                        moveDisplay = metrics.moveDisplay,
                                        initialDurationMinutes = editingTrade?.durationMinutes?.coerceAtLeast(1L) ?: 60L,
                                        tradeDate = tradeDate,
                                        tradeMonth = TradeCalculator.monthKeyFromDate(tradeDate),
                                        notes = notesText.trim(),
                                        isQuickReviewOnly = false
                                    )
                                )
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .height(54.dp)
                        .testTag("continue_to_review_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text(
                        text = stringResource(R.string.action_save_and_review),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                                timeZone = TimeZone.getTimeZone("UTC")
                            }
                            tradeDate = fmt.format(Date(millis))
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Select", color = aurum.goldAccent)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun DirectionToggleButton(
    label: String,
    selected: Boolean,
    accentColor: androidx.compose.ui.graphics.Color,
    containerColor: androidx.compose.ui.graphics.Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) containerColor else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accentColor else MaterialTheme.colorScheme.outline
        ),
        modifier = modifier
            .height(50.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 14.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun aurumTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = LocalAurumColors.current.goldAccent,
    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
    focusedLabelColor = LocalAurumColors.current.goldBright,
    unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
    cursorColor = LocalAurumColors.current.goldAccent,
    focusedContainerColor = MaterialTheme.colorScheme.surface,
    unfocusedContainerColor = MaterialTheme.colorScheme.surface
)
