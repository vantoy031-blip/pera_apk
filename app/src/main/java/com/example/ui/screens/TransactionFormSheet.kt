package com.example.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.PersonEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.domain.CalculationEngine
import com.example.ui.components.CrystalButton
import com.example.ui.components.CrystalSecondaryChip
import com.example.ui.components.GlassCard
import com.example.ui.theme.CoralPayable
import com.example.ui.theme.CrystalAqua
import com.example.ui.theme.LimeGreen
import com.example.ui.theme.ParaTheme
import com.example.ui.theme.SoftPurple
import com.example.utils.DateUtils
import com.example.viewmodel.ParaUiState
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionFormSheet(
    state: ParaUiState,
    initialType: TransactionType = TransactionType.LENT,
    initialPersonId: Long? = null,
    initialAmount: String = "",
    editingTx: TransactionEntity? = null,
    onDismiss: () -> Unit,
    onAddQuickPerson: (String, String, (Long) -> Unit) -> Unit,
    onSaveNew: (personId: Long, type: TransactionType, amount: String, timestamp: Long, dueDate: Long?, note: String, attachmentUri: String) -> Unit,
    onSaveEdit: (existing: TransactionEntity, type: TransactionType, amount: String, timestamp: Long, dueDate: Long?, note: String, attachmentUri: String) -> Unit,
    onReverse: (TransactionEntity) -> Unit,
    onRestore: (TransactionEntity) -> Unit
) {
    val colors = ParaTheme.colors
    val context = LocalContext.current
    val sym = state.prefs.currencyStyle.symbol
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedType by remember { mutableStateOf(editingTx?.txType ?: initialType) }
    var selectedPersonId by remember {
        mutableStateOf(editingTx?.personId ?: initialPersonId ?: state.people.firstOrNull()?.id)
    }
    var amountText by remember {
        mutableStateOf(
            when {
                editingTx != null -> CalculationEngine.formatPlainPoisha(editingTx.amountPoisha)
                initialAmount.isNotBlank() -> initialAmount
                else -> ""
            }
        )
    }
    var timestamp by remember { mutableLongStateOf(editingTx?.timestamp ?: System.currentTimeMillis()) }
    var dueDate by remember { mutableStateOf(editingTx?.dueDate) }
    var note by remember { mutableStateOf(editingTx?.note ?: "") }
    var attachmentUri by remember { mutableStateOf(editingTx?.attachmentUri ?: "") }
    var validationMsg by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }

    var showQuickAddPerson by remember { mutableStateOf(false) }
    var showReverseConfirm by remember { mutableStateOf(false) }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) attachmentUri = uri.toString()
    }

    val selectedPersonSummary = remember(selectedPersonId, state.peopleSummaries) {
        state.peopleSummaries.find { it.person.id == selectedPersonId }
    }

    val liveValidation = remember(selectedType, amountText, selectedPersonId, state.transactions, editingTx) {
        if (amountText.isBlank() || selectedPersonId == null) null
        else {
            val activeForPerson = state.transactions.filter { it.personId == selectedPersonId && !it.isReversed }
            val poisha = CalculationEngine.parseTakaToPoisha(amountText)
            CalculationEngine.validateTransaction(selectedType, poisha, activeForPerson, editingTx?.id)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.glassSurfaceStrong
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (editingTx == null) "নতুন লেনদেন যোগ করুন" else "লেনদেন সম্পাদনা করুন",
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.textPrimary
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন")
                }
            }

            // Transaction Type Selector
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TransactionType.entries.forEach { t ->
                    val grad = when (t) {
                        TransactionType.LENT -> listOf(CrystalAqua, LimeGreen)
                        TransactionType.BORROWED -> listOf(CoralPayable, Color(0xFFFF7A59))
                        TransactionType.RECEIVED -> listOf(Color(0xFF0EA5E9), CrystalAqua)
                        TransactionType.REPAID -> listOf(SoftPurple, CrystalAqua)
                    }
                    CrystalSecondaryChip(
                        label = t.labelBn,
                        selected = selectedType == t,
                        selectedGradient = grad,
                        onClick = {
                            selectedType = t
                            validationMsg = null
                        },
                        testTag = "tx_type_${t.name.lowercase()}"
                    )
                }
            }

            // Person Picker
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("ব্যক্তি নির্বাচন করুন *", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                TextButton(
                    onClick = { showQuickAddPerson = true },
                    modifier = Modifier.testTag("quick_add_person_btn")
                ) {
                    Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("নতুন ব্যক্তি")
                }
            }

            if (state.people.isEmpty()) {
                GlassCard(
                    borderColor = colors.warning.copy(alpha = 0.5f),
                    contentPadding = PaddingValues(12.dp),
                    onClick = { showQuickAddPerson = true }
                ) {
                    Text(
                        "আগে অন্তত একজন ব্যক্তি যোগ করুন (এখানে ট্যাপ করুন)।",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textPrimary
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    state.people.forEach { person: PersonEntity ->
                        val selected = selectedPersonId == person.id
                        CrystalSecondaryChip(
                            label = person.fullName,
                            selected = selected,
                            onClick = {
                                if (editingTx == null) {
                                    selectedPersonId = person.id
                                    validationMsg = null
                                }
                            }
                        )
                    }
                }
            }

            // Live Balance Hint for Selected Person
            if (selectedPersonSummary != null) {
                GlassCard(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "বাকি পাওনা: ${CalculationEngine.formatPoisha(selectedPersonSummary.receivableRemainingPoisha, sym)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.receivable
                        )
                        Text(
                            "বাকি দেনা: ${CalculationEngine.formatPoisha(selectedPersonSummary.payableRemainingPoisha, sym)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.payable
                        )
                    }
                }
            }

            // Amount Input (BDT)
            OutlinedTextField(
                value = amountText,
                onValueChange = {
                    amountText = it
                    validationMsg = null
                },
                label = { Text("টাকার পরিমাণ ($sym) *") },
                placeholder = { Text("যেমন: 5000 বা 1250.50") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                isError = liveValidation is CalculationEngine.ValidationResult.Invalid || validationMsg != null,
                supportingText = {
                    val err = validationMsg ?: (liveValidation as? CalculationEngine.ValidationResult.Invalid)?.messageBn
                    if (err != null) Text(err, color = CoralPayable)
                },
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tx_amount_input")
            )

            // Date & Time Picker Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GlassCard(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(12.dp),
                    onClick = {
                        val cal = Calendar.getInstance().apply { timeInMillis = timestamp }
                        DatePickerDialog(context, { _, y, m, d ->
                            TimePickerDialog(context, { _, h, min ->
                                cal.set(y, m, d, h, min, 0)
                                timestamp = cal.timeInMillis
                            }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), false).show()
                        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
                    }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.CalendarToday, contentDescription = null, tint = CrystalAqua, modifier = Modifier.size(18.dp))
                        Column {
                            Text("তারিখ ও সময়", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                            Text(DateUtils.formatDateTime(timestamp, state.prefs.dateFormatStyle), style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
                        }
                    }
                }

                if (selectedType == TransactionType.LENT || selectedType == TransactionType.BORROWED) {
                    GlassCard(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(12.dp),
                        onClick = {
                            val cal = Calendar.getInstance().apply { timeInMillis = dueDate ?: (System.currentTimeMillis() + 7 * 86_400_000L) }
                            DatePickerDialog(context, { _, y, m, d ->
                                cal.set(y, m, d, 10, 0, 0)
                                dueDate = cal.timeInMillis
                            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
                        }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Alarm, contentDescription = null, tint = colors.warning, modifier = Modifier.size(18.dp))
                            Column {
                                Text("ফেরতের তারিখ", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                                Text(
                                    if (dueDate != null) DateUtils.formatDate(dueDate!!, state.prefs.dateFormatStyle) else "ঐচ্ছিক",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textPrimary
                                )
                            }
                        }
                    }
                }
            }

            // Note & Attachment
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("নোট / কারণ (ঐচ্ছিক)") },
                maxLines = 2,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tx_note_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.glassSurface)
                        .border(1.dp, colors.glassBorderSubtle, RoundedCornerShape(14.dp))
                        .clickable {
                            imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        if (attachmentUri.isNotBlank()) Icons.Rounded.Check else Icons.Rounded.AttachFile,
                        contentDescription = null,
                        tint = if (attachmentUri.isNotBlank()) LimeGreen else colors.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        if (attachmentUri.isNotBlank()) "রসিদ যুক্ত হয়েছে" else "রসিদ ছবি যোগ করুন",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textPrimary
                    )
                }

                if (dueDate != null) {
                    TextButton(onClick = { dueDate = null }) {
                        Text("তারিখ মুছুন", color = CoralPayable)
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            // Primary Save Button (prevents duplicate rapid taps)
            CrystalButton(
                onClick = {
                    if (isSubmitting) return@CrystalButton
                    val pid = selectedPersonId
                    if (pid == null) {
                        validationMsg = "একজন ব্যক্তি নির্বাচন করুন!"
                        return@CrystalButton
                    }
                    if (liveValidation is CalculationEngine.ValidationResult.Invalid) {
                        validationMsg = liveValidation.messageBn
                        return@CrystalButton
                    }
                    isSubmitting = true
                    if (editingTx == null) {
                        onSaveNew(pid, selectedType, amountText, timestamp, dueDate, note, attachmentUri)
                    } else {
                        onSaveEdit(editingTx, selectedType, amountText, timestamp, dueDate, note, attachmentUri)
                    }
                    onDismiss()
                },
                enabled = !isSubmitting && (editingTx == null || !editingTx.isReversed),
                modifier = Modifier.fillMaxWidth(),
                testTag = "save_tx_btn"
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(
                    if (editingTx == null) "লেনদেন সংরক্ষণ করুন" else "পরিবর্তন সেভ করুন",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
            }

            // Reversal / Restore controls when editing existing transaction
            if (editingTx != null) {
                if (editingTx.isReversed) {
                    CrystalButton(
                        onClick = {
                            onRestore(editingTx)
                            onDismiss()
                        },
                        gradientColors = listOf(LimeGreen, CrystalAqua),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Restore, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("লেনদেনটি পুনরুদ্ধার করুন")
                    }
                } else {
                    TextButton(
                        onClick = { showReverseConfirm = true },
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .testTag("reverse_tx_btn")
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = CoralPayable)
                        Spacer(Modifier.width(6.dp))
                        Text("লেনদেনটি বাতিল করুন (অডিট লগে থাকবে)", color = CoralPayable)
                    }
                }
            }
        }
    }

    if (showQuickAddPerson) {
        PersonEditorDialog(
            initial = null,
            onDismiss = { showQuickAddPerson = false },
            onSave = { name, phone, _, _ ->
                onAddQuickPerson(name, phone) { newId ->
                    selectedPersonId = newId
                }
                showQuickAddPerson = false
            }
        )
    }

    if (showReverseConfirm && editingTx != null) {
        AlertDialog(
            onDismissRequest = { showReverseConfirm = false },
            title = { Text("লেনদেন বাতিল নিশ্চিত করুন") },
            text = { Text("এই লেনদেনটি অডিট ইতিহাসে 'বাতিল' হিসেবে সংরক্ষিত থাকবে এবং সব ব্যালেন্স স্বয়ংক্রিয়ভাবে নতুন করে হিসাব হবে।") },
            confirmButton = {
                CrystalButton(
                    onClick = {
                        onReverse(editingTx)
                        showReverseConfirm = false
                        onDismiss()
                    },
                    gradientColors = listOf(CoralPayable, Color(0xFFFF7A59))
                ) {
                    Text("বাতিল করুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { showReverseConfirm = false }) { Text("না") }
            }
        )
    }
}
