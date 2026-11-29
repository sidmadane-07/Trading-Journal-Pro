package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.MonthlyStats
import com.example.data.TradeCalculator
import com.example.data.TradeEntry
import com.example.pdf.MonthlyPdfGenerator
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalAurumColors
import com.example.ui.viewmodel.GeneratedReportRecord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ReportsTab(
    selectedMonthKey: String,
    availableMonthKeys: List<String>,
    monthTrades: List<TradeEntry>,
    monthStats: MonthlyStats,
    traderName: String,
    generatedReports: List<GeneratedReportRecord>,
    onSelectMonth: (String) -> Unit,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onReportGenerated: (GeneratedReportRecord) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val aurum = LocalAurumColors.current
    var isExporting by remember { mutableStateOf(false) }

    val saveDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isExporting = true
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        MonthlyPdfGenerator.generateToUri(
                            context = context,
                            uri = uri,
                            monthKey = selectedMonthKey,
                            traderName = traderName,
                            trades = monthTrades
                        )
                    }.getOrDefault(false)
                }
                isExporting = false
                if (ok) {
                    onShowMessage("Saved ${MonthlyPdfGenerator.buildFileName(selectedMonthKey)} to your device")
                } else {
                    onShowMessage("Unable to write PDF to selected location")
                }
            }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "report_month_selector") {
            MonthSelectorBar(
                monthKey = selectedMonthKey,
                onPrevMonth = onPrevMonth,
                onNextMonth = onNextMonth
            )
        }

        // Quick-jump chips for months that already have trades
        if (availableMonthKeys.isNotEmpty()) {
            item(key = "available_months") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    availableMonthKeys.forEach { mKey ->
                        val active = mKey == selectedMonthKey
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (active) aurum.goldAccent else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectMonth(mKey) }
                        ) {
                            Text(
                                text = TradeCalculator.formatMonthDisplay(mKey),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) aurum.goldBright else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        // Miniature Branded PDF Preview Card
        item(key = "pdf_preview_card") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.2.dp, aurum.goldBorder)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_app_icon_foreground_1795938498631),
                                contentDescription = stringResource(R.string.cd_brand_logo),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            Column {
                                Text(
                                    text = "MONTHLY JOURNAL PDF",
                                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.5.sp),
                                    color = aurum.goldAccent
                                )
                                Text(
                                    text = TradeCalculator.formatMonthDisplay(selectedMonthKey),
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "A4 PDF",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = aurum.goldBright
                                ),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        PdfSpecRow("Entries Included", "${monthStats.totalTrades} trades")
                        PdfSpecRow(
                            "Monthly Net P/L",
                            TradeCalculator.formatCurrency(monthStats.netProfit),
                            valueColor = if (monthStats.netProfit >= 0) aurum.profit else aurum.loss
                        )
                        PdfSpecRow(
                            "Win Rate & Avg R:R",
                            "${String.format(Locale.US, "%.1f", monthStats.winRate)}% • ${TradeCalculator.formatRiskReward(monthStats.avgRiskReward)}"
                        )
                        PdfSpecRow(
                            "Total Hold Duration",
                            TradeCalculator.formatDuration(monthStats.totalDurationMinutes)
                        )
                        PdfSpecRow(
                            "Report Sections",
                            "KPI Summary, Market Split, Equity Curve & Full Ledger"
                        )
                    }

                    // Primary PDF Actions
                    Button(
                        onClick = {
                            scope.launch {
                                isExporting = true
                                val result = withContext(Dispatchers.IO) {
                                    runCatching {
                                        MonthlyPdfGenerator.generateToCacheFile(
                                            context = context,
                                            monthKey = selectedMonthKey,
                                            traderName = traderName,
                                            trades = monthTrades
                                        )
                                    }
                                }
                                isExporting = false
                                result.fold(
                                    onSuccess = { file ->
                                        val timeLabel = SimpleDateFormat("HH:mm", Locale.US).format(Date())
                                        onReportGenerated(
                                            GeneratedReportRecord(
                                                monthKey = selectedMonthKey,
                                                fileName = file.name,
                                                filePath = file.absolutePath,
                                                tradeCount = monthStats.totalTrades,
                                                netProfit = monthStats.netProfit,
                                                generatedAtLabel = timeLabel
                                            )
                                        )
                                        MonthlyPdfGenerator.sharePdfFile(context, file, selectedMonthKey)
                                    },
                                    onFailure = { err ->
                                        onShowMessage(err.localizedMessage ?: "PDF export failed")
                                    }
                                )
                            }
                        },
                        enabled = !isExporting,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("generate_share_pdf_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        if (isExporting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Rendering Monthly PDF...")
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.action_export_pdf) + " & Share",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            saveDocumentLauncher.launch(MonthlyPdfGenerator.buildFileName(selectedMonthKey))
                        },
                        enabled = !isExporting,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("save_pdf_device_button"),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, aurum.goldAccent.copy(alpha = 0.7f))
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Download,
                            contentDescription = null,
                            tint = aurum.goldBright,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.action_save_pdf_device),
                            style = MaterialTheme.typography.labelLarge,
                            color = aurum.goldBright
                        )
                    }
                }
            }
        }

        if (generatedReports.isNotEmpty()) {
            item(key = "recent_pdfs_title") {
                Text(
                    text = "RECENTLY GENERATED PDFS",
                    style = MaterialTheme.typography.labelSmall,
                    color = aurum.goldAccent
                )
            }

            items(generatedReports, key = { "${it.monthKey}_${it.generatedAtLabel}" }) { report ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PictureAsPdf,
                                    contentDescription = null,
                                    tint = aurum.goldBright
                                )
                            }
                            Column {
                                Text(
                                    text = TradeCalculator.formatMonthDisplay(report.monthKey),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${report.tradeCount} trades • ${TradeCalculator.formatCurrency(report.netProfit)} • ${report.generatedAtLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                val file = File(report.filePath)
                                if (file.exists()) {
                                    MonthlyPdfGenerator.sharePdfFile(context, file, report.monthKey)
                                } else {
                                    onShowMessage("Regenerate PDF to share")
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, aurum.goldBorder),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("Share", color = aurum.goldBright)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PdfSpecRow(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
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
