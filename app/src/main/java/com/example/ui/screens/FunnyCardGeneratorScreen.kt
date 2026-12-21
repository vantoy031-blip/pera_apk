package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.export.CardAndReportRenderer
import com.example.data.export.CardAspectMode
import com.example.data.export.CardBgTheme
import com.example.data.export.CardGlassStyle
import com.example.data.export.CardTemplate
import com.example.data.export.DebtCardConfig
import com.example.data.local.DebtCardHistoryEntity
import com.example.data.local.PersonEntity
import com.example.domain.CalculationEngine
import com.example.ui.components.BuddyBannerCard
import com.example.ui.components.BuddyMood
import com.example.ui.components.CrystalButton
import com.example.ui.components.CrystalProgressBar
import com.example.ui.components.CrystalSecondaryChip
import com.example.ui.components.GlassBadge
import com.example.ui.components.GlassCard
import com.example.ui.components.OriginalParaLogo
import com.example.ui.components.ParaBuddyMascot
import com.example.ui.theme.CoralPayable
import com.example.ui.theme.CrystalAqua
import com.example.ui.theme.CrystalCyan
import com.example.ui.theme.LimeGreen
import com.example.ui.theme.MoneyBody
import com.example.ui.theme.ParaTheme
import com.example.ui.theme.SoftPurple
import com.example.ui.theme.SunshineYellow
import com.example.utils.DateUtils
import com.example.viewmodel.ParaUiState

