package com.example.ui.screens

import android.app.DatePickerDialog
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.export.CardAndReportRenderer
import com.example.data.export.IndividualReportOptions
import com.example.data.local.PersonEntity
import com.example.data.local.TransactionEntity
import com.example.domain.CalculationEngine
import com.example.ui.components.BuddyMood
import com.example.ui.components.CrystalButton
import com.example.ui.components.CrystalProgressBar
import com.example.ui.components.CrystalSecondaryChip
import com.example.ui.components.GlassCard
import com.example.ui.components.LeafCardShape
import com.example.ui.components.OriginalParaLogo
import com.example.ui.components.ParaBuddyMascot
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

private enum class MemberReportPeriod(val labelBn: String) {
    ALL("সব সময়"),
    THIS_MONTH("এই মাস"),
    LAST_MONTH("গত মাস"),
    THIS_YEAR("এই বছর"),
    CUSTOM("কাস্টম")
}

@Composable
fun IndividualReportScreen(
    personId: Long,
    state: ParaUiState,
    onBack: () -> Unit,
    onExportPdf: (Uri, PersonEntity, List<TransactionEntity>, IndividualReportOptions) -> Unit,
    onExportPng: (Uri, PersonEntity, List<TransactionEntity>, IndividualReportOptions) -> Unit,
    onExportCsv: (Uri, String, List<TransactionEntity>) -> Unit,
    onSharePng: (PersonEntity, List<TransactionEntity>, IndividualReportOptions) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val colors = ParaTheme.colors
    val sym = state.prefs.currencyStyle.symbol
    val person = state.peopleMap[personId]

    if (person == null) {
        Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text("ব্যক্তি খুঁজে পাওয়া যায়নি!", color = colors.textPrimary)
        }
        return
    }

    var period by remember { mutableStateOf(MemberReportPeriod.ALL) }
    var customStart by remember { mutableLongStateOf(DateUtils.startOfMonth()) }
    var customEnd by remember { mutableLongStateOf(DateUtils.endOfToday()) }
    var showPhone by remember { mutableStateOf(true) }
    var showNotes by remember { mutableStateOf(true) }
    var showTxDesc by remember { mutableStateOf(true) }

    val year = remember { Calendar.getInstance().get(Calendar.YEAR) }
    val safeName = remember(person.fullName) { CardAndReportRenderer.sanitizeFileName(person.fullName) }

    val (rangeStart, rangeEnd, dateRangeText) = remember(period, customStart, customEnd, state.prefs.dateFormatStyle) {
        val now = System.currentTimeMillis()
        when (period) {
            MemberReportPeriod.ALL -> Triple(0L, Long.MAX_VALUE, "শুরু থেকে আজ পর্যন্ত")
            MemberReportPeriod.THIS_MONTH -> Triple(DateUtils.startOfMonth(), now, "${DateUtils.formatDate(DateUtils.startOfMonth(), state.prefs.dateFormatStyle)} – আজ")
            MemberReportPeriod.LAST_MONTH -> Triple(DateUtils.startOfLastMonth(), DateUtils.endOfLastMonth(), "${DateUtils.formatDate(DateUtils.startOfLastMonth(), state.prefs.dateFormatStyle)} – ${DateUtils.formatDate(DateUtils.endOfLastMonth(), state.prefs.dateFormatStyle)}")
            MemberReportPeriod.THIS_YEAR -> Triple(DateUtils.startOfYear(), now, "${DateUtils.formatDate(DateUtils.startOfYear(), state.prefs.dateFormatStyle)} – আজ")
            MemberReportPeriod.CUSTOM -> Triple(customStart, customEnd, "${DateUtils.formatDate(customStart, state.prefs.dateFormatStyle)} – ${DateUtils.formatDate(customEnd, state.prefs.dateFormatStyle)}")
        }
    }

    // Strictly THIS person's records from the real database!
    val personTxs = remember(state.transactions, personId, rangeStart, rangeEnd) {
        state.transactions
            .filter { it.personId == personId && it.timestamp in rangeStart..rangeEnd }
            .sortedByDescending { it.timestamp }
    }
    val summary = remember(personTxs) { CalculationEngine.calculateSummary(personTxs) }
    val options = remember(showPhone, showNotes, showTxDesc, period, dateRangeText) {
        IndividualReportOptions(
            showPhone = showPhone,
            showNotes = showNotes,
            showTxDescriptions = showTxDesc,
            periodLabelBn = period.labelBn,
            dateRangeText = dateRangeText
        )
    }

    val pdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        if (uri != null) onExportPdf(uri, person, personTxs, options)
    }
    val pngLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/png")) { uri ->
        if (uri != null) onExportPng(uri, person, personTxs, options)
    }
    val csvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) onExportCsv(uri, "${person.fullName} — ${period.labelBn} রিপোর্ট", personTxs)
    }

    fun pickCustomRange() {
        val cal = Calendar.getInstance()
        DatePickerDialog(context, { _, y1, m1, d1 ->
            val s = Calendar.getInstance().apply { set(y1, m1, d1, 0, 0, 0); set(Calendar.MILLISECOND, 0) }
            customStart = s.timeInMillis
            DatePickerDialog(context, { _, y2, m2, d2 ->
                val e = Calendar.getInstance().apply { set(y2, m2, d2, 23, 59, 59); set(Calendar.MILLISECOND, 999) }
                customEnd = e.timeInMillis
                period = MemberReportPeriod.CUSTOM
            }, y1, m1, d1).show()
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("member_report_back_btn")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "পিছনে", tint = colors.textPrimary)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("ব্যক্তিগত রিপোর্ট", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                    Text("${person.fullName} • ${period.labelBn}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                }
                OriginalParaLogo(size = 42.dp)
            }
        }

        // Period Filter Chips
        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MemberReportPeriod.entries.forEach { p ->
                    CrystalSecondaryChip(
                        label = p.labelBn,
                        selected = period == p,
                        icon = if (p == MemberReportPeriod.CUSTOM) Icons.Rounded.DateRange else null,
                        selectedGradient = listOf(SunshineYellow, Color(0xFFFF9800)),
                        onClick = { if (p == MemberReportPeriod.CUSTOM) pickCustomRange() else period = p }
                    )
                }
            }
        }

        // Yellow Funny PARA Summary Preview Card
        item {
            GlassCard(
                shape = RoundedCornerShape(28.dp),
                tintColor = if (colors.isDark) Color(0xD93B3008) else Color(0xF5FFF6C2),
                borderColor = SunshineYellow,
                contentPadding = PaddingValues(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ParaBuddyMascot(
                            mood = if (summary.netBalancePoisha >= 0L) BuddyMood.HAPPY else BuddyMood.WORRIED,
                            size = 64.dp,
                            animate = state.prefs.mascotAnimationEnabled
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(person.fullName, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                            Text("সময়কাল: $dateRangeText", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            Text("নিট: ${CalculationEngine.formatPoisha(summary.netBalancePoisha, sym, showSign = true)}", style = MoneyDisplayMedium, color = if (summary.netBalancePoisha >= 0L) colors.receivable else colors.payable)
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ReportMiniStat("মোট ধার দিয়েছি", CalculationEngine.formatPoisha(summary.totalLentPoisha, sym), colors.receivable, Modifier.weight(1f))
                        ReportMiniStat("ফেরত পেয়েছি", CalculationEngine.formatPoisha(summary.totalReceivedPoisha, sym), colors.received, Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ReportMiniStat("মোট ধার নিয়েছি", CalculationEngine.formatPoisha(summary.totalBorrowedPoisha, sym), colors.payable, Modifier.weight(1f))
                        ReportMiniStat("ফেরত দিয়েছি", CalculationEngine.formatPoisha(summary.totalRepaidPoisha, sym), colors.repaid, Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("বাকি পাওনা: ${CalculationEngine.formatPoisha(summary.totalReceivablePoisha.coerceAtLeast(0L), sym)}", style = MoneyBody, color = colors.receivable)
                        Text("বাকি দেনা: ${CalculationEngine.formatPoisha(summary.totalPayablePoisha.coerceAtLeast(0L), sym)}", style = MoneyBody, color = colors.payable)
                    }
                    val prog = if (summary.totalLentPoisha > 0L) summary.receivableRepaidPercent else summary.payableRepaidPercent
                    Text(
                        "আদায়/শোধ অগ্রগতি: ${CalculationEngine.formatPercent(prog)} (বাকি ${CalculationEngine.formatPercent((100.0 - prog).coerceAtLeast(0.0))})",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textPrimary
                    )
                    CrystalProgressBar(
                        progress = (prog / 100.0).toFloat(),
                        modifier = Modifier.fillMaxWidth().height(10.dp),
                        gradient = listOf(LimeGreen, CrystalCyan)
                    )
                }
            }
        }

        // Privacy Toggles before Export
        item {
            GlassCard(shape = LeafCardShape(false), strong = true, contentPadding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("প্রাইভেসি সেটিংস (রিপোর্টে কী দেখাবেন)", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                    PrivacySwitch("ফোন নম্বর দেখান", showPhone) { showPhone = it }
                    PrivacySwitch("ব্যক্তিগত নোট দেখান", showNotes) { showNotes = it }
                    PrivacySwitch("লেনদেনের বিবরণ দেখান", showTxDesc) { showTxDesc = it }
                }
            }
        }

        // Export Buttons: PDF, PNG (1080×1350), CSV, Share
        item {
            GlassCard(shape = LeafCardShape(true), strong = true, contentPadding = PaddingValues(16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("ফরম্যাট বেছে ডাউনলোড বা শেয়ার করুন", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CrystalButton(
                            onClick = { pdfLauncher.launch("PARA_${safeName}_Debt_Report_${year}.pdf") },
                            gradientColors = listOf(CoralPayable, Color(0xFFFF7A59)),
                            modifier = Modifier.weight(1f),
                            testTag = "member_export_pdf_btn"
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("PDF")
                        }
                        CrystalButton(
                            onClick = { pngLauncher.launch("PARA_${safeName}_Debt_Report_${year}.png") },
                            gradientColors = listOf(CrystalAqua, SoftPurple),
                            modifier = Modifier.weight(1f),
                            testTag = "member_export_png_btn"
                        ) {
                            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("PNG")
                        }
                        CrystalButton(
                            onClick = { csvLauncher.launch("PARA_${safeName}_Debt_Report_${year}.csv") },
                            gradientColors = listOf(LimeGreen, CrystalAqua),
                            modifier = Modifier.weight(1f),
                            testTag = "member_export_csv_btn"
                        ) {
                            Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("CSV")
                        }
                    }
                    CrystalButton(
                        onClick = { onSharePng(person, personTxs, options) },
                        gradientColors = listOf(SunshineYellow, Color(0xFFFF8A00)),
                        contentColor = Color(0xFF0B1F3A),
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "member_share_png_btn"
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("রিপোর্ট ইমেজ (1080×1350) শেয়ার করুন")
                    }
                }
            }
        }

        // Complete Transaction List Preview
        item {
            Text("লেনদেন তালিকা (${personTxs.size}টি)", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
        }
        items(personTxs, key = { "mr_tx_${it.id}" }) { tx ->
            TransactionRowCard(
                tx = tx,
                personName = person.fullName,
                currencySymbol = sym,
                dateFormat = state.prefs.dateFormatStyle,
                onClick = {}
            )
        }
    }
}

@Composable
private fun ReportMiniStat(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    GlassCard(modifier = modifier, contentPadding = PaddingValues(10.dp), borderColor = accent.copy(alpha = 0.45f)) {
        Column {
            Text(label, style = MaterialTheme.typography.labelSmall, color = ParaTheme.colors.textSecondary)
            Text(value, style = MoneyBody, color = accent)
        }
    }
}

@Composable
private fun PrivacySwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = ParaTheme.colors.textPrimary)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
