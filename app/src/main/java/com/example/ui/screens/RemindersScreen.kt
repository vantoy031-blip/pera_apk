package com.example.ui.screens

import android.Manifest
import android.app.DatePickerDialog
import android.os.Build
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddAlarm
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.ReminderEntity
import com.example.domain.CalculationEngine
import com.example.ui.components.BuddyBannerCard
import com.example.ui.components.BuddyMood
import com.example.ui.components.CrystalButton
import com.example.ui.components.CrystalSecondaryChip
import com.example.ui.components.GlassBadge
import com.example.ui.components.GlassCard
import com.example.ui.theme.CoralPayable
import com.example.ui.theme.CrystalAqua
import com.example.ui.theme.LimeGreen
import com.example.ui.theme.MoneyBody
import com.example.ui.theme.ParaTheme
import com.example.ui.theme.SunshineYellow
import com.example.utils.DateUtils
import com.example.utils.NotificationHelper
import com.example.viewmodel.ParaUiState
import java.util.Calendar

@Composable
fun RemindersScreen(
    state: ParaUiState,
    onBack: () -> Unit,
    onAddReminder: (personId: Long, title: String, msg: String, amount: String, dueDate: Long) -> Unit,
    onToggleComplete: (ReminderEntity) -> Unit,
    onDeleteReminder: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val colors = ParaTheme.colors
    val sym = state.prefs.currencyStyle.symbol

    var permissionGranted by remember { mutableStateOf(NotificationHelper.hasNotificationPermission(context)) }
    var showAddDialog by remember { mutableStateOf(false) }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        permissionGranted = granted
    }

    val completed = state.reminders.filter { it.isCompleted }.sortedByDescending { it.completedAt ?: it.dueDate }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "পিছনে", tint = colors.textPrimary)
                }
                Text("রিমাইন্ডার", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary, modifier = Modifier.weight(1f))
                CrystalButton(
                    onClick = { showAddDialog = true },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    testTag = "add_reminder_btn"
                ) {
                    Icon(Icons.Rounded.AddAlarm, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("নতুন", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // Honest Notification Permission Status Banner
        item {
            GlassCard(
                borderColor = (if (permissionGranted) LimeGreen else SunshineYellow).copy(alpha = 0.55f),
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        if (permissionGranted) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                        contentDescription = null,
                        tint = if (permissionGranted) LimeGreen else colors.warning
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (permissionGranted) "নোটিফিকেশন চালু আছে" else "নোটিফিকেশন অনুমতি দেওয়া হয়নি",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary
                        )
                        Text(
                            if (permissionGranted) "টাকা ফেরতের সময় হলে সুন্দরভাবে মনে করিয়ে দেবো।"
                            else "অনুমতি না দিলে শুধুমাত্র অ্যাপের ভিতরে রিমাইন্ডার দেখা যাবে।",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                    if (!permissionGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        CrystalButton(
                            onClick = { permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Text("চালু", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        if (state.overdueReminders.isNotEmpty()) {
            item { Text("মেয়াদোত্তীর্ণ (${state.overdueReminders.size})", style = MaterialTheme.typography.titleMedium, color = CoralPayable) }
            items(state.overdueReminders, key = { "ov_${it.id}" }) { r ->
                ReminderCard(r, sym, state.prefs.dateFormatStyle, isOverdue = true, onToggle = { onToggleComplete(r) }, onDelete = { onDeleteReminder(r.id) })
            }
        }

        if (state.upcomingReminders.isNotEmpty()) {
            item { Text("আসন্ন রিমাইন্ডার (${state.upcomingReminders.size})", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary) }
            items(state.upcomingReminders, key = { "up_${it.id}" }) { r ->
                ReminderCard(r, sym, state.prefs.dateFormatStyle, isOverdue = false, onToggle = { onToggleComplete(r) }, onDelete = { onDeleteReminder(r.id) })
            }
        }

        if (state.overdueReminders.isEmpty() && state.upcomingReminders.isEmpty()) {
            item {
                BuddyBannerCard(
                    mood = BuddyMood.SLEEPING,
                    message = "কোনো বাকি রিমাইন্ডার নেই! আজকে শান্তিতে ঘুমাও!",
                    animate = state.prefs.mascotAnimationEnabled
                )
            }
        }

        if (completed.isNotEmpty()) {
            item { Text("সম্পন্ন ইতিহাস (${completed.size})", style = MaterialTheme.typography.titleMedium, color = colors.textSecondary) }
            items(completed, key = { "dn_${it.id}" }) { r ->
                ReminderCard(r, sym, state.prefs.dateFormatStyle, isOverdue = false, onToggle = { onToggleComplete(r) }, onDelete = { onDeleteReminder(r.id) })
            }
        }
    }

    if (showAddDialog) {
        AddReminderDialog(
            state = state,
            onDismiss = { showAddDialog = false },
            onSave = { pid, title, msg, amt, due ->
                onAddReminder(pid, title, msg, amt, due)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun ReminderCard(
    r: ReminderEntity,
    sym: String,
    dateFmt: com.example.data.prefs.DateFormatStyle,
    isOverdue: Boolean,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = ParaTheme.colors
    val accent = when {
        r.isCompleted -> LimeGreen
        isOverdue -> CoralPayable
        else -> CrystalAqua
    }
    GlassCard(borderColor = accent.copy(alpha = 0.5f), contentPadding = PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            IconButton(onClick = onToggle) {
                Icon(
                    Icons.Rounded.CheckCircle,
                    contentDescription = "সম্পন্ন চিহ্নিত করুন",
                    tint = if (r.isCompleted) LimeGreen else colors.textSecondary.copy(alpha = 0.5f)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(r.title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                    if (isOverdue && !r.isCompleted) GlassBadge("বাকি", CoralPayable)
                }
                Text(r.message, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                Text(
                    "তারিখ: ${DateUtils.formatDate(r.dueDate, dateFmt)} • ${CalculationEngine.formatPoisha(r.amountPoisha, sym)}",
                    style = MoneyBody,
                    color = accent
                )
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "মুছুন", tint = colors.textSecondary)
            }
        }
    }
}

@Composable
private fun AddReminderDialog(
    state: ParaUiState,
    onDismiss: () -> Unit,
    onSave: (Long, String, String, String, Long) -> Unit
) {
    val context = LocalContext.current
    var selectedPersonId by remember { mutableStateOf(state.people.firstOrNull()?.id) }
    var title by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("ভাই, টাকা ফেরতের দিন চলে এসেছে!") }
    var amount by remember { mutableStateOf("") }
    var dueDate by remember { mutableLongStateOf(System.currentTimeMillis() + 3 * 86_400_000L) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("নতুন রিমাইন্ডার") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (state.people.isEmpty()) {
                    Text("রিমাইন্ডার দিতে আগে 'মানুষজন' থেকে একজন ব্যক্তি যোগ করুন।", color = CoralPayable)
                } else {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        state.people.forEach { p ->
                            CrystalSecondaryChip(
                                label = p.fullName,
                                selected = selectedPersonId == p.id,
                                onClick = { selectedPersonId = p.id }
                            )
                        }
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("শিরোনাম") }, singleLine = true, shape = RoundedCornerShape(14.dp))
                    OutlinedTextField(value = amount, onValueChange = { amount = it }, label = { Text("টাকার পরিমাণ") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, shape = RoundedCornerShape(14.dp))
                    OutlinedTextField(value = message, onValueChange = { message = it }, label = { Text("বার্তা") }, maxLines = 2, shape = RoundedCornerShape(14.dp))
                    CrystalSecondaryChip(
                        label = "তারিখ: ${DateUtils.formatDate(dueDate, state.prefs.dateFormatStyle)}",
                        selected = true,
                        onClick = {
                            val cal = Calendar.getInstance().apply { timeInMillis = dueDate }
                            DatePickerDialog(context, { _, y, m, d ->
                                cal.set(y, m, d, 10, 0, 0)
                                dueDate = cal.timeInMillis
                            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
                        }
                    )
                }
            }
        },
        confirmButton = {
            CrystalButton(
                onClick = {
                    val pid = selectedPersonId ?: return@CrystalButton
                    onSave(pid, title.ifBlank { "টাকা ফেরতের রিমাইন্ডার" }, message, amount, dueDate)
                },
                enabled = selectedPersonId != null
            ) {
                Text("সেভ করুন")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল") } }
    )
}