@Composable
fun FunnyCardGeneratorScreen(
    state: ParaUiState,
    initialPersonId: Long? = null,
    onBack: () -> Unit,
    onExportPng: (Uri, PersonEntity, DebtCardConfig) -> Unit,
    onExportPdf: (Uri, PersonEntity, DebtCardConfig) -> Unit,
    onSharePng: (PersonEntity, DebtCardConfig) -> Unit,
    onSaveHistoryOnly: (PersonEntity, DebtCardConfig) -> Unit,
    onDeleteHistory: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val colors = ParaTheme.colors
    val sym = state.prefs.currencyStyle.symbol

    var showHistoryTab by remember { mutableStateOf(false) }

    // Default to first person who owes money, or initialPersonId
    var selectedPersonId by remember {
        mutableStateOf(
            initialPersonId
                ?: state.peopleSummaries.firstOrNull { it.receivableRemainingPoisha > 0L }?.person?.id
                ?: state.people.firstOrNull()?.id
        )
    }

    var template by remember { mutableStateOf(CardTemplate.FUNNY_REMINDER) }
    var headline by remember { mutableStateOf(CardTemplate.FUNNY_REMINDER.defaultHeadline) }
    var customMessage by remember { mutableStateOf(CardTemplate.FUNNY_REMINDER.defaultMessage) }
    var mood by remember { mutableStateOf(CardTemplate.FUNNY_REMINDER.defaultMood) }
    var bgTheme by remember { mutableStateOf(CardTemplate.FUNNY_REMINDER.defaultBg) }
    var glassStyle by remember { mutableStateOf(CardGlassStyle.FROSTED) }
    var aspectMode by remember { mutableStateOf(CardAspectMode.PORTRAIT) }
    var showPhone by remember { mutableStateOf(false) }
    var showNotes by remember { mutableStateOf(false) }
    var showDueDate by remember { mutableStateOf(true) }

    val selectedPerson = state.peopleMap[selectedPersonId]
    val pSummary = remember(selectedPerson, state.transactions) {
        selectedPerson?.let { CalculationEngine.calculatePersonSummary(it, state.transactions) }
    }
    val dueDate = remember(selectedPersonId, state.reminders) {
        state.reminders.firstOrNull { it.personId == selectedPersonId && !it.isCompleted }?.dueDate
    }

    val config = remember(selectedPersonId, template, headline, customMessage, mood, bgTheme, glassStyle, aspectMode, showPhone, showNotes, showDueDate) {
        DebtCardConfig(
            personId = selectedPersonId ?: 0L,
            template = template,
            headline = headline,
            message = customMessage,
            mood = mood,
            bgTheme = bgTheme,
            glassStyle = glassStyle,
            aspectMode = aspectMode,
            showPhone = showPhone,
            showNotes = showNotes,
            showDueDate = showDueDate
        )
    }

    val pngLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/png")) { uri ->
        if (uri != null && selectedPerson != null) onExportPng(uri, selectedPerson, config)
    }
    val pdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        if (uri != null && selectedPerson != null) onExportPdf(uri, selectedPerson, config)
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
                IconButton(onClick = onBack, modifier = Modifier.testTag("card_gen_back_btn")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "পিছনে", tint = colors.textPrimary)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("কার্ড বানান 🎨", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                    Text("মজার ও ভদ্র তাগাদা কার্ড • আসল হিসাব থেকে", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                }
                CrystalSecondaryChip(
                    label = if (showHistoryTab) "নতুন কার্ড" else "হিস্টোরি (${state.cardHistory.size})",
                    selected = showHistoryTab,
                    icon = Icons.Rounded.History,
                    onClick = { showHistoryTab = !showHistoryTab },
                    testTag = "card_history_toggle_btn"
                )
            }
        }

        if (showHistoryTab) {
            if (state.cardHistory.isEmpty()) {
                item {
                    BuddyBannerCard(
                        mood = BuddyMood.SLEEPING,
                        message = "এখনো কোনো কার্ড তৈরি করা হয়নি!",
                        subtitle = "বন্ধুকে মজার কার্ড বানিয়ে পাঠালে এখানে হিস্টোরি জমে থাকবে।",
                        animate = state.prefs.mascotAnimationEnabled
                    )
                }
            } else {
                items(state.cardHistory, key = { "ch_${it.id}" }) { entry: DebtCardHistoryEntity ->
                    val currentPSum = state.peopleSummaries.find { it.person.id == entry.personId }
                    GlassCard(contentPadding = PaddingValues(14.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(entry.personName, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                GlassBadge(entry.exportFormat, CrystalAqua)
                            }
                            Text("${entry.templateLabelBn} • ${DateUtils.formatDateTime(entry.createdAt)}", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                            Text("“${entry.customMessage}”", style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val latestRem = currentPSum?.let { if (it.totalLentPoisha > 0) it.receivableRemainingPoisha else it.payableRemainingPoisha } ?: entry.snapshotRemainingPoisha
                                Text(
                                    "আগের: ${CalculationEngine.formatPoisha(entry.snapshotRemainingPoisha, sym)} → এখন: ${CalculationEngine.formatPoisha(latestRem, sym)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.receivable
                                )
                                Row {
                                    if (state.peopleMap.containsKey(entry.personId)) {
                                        IconButton(onClick = {
                                            selectedPersonId = entry.personId
                                            template = CardTemplate.entries.find { it.id == entry.templateId } ?: CardTemplate.CUSTOM
                                            headline = entry.headline
                                            customMessage = entry.customMessage
                                            mood = runCatching { BuddyMood.valueOf(entry.mascotMood) }.getOrDefault(BuddyMood.CONFUSED)
                                            bgTheme = CardBgTheme.entries.find { it.id == entry.bgThemeId } ?: CardBgTheme.SUNNY_YELLOW
                                            glassStyle = CardGlassStyle.entries.find { it.id == entry.glassStyleId } ?: CardGlassStyle.FROSTED
                                            aspectMode = CardAspectMode.entries.find { it.id == entry.aspectMode } ?: CardAspectMode.PORTRAIT
                                            showPhone = entry.showPhone
                                            showNotes = entry.showNotes
                                            showDueDate = entry.showDueDate
                                            showHistoryTab = false
                                        }) {
                                            Icon(Icons.Rounded.Refresh, contentDescription = "আপডেট করে আবার বানান", tint = CrystalAqua)
                                        }
                                    }
                                    IconButton(onClick = { onDeleteHistory(entry.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "মুছুন", tint = CoralPayable)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else if (state.people.isEmpty()) {
            item {
                BuddyBannerCard(
                    mood = BuddyMood.CONFUSED,
                    message = "কার্ড বানানোর আগে 'মানুষজন' সেকশনে অন্তত একজন ব্যক্তি যোগ করুন!",
                    animate = state.prefs.mascotAnimationEnabled
                )
            }
        } else {
            // Step 1: Select Person
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("১. ব্যক্তি নির্বাচন করুন", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        state.people.forEach { p ->
                            CrystalSecondaryChip(
                                label = p.fullName,
                                selected = selectedPersonId == p.id,
                                onClick = { selectedPersonId = p.id }
                            )
                        }
                    }
                }
            }

            // Step 2: Live WYSIWYG Preview Card
            if (selectedPerson != null && pSummary != null) {
                item {
                    LiveDebtCardPreview(
                        person = selectedPerson,
                        summary = pSummary,
                        dueDate = dueDate,
                        config = config,
                        currencySymbol = sym,
                        animateMascot = state.prefs.mascotAnimationEnabled
                    )
                }
            }

            // Step 3: Select 1 of 6 Original Templates
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("২. টেমপ্লেট বেছে নিন (৬টি ডিজাইন)", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CardTemplate.entries.forEach { t ->
                            CrystalSecondaryChip(
                                label = t.labelBn,
                                selected = template == t,
                                selectedGradient = listOf(t.defaultBg.accentColor, CrystalAqua),
                                onClick = {
                                    template = t
                                    headline = t.defaultHeadline
                                    customMessage = t.defaultMessage
                                    mood = t.defaultMood
                                    bgTheme = t.defaultBg
                                },
                                testTag = "card_tpl_${t.id.lowercase()}"
                            )
                        }
                    }
                }
            }

            // Step 4: Customize Text, Mood, Background, Glass Style, Layout & Privacy
            item {
                GlassCard(strong = true, contentPadding = PaddingValues(16.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("৩. কাস্টমাইজ করুন (আসল হিসাব অপরিবর্তিত থাকবে)", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                        OutlinedTextField(
                            value = headline,
                            onValueChange = { headline = it },
                            label = { Text("মজার হেডলাইন") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = customMessage,
                            onValueChange = { customMessage = it },
                            label = { Text("কাস্টম বার্তা (ভদ্র ও বন্ধুত্বপূর্ণ)") },
                            maxLines = 2,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text("ম্যাসকটের এক্সপ্রেশন", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            BuddyMood.entries.forEach { m ->
                                CrystalSecondaryChip(
                                    label = m.name.lowercase().replaceFirstChar { it.uppercase() },
                                    selected = mood == m,
                                    icon = m.badgeIcon,
                                    selectedGradient = listOf(m.badgeColor, CrystalAqua),
                                    onClick = { mood = m }
                                )
                            }
                        }

                        Text("ব্যাকগ্রাউন্ড থিম", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            CardBgTheme.entries.forEach { th ->
                                CrystalSecondaryChip(
                                    label = th.labelBn,
                                    selected = bgTheme == th,
                                    selectedGradient = listOf(th.topColor, th.bottomColor),
                                    onClick = { bgTheme = th }
                                )
                            }
                        }

                        Text("ক্রিস্টাল গ্লাস স্টাইল ও সাইজ", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            CardGlassStyle.entries.forEach { gs ->
                                CrystalSecondaryChip(
                                    label = gs.labelBn,
                                    selected = glassStyle == gs,
                                    onClick = { glassStyle = gs }
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CardAspectMode.entries.forEach { am ->
                                CrystalSecondaryChip(
                                    label = am.labelBn,
                                    selected = aspectMode == am,
                                    onClick = { aspectMode = am },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Text("প্রাইভেসি (কোন তথ্য দেখাবেন)", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                        MiniSwitch("ফোন নম্বর দেখান", showPhone) { showPhone = it }
                        MiniSwitch("ব্যক্তিগত নোট দেখান", showNotes) { showNotes = it }
                        MiniSwitch("ফেরতের তারিখ দেখান", showDueDate) { showDueDate = it }
                    }
                }
            }

            // Step 5: Export & Share Controls
            if (selectedPerson != null) {
                val safeName = CardAndReportRenderer.sanitizeFileName(selectedPerson.fullName)
                item {
                    GlassCard(strong = true, borderColor = SunshineYellow.copy(alpha = 0.7f)) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("৪. ডাউনলোড ও শেয়ার করুন", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CrystalButton(
                                    onClick = { pngLauncher.launch("PARA_${safeName}_Funny_Card.png") },
                                    gradientColors = listOf(CrystalAqua, SoftPurple),
                                    modifier = Modifier.weight(1f),
                                    testTag = "card_export_png_btn"
                                ) {
                                    Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("PNG")
                                }
                                CrystalButton(
                                    onClick = { pdfLauncher.launch("PARA_${safeName}_Funny_Card.pdf") },
                                    gradientColors = listOf(CoralPayable, Color(0xFFFF7A59)),
                                    modifier = Modifier.weight(1f),
                                    testTag = "card_export_pdf_btn"
                                ) {
                                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("PDF")
                                }
                                CrystalButton(
                                    onClick = { onSaveHistoryOnly(selectedPerson, config) },
                                    gradientColors = listOf(LimeGreen, CrystalAqua),
                                    modifier = Modifier.weight(1f),
                                    testTag = "card_save_history_btn"
                                ) {
                                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("সেভ")
                                }
                            }
                            CrystalButton(
                                onClick = { onSharePng(selectedPerson, config) },
                                gradientColors = listOf(SunshineYellow, Color(0xFFFF8A00)),
                                contentColor = Color(0xFF0B1F3A),
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "card_share_btn"
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("বন্ধুকে কার্ড শেয়ার করুন (${aspectMode.widthPx}×${aspectMode.heightPx})")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveDebtCardPreview(
    person: PersonEntity,
    summary: CalculationEngine.PersonBalanceSummary,
    dueDate: Long?,
    config: DebtCardConfig,
    currencySymbol: String,
    animateMascot: Boolean
) {
    val ratio = if (config.aspectMode == CardAspectMode.SQUARE) 1f else 0.8f
    val bg = config.bgTheme
    val cardBg = when {
        config.glassStyle == CardGlassStyle.COMIC_POP -> Color.White
        config.glassStyle == CardGlassStyle.NEON_CRYSTAL -> Color(0xD90B1F3A)
        !bg.isLight -> Color(0x45FFFFFF)
        else -> Color(0xE8FFFFFF)
    }
    val borderCol = when (config.glassStyle) {
        CardGlassStyle.COMIC_POP -> Color(0xFF0B1F3A)
        CardGlassStyle.NEON_CRYSTAL -> Color(0xFF00F5FF)
        CardGlassStyle.FROSTED -> Color.White.copy(alpha = 0.88f)
    }
    val textInk = if (config.glassStyle == CardGlassStyle.NEON_CRYSTAL) Color.White else if (config.glassStyle == CardGlassStyle.COMIC_POP) Color(0xFF0B1F3A) else bg.inkColor
    val subInk = if (config.glassStyle == CardGlassStyle.NEON_CRYSTAL) Color(0xFFB8ECFF) else textInk.copy(alpha = 0.72f)

    val origPoisha = if (summary.totalLentPoisha > 0L) summary.totalLentPoisha else summary.totalBorrowedPoisha
    val repaidPoisha = if (summary.totalLentPoisha > 0L) summary.totalReceivedPoisha else summary.totalRepaidPoisha
    val remPoisha = if (summary.totalLentPoisha > 0L) summary.receivableRemainingPoisha else summary.payableRemainingPoisha
    val pct = CalculationEngine.safePercentage(repaidPoisha, origPoisha)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(ratio)
            .shadow(16.dp, RoundedCornerShape(30.dp))
            .clip(RoundedCornerShape(30.dp))
            .background(Brush.linearGradient(listOf(bg.topColor, bg.bottomColor)))
            .padding(14.dp)
            .testTag("live_debt_card_preview")
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(24.dp),
            color = cardBg,
            border = BorderStroke(if (config.glassStyle == CardGlassStyle.COMIC_POP) 3.dp else 1.8.dp, borderCol)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OriginalParaLogo(size = 44.dp)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(bg.accentColor)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(config.template.badgeText, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Text(
                    text = config.headline.ifBlank { config.template.defaultHeadline },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = textInk,
                    textAlign = TextAlign.Center,
                    maxLines = 2
                )

                ParaBuddyMascot(
                    mood = config.mood,
                    size = if (config.aspectMode == CardAspectMode.SQUARE) 78.dp else 102.dp,
                    animate = animateMascot
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (config.glassStyle == CardGlassStyle.NEON_CRYSTAL) Color(0x3300F5FF) else Color(0xF0FFF9DB))
                        .border(1.2.dp, bg.accentColor, RoundedCornerShape(16.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "“${config.message.ifBlank { config.template.defaultMessage }}”",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = if (config.glassStyle == CardGlassStyle.NEON_CRYSTAL) Color.White else Color(0xFF0B1F3A),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 2
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val info = buildList {
                        add(person.fullName)
                        if (config.showPhone && person.phoneNumber.isNotBlank()) add(person.phoneNumber)
                        if (config.showNotes && person.notes.isNotBlank()) add(person.notes.take(18))
                    }.joinToString(" • ")
                    Text(info, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = textInk)
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.White.copy(alpha = if (config.glassStyle == CardGlassStyle.NEON_CRYSTAL) 0.14f else 0.72f))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                        PreviewStat("মূল", CalculationEngine.formatPoisha(origPoisha, currencySymbol), textInk)
                        PreviewStat("পরিশোধিত", CalculationEngine.formatPoisha(repaidPoisha, currencySymbol), LimeGreen)
                        PreviewStat("বাকি", CalculationEngine.formatPoisha(remPoisha, currencySymbol), CoralPayable)
                    }
                    CrystalProgressBar(
                        progress = (pct / 100.0).toFloat(),
                        modifier = Modifier.fillMaxWidth().height(8.dp),
                        gradient = listOf(LimeGreen, CrystalCyan)
                    )
                    Text(
                        text = "পরিশোধ অগ্রগতি: ${CalculationEngine.formatPercent(pct)}" +
                            if (config.showDueDate && dueDate != null) " • তারিখ: ${DateUtils.formatDate(dueDate)}" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = subInk,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Text(
                    text = "PARA (প্যারা) • Inaya's Home Software",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = subInk
                )
            }
        }
    }
}

@Composable
private fun PreviewStat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = color.copy(alpha = 0.8f))
        Text(value, style = MoneyBody.copy(fontSize = 13.sp), color = color)
    }
}

@Composable
private fun MiniSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = ParaTheme.colors.textPrimary)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
