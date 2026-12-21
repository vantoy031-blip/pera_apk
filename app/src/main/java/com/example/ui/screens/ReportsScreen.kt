package com.example.ui.screens

import android.app.DatePickerDialog
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.TransactionEntity
import com.example.domain.CalculationEngine
import com.example.ui.components.CrystalButton
import com.example.ui.components.CrystalProgressBar
import com.example.ui.components.CrystalSecondaryChip
import com.example.ui.components.GlassBadge
import com.example.ui.components.GlassCard
import com.example.ui.components.LeafCardShape
import com.example.ui.theme.CoralPayable
import com.example.ui.theme.CrystalAqua
import com.example.ui.theme.CrystalCyan
import com.example.ui.theme.LimeGreen
import com.example.ui.theme.MoneyBody
import com.example.ui.theme.MoneyDisplayMedium
import com.example.ui.theme.ParaTheme
import com.example.ui.theme.SoftPurple
import com.example.ui.theme.SunshineYellow
import com.example.utils.DateUtils
import com.example.viewmodel.ParaUiState
import java.util.Calendar

enum class ReportPeriod(val labelBn: String, val labelEn: String) {
    DAILY("দৈনিক", "Daily"),
    WEEKLY("সাপ্তাহিক", "Weekly"),
    MONTHLY("মাসিক", "Monthly"),
    YEARLY("বার্ষিক", "Yearly"),
    CUSTOM("কাস্টম", "Custom")
}

