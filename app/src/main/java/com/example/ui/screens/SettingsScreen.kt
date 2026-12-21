package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.export.BackupPayload
import com.example.data.prefs.CurrencyStyle
import com.example.data.prefs.DateFormatStyle
import com.example.data.prefs.ThemeMode
import com.example.ui.components.CrystalButton
import com.example.ui.components.CrystalSecondaryChip
import com.example.ui.components.GlassCard
import com.example.ui.theme.CoralPayable
import com.example.ui.theme.CrystalAqua
import com.example.ui.theme.CrystalCyan
import com.example.ui.theme.LimeGreen
import com.example.ui.theme.ParaTheme
import com.example.ui.theme.SoftPurple
import com.example.ui.theme.SunshineYellow
import com.example.viewmodel.ParaUiState

@Composable
fun SettingsScreen(
    state: ParaUiState,
    pendingRestore: BackupPayload?,
    onBack: () -> Unit,
    onOpenAbout: () -> Unit,
    onReplayIntro: () -> Unit,
    onSetTheme: (ThemeMode) -> Unit,
    onSetIntro: (Boolean) -> Unit,
    onSetSound: (Boolean) -> Unit,
    onSetMascotAnim: (Boolean) -> Unit,
    onSetReminders: (Boolean) -> Unit,
    onSetCurrency: (CurrencyStyle) -> Unit,
    onSetDateFormat: (DateFormatStyle) -> Unit,
    onExportJsonBackup: (Uri) -> Unit,
    onInspectBackupFile: (Uri) -> Unit,
    onConfirmRestore: () -> Unit,
    onCancelRestore: () -> Unit,
    onExportAllCsv: (Uri) -> Unit,
    onLoadDemo: () -> Unit,
    onClearDemo: () -> Unit,
    onClearAllData: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val colors = ParaTheme.colors
    val context = LocalContext.current
    var showClearConfirm by remember { mutableStateOf(false) }

    val jsonExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) onExportJsonBackup(uri)
    }
    val jsonImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onInspectBackupFile(uri)
    }
    val csvExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) onExportAllCsv(uri)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_btn")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "পিছনে", tint = colors.textPrimary)
                }
                Text("সেটিংস (Settings)", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
            }
        }

        // Theme Selection
        item {
            GlassCard(strong = true) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("থিম নির্বাচন (Theme)", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { m ->
                            CrystalSecondaryChip(
                                label = m.labelBn,
                                selected = state.prefs.themeMode == m,
                                onClick = { onSetTheme(m) },
                                modifier = Modifier.weight(1f),
                                testTag = "theme_${m.name.lowercase()}"
                            )
                        }
                    }
                }
            }
        }

        // Experience Toggles
        item {
            GlassCard(strong = true) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("অ্যাপ অভিজ্ঞতা", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    ToggleRow("ইন্ট্রো অ্যানিমেশন চালু রাখুন", state.prefs.showIntroAnimation, onSetIntro)
                    ToggleRow("সাউন্ড ইফেক্ট (কয়েন ও ক্লিক)", state.prefs.soundEnabled, onSetSound)
                    ToggleRow("ম্যাসকট অ্যানিমেশন (PARA BUDDY)", state.prefs.mascotAnimationEnabled, onSetMascotAnim)
                    ToggleRow("রিমাইন্ডার নোটিফিকেশন", state.prefs.remindersEnabled, onSetReminders)
                    CrystalSecondaryChip(
                        label = "ইন্ট্রো অ্যানিমেশন আবার দেখুন",
                        selected = false,
                        icon = Icons.Rounded.PlayArrow,
                        onClick = onReplayIntro,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Currency & Date Format
        item {
            GlassCard(strong = true) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("মুদ্রা ও তারিখ ফরম্যাট", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CurrencyStyle.entries.forEach { c ->
                            CrystalSecondaryChip(
                                label = c.labelBn,
                                selected = state.prefs.currencyStyle == c,
                                onClick = { onSetCurrency(c) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DateFormatStyle.entries.forEach { d ->
                            CrystalSecondaryChip(
                                label = d.labelBn,
                                selected = state.prefs.dateFormatStyle == d,
                                onClick = { onSetDateFormat(d) }
                            )
                        }
                    }
                }
            }
        }

        // Backup, Restore & Storage Warning
        item {
            GlassCard(strong = true, borderColor = SunshineYellow.copy(alpha = 0.55f)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("ব্যাকআপ, রিস্টোর ও এক্সপোর্ট", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                        Icon(Icons.Rounded.Warning, contentDescription = null, tint = colors.warning, modifier = Modifier.size(18.dp))
                        Text(
                            "আপনার সব হিসাব এই ফোনেই অফলাইনে সংরক্ষিত থাকে। অ্যাপ আনইনস্টল বা ডাটা ক্লিয়ার করলে লোকাল ডাটা মুছে যেতে পারে—তাই নিয়মিত JSON ব্যাকআপ নিন!",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CrystalButton(
                            onClick = { jsonExportLauncher.launch("PARA_Backup.json") },
                            gradientColors = listOf(CrystalAqua, SoftPurple),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("JSON ব্যাকআপ", style = MaterialTheme.typography.labelLarge)
                        }
                        CrystalButton(
                            onClick = { jsonImportLauncher.launch(arrayOf("application/json", "*/*")) },
                            gradientColors = listOf(LimeGreen, CrystalAqua),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("রিস্টোর", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    CrystalButton(
                        onClick = { csvExportLauncher.launch("PARA_All_Transactions.csv") },
                        gradientColors = listOf(Color(0xFF0EA5E9), CrystalAqua),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("সম্পূর্ণ CSV এক্সপোর্ট")
                    }
                }
            }
        }

        // Optional Demo Mode & Danger Zone
        item {
            GlassCard(strong = true) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("ডেমো ও ডাটা ম্যানেজমেন্ট", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    if (state.hasDemoData) {
                        CrystalButton(
                            onClick = onClearDemo,
                            gradientColors = listOf(SunshineYellow, Color(0xFFFF8A00)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Science, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("ডেমো ডাটা মুছে ফেলুন")
                        }
                    } else {
                        CrystalButton(
                            onClick = onLoadDemo,
                            gradientColors = listOf(SoftPurple, CrystalAqua),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Science, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("নমুনা (Demo) ডাটা লোড করুন")
                        }
                    }
                    CrystalButton(
                        onClick = { showClearConfirm = true },
                        gradientColors = listOf(CoralPayable, Color(0xFFFF4D6D)),
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "clear_all_data_btn"
                    ) {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("সব অ্যাপ ডাটা মুছে ফেলুন")
                    }
                }
            }
        }

        // About & Developer Credit
        item {
            GlassCard(strong = true, modifier = Modifier.testTag("open_about_card")) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onOpenAbout)
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Rounded.Info, contentDescription = null, tint = CrystalAqua)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("PARA সম্পর্কে (About Software)", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                            Text(stringResource(R.string.developer_credit), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        }
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = colors.textSecondary)
                    }
                    CrystalButton(
                        onClick = { openDeveloperPage(context) },
                        gradientColors = listOf(Color(0xFF0096C7), CrystalCyan),
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        testTag = "settings_developer_page_button"
                    ) {
                        Text(
                            text = stringResource(R.string.developer_name),
                            style = MaterialTheme.typography.labelLarge
                        )
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }

    if (pendingRestore != null) {
        AlertDialog(
            onDismissRequest = onCancelRestore,
            title = { Text("ব্যাকআপ রিস্টোর নিশ্চিত করুন") },
            text = {
                Text(
                    "বৈধ ব্যাকআপ ফাইল পাওয়া গেছে:\n• ${pendingRestore.people.size} জন ব্যক্তি\n• ${pendingRestore.transactions.size} টি লেনদেন\n• ${pendingRestore.reminders.size} টি রিমাইন্ডার\n\nবর্তমান সব ডাটা প্রতিস্থাপন করতে চান?"
                )
            },
            confirmButton = {
                CrystalButton(onClick = onConfirmRestore) {
                    Text("হ্যাঁ, রিস্টোর করুন")
                }
            },
            dismissButton = {
                TextButton(onClick = onCancelRestore) { Text("বাতিল") }
            }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("সতর্কতা! সব ডাটা মুছবেন?") },
            text = { Text("এটি আপনার সব ব্যক্তি, লেনদেন, রিমাইন্ডার এবং অডিট লগ স্থায়ীভাবে মুছে ফেলবে। আগে ব্যাকআপ নিয়ে নিন!") },
            confirmButton = {
                CrystalButton(
                    onClick = {
                        onClearAllData()
                        showClearConfirm = false
                    },
                    gradientColors = listOf(CoralPayable, Color(0xFFFF4D6D))
                ) {
                    Text("হ্যাঁ, মুছে ফেলুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("না") }
            }
        )
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onToggle: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = ParaTheme.colors.textPrimary, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onToggle)
    }
}