@Composable
fun ReportsScreen(
    state: ParaUiState,
    onExportPdf: (uri: android.net.Uri, title: String, dateRange: String, txs: List<TransactionEntity>) -> Unit,
    onExportCsv: (uri: android.net.Uri, title: String, txs: List<TransactionEntity>) -> Unit,
    onExportJsonBackup: (uri: android.net.Uri) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ParaTheme.colors
    val context = LocalContext.current
    val sym = state.prefs.currencyStyle.symbol

    var period by remember { mutableStateOf(ReportPeriod.MONTHLY) }
    var customStart by remember { mutableStateOf(DateUtils.startOfMonth()) }
    var customEnd by remember { mutableStateOf(DateUtils.endOfToday()) }

    val (rangeStart, rangeEnd, rangeLabel) = remember(period, customStart, customEnd, state.prefs.dateFormatStyle) {
        val now = System.currentTimeMillis()
        when (period) {
            ReportPeriod.DAILY -> Triple(DateUtils.startOfToday(), DateUtils.endOfToday(), DateUtils.formatDate(now, state.prefs.dateFormatStyle))
            ReportPeriod.WEEKLY -> Triple(DateUtils.startOfWeek(), now, "${DateUtils.formatDate(DateUtils.startOfWeek(), state.prefs.dateFormatStyle)} – Today")
            ReportPeriod.MONTHLY -> Triple(DateUtils.startOfMonth(), now, "${DateUtils.formatDate(DateUtils.startOfMonth(), state.prefs.dateFormatStyle)} – Today")
            ReportPeriod.YEARLY -> Triple(DateUtils.startOfYear(), now, "${DateUtils.formatDate(DateUtils.startOfYear(), state.prefs.dateFormatStyle)} – Today")
            ReportPeriod.CUSTOM -> Triple(customStart, customEnd, "${DateUtils.formatDate(customStart, state.prefs.dateFormatStyle)} – ${DateUtils.formatDate(customEnd, state.prefs.dateFormatStyle)}")
        }
    }

    val periodTxs = remember(state.transactions, rangeStart, rangeEnd) {
        state.transactions.filter { it.timestamp in rangeStart..rangeEnd }
    }
    val periodSummary = remember(periodTxs) { CalculationEngine.calculateSummary(periodTxs) }

    // Historical 4-month comparison
    val monthlyBars = remember(state.transactions) {
        (-3..0).map { offset ->
            val (s, e) = DateUtils.monthRange(offset)
            val label = DateUtils.monthShortLabel(offset)
            val mSum = CalculationEngine.calculateSummary(state.transactions.filter { it.timestamp in s..e })
            Triple(label, mSum.totalLentPoisha, mSum.totalBorrowedPoisha)
        }
    }

    val pdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        if (uri != null) {
            onExportPdf(uri, "${period.labelBn} হিসাবের মজার রিপোর্ট", rangeLabel, periodTxs)
        }
    }
    val csvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) {
            onExportCsv(uri, "${period.labelEn} Report", periodTxs)
        }
    }
    val jsonLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            onExportJsonBackup(uri)
        }
    }

    fun pickCustomRange() {
        val cal = Calendar.getInstance()
        DatePickerDialog(context, { _, y1, m1, d1 ->
            val s = Calendar.getInstance().apply { set(y1, m1, d1, 0, 0, 0); set(Calendar.MILLISECOND, 0) }
            customStart = s.timeInMillis
            DatePickerDialog(context, { _, y2, m2, d2 ->
                val e = Calendar.getInstance().apply { set(y2, m2, d2, 23, 59, 59); set(Calendar.MILLISECOND, 999) }
                customEnd = e.timeInMillis
                period = ReportPeriod.CUSTOM
            }, y1, m1, d1).show()
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text("রিপোর্ট ও বিশ্লেষণ", style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
                Text("পাতার মতো অর্গানিক ক্রিস্টাল রিপোর্ট • $rangeLabel", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
            }
        }

        // Leaf-shaped period selector strip
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReportPeriod.entries.forEach { p ->
                    CrystalSecondaryChip(
                        label = p.labelBn,
                        selected = period == p,
                        icon = if (p == ReportPeriod.CUSTOM) Icons.Rounded.DateRange else null,
                        selectedGradient = listOf(LimeGreen, CrystalAqua),
                        onClick = { if (p == ReportPeriod.CUSTOM) pickCustomRange() else period = p },
                        testTag = "report_period_${p.name.lowercase()}"
                    )
                }
            }
        }

        // SIGNATURE LEAF-SHAPED CRYSTAL REPORT CARDS (2x2 Grid)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    LeafMetricCard(
                        title = "মোট ধার দিয়েছি",
                        amount = CalculationEngine.formatPoisha(periodSummary.totalLentPoisha, sym),
                        accent = colors.receivable,
                        flip = false,
                        modifier = Modifier.weight(1f)
                    )
                    LeafMetricCard(
                        title = "মোট ধার নিয়েছি",
                        amount = CalculationEngine.formatPoisha(periodSummary.totalBorrowedPoisha, sym),
                        accent = colors.payable,
                        flip = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    LeafMetricCard(
                        title = "ফেরত পেয়েছি",
                        amount = CalculationEngine.formatPoisha(periodSummary.totalReceivedPoisha, sym),
                        accent = colors.received,
                        flip = true,
                        modifier = Modifier.weight(1f)
                    )
                    LeafMetricCard(
                        title = "ফেরত দিয়েছি",
                        amount = CalculationEngine.formatPoisha(periodSummary.totalRepaidPoisha, sym),
                        accent = colors.repaid,
                        flip = false,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Net & Outstanding Leaf Summary Card
        item {
            GlassCard(
                shape = LeafCardShape(flip = false),
                strong = true,
                borderColor = CrystalCyan.copy(alpha = 0.6f),
                contentPadding = PaddingValues(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("${period.labelBn} নিট ব্যালেন্স", style = MaterialTheme.typography.titleSmall, color = colors.textSecondary)
                            Text(
                                CalculationEngine.formatPoisha(periodSummary.netBalancePoisha, sym, showSign = true),
                                style = MoneyDisplayMedium,
                                color = if (periodSummary.netBalancePoisha >= 0) colors.receivable else colors.payable
                            )
                        }
                        GlassBadge("${periodSummary.activeTransactionCount} এন্ট্রি", CrystalAqua)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            "বাকি পাওনা: ${CalculationEngine.formatPoisha(periodSummary.totalReceivablePoisha, sym)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.receivable
                        )
                        Text(
                            "বাকি দেনা: ${CalculationEngine.formatPoisha(periodSummary.totalPayablePoisha, sym)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.payable
                        )
                    }
                    Text(
                        "আদায় হার: ${CalculationEngine.formatPercent(periodSummary.receivableRepaidPercent)} • শোধ হার: ${CalculationEngine.formatPercent(periodSummary.payableRepaidPercent)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary
                    )
                    CrystalProgressBar(
                        progress = (periodSummary.receivableRepaidPercent / 100.0).toFloat(),
                        modifier = Modifier.fillMaxWidth().height(9.dp),
                        gradient = listOf(LimeGreen, CrystalCyan)
                    )
                }
            }
        }

        // Donut Breakdown Chart
        item {
            GlassCard(strong = true) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("লেনদেনের অনুপাত (Breakdown)", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    TransactionDonutChart(
                        lent = periodSummary.totalLentPoisha,
                        borrowed = periodSummary.totalBorrowedPoisha,
                        received = periodSummary.totalReceivedPoisha,
                        repaid = periodSummary.totalRepaidPoisha
                    )
                }
            }
        }

        // 4-Month Historical Comparison Chart
        item {
            GlassCard(strong = true) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("গত ৪ মাসের তুলনা (Lent vs Borrowed)", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    MonthlyComparisonChart(monthlyBars)
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text("● ধার দিয়েছি", color = colors.receivable, style = MaterialTheme.typography.labelSmall)
                        Text("● ধার নিয়েছি", color = colors.payable, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        // Downloadable Reports (PDF, CSV, JSON)
        item {
            GlassCard(
                shape = LeafCardShape(flip = true),
                strong = true,
                borderColor = LimeGreen.copy(alpha = 0.55f)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("রিপোর্ট ডাউনলোড করুন", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Text(
                        "PDF রিপোর্টে আসল PARA লোগো, তারিখের সীমা, সঠিক হিসাব ও Inaya's Home Software ক্রেডিট থাকবে।",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CrystalButton(
                            onClick = { pdfLauncher.launch("PARA_${period.labelEn}_Report.pdf") },
                            gradientColors = listOf(CoralPayable, Color(0xFFFF7A59)),
                            modifier = Modifier.weight(1f),
                            testTag = "export_pdf_btn"
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("PDF", style = MaterialTheme.typography.labelLarge)
                        }
                        CrystalButton(
                            onClick = { csvLauncher.launch("PARA_${period.labelEn}_Report.csv") },
                            gradientColors = listOf(LimeGreen, CrystalAqua),
                            modifier = Modifier.weight(1f),
                            testTag = "export_csv_btn"
                        ) {
                            Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("CSV", style = MaterialTheme.typography.labelLarge)
                        }
                        CrystalButton(
                            onClick = { jsonLauncher.launch("PARA_Full_Backup.json") },
                            gradientColors = listOf(SoftPurple, CrystalAqua),
                            modifier = Modifier.weight(1f),
                            testTag = "export_json_btn"
                        ) {
                            Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("JSON", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // Person-wise Outstanding Summary
        val outstanding = state.peopleSummaries.filter { it.receivableRemainingPoisha > 0 || it.payableRemainingPoisha > 0 }
        if (outstanding.isNotEmpty()) {
            item {
                Text("ব্যক্তি অনুযায়ী বাকি হিসাব", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            }
            items(outstanding, key = { "rep_p_${it.person.id}" }) { ps ->
                GlassCard(contentPadding = PaddingValues(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ps.person.fullName, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                            Text(
                                "পাবো ${CalculationEngine.formatPoisha(ps.receivableRemainingPoisha, sym)} • দেবো ${CalculationEngine.formatPoisha(ps.payableRemainingPoisha, sym)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                        Text(
                            CalculationEngine.formatPoisha(ps.netBalancePoisha, sym, showSign = true),
                            style = MoneyBody,
                            color = if (ps.netBalancePoisha >= 0) colors.receivable else colors.payable
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LeafMetricCard(
    title: String,
    amount: String,
    accent: Color,
    flip: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = ParaTheme.colors
    GlassCard(
        modifier = modifier,
        shape = LeafCardShape(flip = flip),
        borderColor = accent.copy(alpha = 0.55f),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = accent)
            Text(amount, style = MoneyDisplayMedium, color = colors.textPrimary, maxLines = 1)
        }
    }
}

@Composable
private fun TransactionDonutChart(
    lent: Long,
    borrowed: Long,
    received: Long,
    repaid: Long
) {
    val colors = ParaTheme.colors
    val total = (lent + borrowed + received + repaid).toFloat()
    val segments = listOf(
        lent.toFloat() to colors.receivable,
        received.toFloat() to colors.received,
        borrowed.toFloat() to colors.payable,
        repaid.toFloat() to colors.repaid
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Canvas(modifier = Modifier.size(116.dp)) {
            val strokeWidth = 22.dp.toPx()
            val inset = strokeWidth / 2f + 4f
            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
            if (total <= 0f) {
                drawArc(
                    color = colors.glassBorderSubtle,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokeWidth)
                )
            } else {
                var startAngle = -90f
                segments.forEach { (value, col) ->
                    if (value > 0f) {
                        val sweep = (value / total) * 360f
                        drawArc(
                            color = col,
                            startAngle = startAngle,
                            sweepAngle = sweep.coerceAtLeast(3f),
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                        )
                        startAngle += sweep
                    }
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
            LegendItem("ধার দিয়েছি", CalculationEngine.safePercentage(lent, (lent + borrowed + received + repaid)), colors.receivable)
            LegendItem("ফেরত পেয়েছি", CalculationEngine.safePercentage(received, (lent + borrowed + received + repaid)), colors.received)
            LegendItem("ধার নিয়েছি", CalculationEngine.safePercentage(borrowed, (lent + borrowed + received + repaid)), colors.payable)
            LegendItem("ফেরত দিয়েছি", CalculationEngine.safePercentage(repaid, (lent + borrowed + received + repaid)), colors.repaid)
        }
    }
}

@Composable
private fun LegendItem(label: String, pct: Double, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("● $label", style = MaterialTheme.typography.bodySmall, color = color)
        Text(CalculationEngine.formatPercent(pct), style = MaterialTheme.typography.labelMedium, color = ParaTheme.colors.textPrimary)
    }
}

@Composable
private fun MonthlyComparisonChart(data: List<Triple<String, Long, Long>>) {
    val colors = ParaTheme.colors
    val maxVal = data.maxOfOrNull { maxOf(it.second, it.third) }?.coerceAtLeast(1L)?.toFloat() ?: 1f
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(100.dp)
        ) {
            val groupWidth = size.width / data.size.coerceAtLeast(1)
            val barW = (groupWidth * 0.28f).coerceAtMost(24.dp.toPx())
            data.forEachIndexed { idx, (_, lent, bor) ->
                val centerX = groupWidth * idx + groupWidth / 2f
                val hLent = ((lent / maxVal) * (size.height - 14f)).coerceAtLeast(4f)
                val hBor = ((bor / maxVal) * (size.height - 14f)).coerceAtLeast(4f)
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(colors.receivable, colors.receivable.copy(alpha = 0.6f))),
                    topLeft = Offset(centerX - barW - 3f, size.height - 4f - hLent),
                    size = Size(barW, hLent),
                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                )
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(colors.payable, colors.payable.copy(alpha = 0.6f))),
                    topLeft = Offset(centerX + 3f, size.height - 4f - hBor),
                    size = Size(barW, hBor),
                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
            data.forEach { (lbl, _, _) ->
                Text(lbl, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
            }
        }
    }
}
