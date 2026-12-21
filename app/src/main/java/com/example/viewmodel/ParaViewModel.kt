package com.example.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.export.BackupPayload
import com.example.data.export.ExportBackupService
import com.example.data.local.AuditLogEntity
import com.example.data.local.DebtCardHistoryEntity
import com.example.data.local.ParaDatabase
import com.example.data.local.PersonEntity
import com.example.data.local.ReminderEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.data.prefs.CurrencyStyle
import com.example.data.prefs.DateFormatStyle
import com.example.data.prefs.PreferencesRepository
import com.example.data.prefs.ThemeMode
import com.example.data.prefs.UserPreferences
import com.example.data.repository.ParaRepository
import com.example.data.repository.RepoResult
import com.example.domain.CalculationEngine
import com.example.domain.CalculatorEngine
import com.example.domain.CalculatorState
import com.example.ui.components.BuddyMood
import com.example.utils.DateUtils
import com.example.utils.NotificationHelper
import com.example.utils.SoundFeedback
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ToastFeedback(
    val id: Long = System.currentTimeMillis(),
    val mood: BuddyMood,
    val message: String,
    val isError: Boolean = false
)

data class ParaUiState(
    val people: List<PersonEntity> = emptyList(),
    val transactions: List<TransactionEntity> = emptyList(),
    val auditLogs: List<AuditLogEntity> = emptyList(),
    val reminders: List<ReminderEntity> = emptyList(),
    val cardHistory: List<DebtCardHistoryEntity> = emptyList(),
    val prefs: UserPreferences = UserPreferences(),
    val summary: CalculationEngine.FinancialSummary = CalculationEngine.FinancialSummary(),
    val peopleSummaries: List<CalculationEngine.PersonBalanceSummary> = emptyList(),
    val overdueReminders: List<ReminderEntity> = emptyList(),
    val upcomingReminders: List<ReminderEntity> = emptyList(),
    val hasDemoData: Boolean = false,
    val isLoaded: Boolean = false
) {
    val peopleMap: Map<Long, PersonEntity> by lazy { people.associateBy { it.id } }

    fun dashboardMood(): BuddyMood = when {
        transactions.none { !it.isReversed } -> BuddyMood.CONFUSED
        summary.totalReceivablePoisha == 0L && summary.totalPayablePoisha == 0L -> BuddyMood.CELEBRATING
        overdueReminders.isNotEmpty() || summary.totalPayablePoisha > summary.totalReceivablePoisha -> BuddyMood.WORRIED
        summary.netBalancePoisha > 0L && summary.receivableRepaidPercent >= 50.0 -> BuddyMood.COOL
        summary.netBalancePoisha > 0L -> BuddyMood.HAPPY
        else -> BuddyMood.THINKING
    }

    fun dashboardFunnyMessage(): String = when {
        transactions.none { !it.isReversed } -> "এখনো কোনো প্যারা তৈরি হয়নি!"
        summary.totalReceivablePoisha == 0L && summary.totalPayablePoisha == 0L -> "অভিনন্দন! সব প্যারা শেষ!"
        overdueReminders.isNotEmpty() -> "ভাই, ${overdueReminders.size}টা পাওনা/দেনার তারিখ পেরিয়ে গেছে!"
        summary.totalPayablePoisha > summary.totalReceivablePoisha -> "সাবধান! দেনার চাপ একটু বেশি লাগছে!"
        summary.netBalancePoisha > 0L -> "টাকা আসছে, প্যারা কমছে! হিসাব একদম ঝকঝকে!"
        else -> "ভাই, হিসাবটা একটু দেখে নাও!"
    }
}

class ParaViewModel(application: Application) : AndroidViewModel(application) {
    private val db = ParaDatabase.getInstance(application)
    private val repository = ParaRepository(db)
    private val prefsRepo = PreferencesRepository(application)
    val sound = SoundFeedback(application)

    private val calculatorEngine = CalculatorEngine()
    private val _calcState = MutableStateFlow(calculatorEngine.state())
    val calcState: StateFlow<CalculatorState> = _calcState.asStateFlow()

    private val _toast = MutableStateFlow<ToastFeedback?>(null)
    val toast: StateFlow<ToastFeedback?> = _toast.asStateFlow()

    private val _pendingCalcAmount = MutableStateFlow<String?>(null)
    val pendingCalcAmount: StateFlow<String?> = _pendingCalcAmount.asStateFlow()

    private val _pendingRestorePayload = MutableStateFlow<BackupPayload?>(null)
    val pendingRestorePayload: StateFlow<BackupPayload?> = _pendingRestorePayload.asStateFlow()

    val uiState: StateFlow<ParaUiState> = combine(
        repository.people,
        repository.transactions,
        repository.auditLogs,
        repository.reminders,
        combine(prefsRepo.preferences, repository.cardHistory) { prefs, cards -> prefs to cards }
    ) { people, txs, logs, rems, prefsAndCards ->
        val (prefs, cards) = prefsAndCards
        sound.soundEnabled = prefs.soundEnabled
        val summary = CalculationEngine.calculateSummary(txs)
        val peopleSummaries = CalculationEngine.calculateAllPeopleSummaries(people, txs)
        val now = DateUtils.startOfToday()
        val activeReminders = rems.filter { !it.isCompleted }
        val overdue = activeReminders.filter { it.dueDate < now }.sortedBy { it.dueDate }
        val upcoming = activeReminders.filter { it.dueDate >= now }.sortedBy { it.dueDate }
        val hasDemo = people.any { it.isDemo } || txs.any { it.isDemo }

        ParaUiState(
            people = people,
            transactions = txs,
            auditLogs = logs,
            reminders = rems,
            cardHistory = cards,
            prefs = prefs,
            summary = summary,
            peopleSummaries = peopleSummaries,
            overdueReminders = overdue,
            upcomingReminders = upcoming,
            hasDemoData = hasDemo,
            isLoaded = true
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ParaUiState()
    )

    fun showToast(mood: BuddyMood, message: String, isError: Boolean = false) {
        if (isError) sound.playError() else sound.playSuccess()
        _toast.value = ToastFeedback(mood = mood, message = message, isError = isError)
    }

    fun clearToast() {
        _toast.value = null
    }

    // --- People ---
    fun addPerson(fullName: String, phone: String, photoUri: String, notes: String, onSuccess: (Long) -> Unit = {}) {
        viewModelScope.launch {
            when (val res = repository.addPerson(fullName, phone, photoUri, notes)) {
                is RepoResult.Success -> {
                    sound.playCoin()
                    showToast(BuddyMood.HAPPY, "$fullName সফলভাবে তালিকায় যোগ হয়েছে!")
                    onSuccess(res.value)
                }
                is RepoResult.Error -> showToast(BuddyMood.WORRIED, res.messageBn, isError = true)
            }
        }
    }

    fun updatePerson(person: PersonEntity, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            when (val res = repository.updatePerson(person)) {
                is RepoResult.Success -> {
                    showToast(BuddyMood.COOL, "প্রোফাইল আপডেট হয়েছে!")
                    onSuccess()
                }
                is RepoResult.Error -> showToast(BuddyMood.WORRIED, res.messageBn, isError = true)
            }
        }
    }

    // --- Transactions ---
    fun addTransaction(
        personId: Long,
        type: TransactionType,
        amountRaw: String,
        timestamp: Long,
        dueDate: Long?,
        note: String,
        attachmentUri: String,
        onSuccess: () -> Unit = {}
    ) {
        val amountPoisha = CalculationEngine.parseTakaToPoisha(amountRaw)
        if (amountPoisha == null) {
            showToast(BuddyMood.CONFUSED, "সঠিক টাকার পরিমাণ লিখুন!", isError = true)
            return
        }
        viewModelScope.launch {
            when (val res = repository.addTransaction(personId, type, amountPoisha, timestamp, dueDate, note, attachmentUri)) {
                is RepoResult.Success -> {
                    sound.playCoin()
                    val (mood, msg) = when (type) {
                        TransactionType.LENT -> BuddyMood.THINKING to "ধারের হিসাব সেভ! এখন শান্তিতে মনে রাখবো।"
                        TransactionType.BORROWED -> BuddyMood.WORRIED to "ধার নেওয়ার হিসাব যোগ হয়েছে! সময়মতো শোধ করো।"
                        TransactionType.RECEIVED -> BuddyMood.EXCITED to "যাক! অবশেষে টাকা ফেরত এলো!"
                        TransactionType.REPAID -> BuddyMood.CELEBRATING to "দারুণ! একটা প্যারা কমলো!"
                    }
                    showToast(mood, msg)
                    _pendingCalcAmount.value = null
                    onSuccess()
                }
                is RepoResult.Error -> showToast(BuddyMood.WORRIED, res.messageBn, isError = true)
            }
        }
    }

    fun updateTransaction(
        existing: TransactionEntity,
        newType: TransactionType,
        newAmountRaw: String,
        newTimestamp: Long,
        newDueDate: Long?,
        newNote: String,
        newAttachmentUri: String,
        onSuccess: () -> Unit = {}
    ) {
        val amountPoisha = CalculationEngine.parseTakaToPoisha(newAmountRaw)
        if (amountPoisha == null) {
            showToast(BuddyMood.CONFUSED, "সঠিক টাকার পরিমাণ লিখুন!", isError = true)
            return
        }
        viewModelScope.launch {
            when (val res = repository.updateTransaction(existing, newType, amountPoisha, newTimestamp, newDueDate, newNote, newAttachmentUri)) {
                is RepoResult.Success -> {
                    showToast(BuddyMood.COOL, "লেনদেন ও সব হিসাব আপডেট হয়েছে!")
                    onSuccess()
                }
                is RepoResult.Error -> showToast(BuddyMood.WORRIED, res.messageBn, isError = true)
            }
        }
    }

    fun reverseTransaction(tx: TransactionEntity) {
        viewModelScope.launch {
            when (val res = repository.reverseTransaction(tx)) {
                is RepoResult.Success -> showToast(BuddyMood.THINKING, "লেনদেনটি বাতিল করে অডিট লগে রাখা হয়েছে।")
                is RepoResult.Error -> showToast(BuddyMood.WORRIED, res.messageBn, isError = true)
            }
        }
    }

    fun restoreTransaction(tx: TransactionEntity) {
        viewModelScope.launch {
            when (val res = repository.restoreTransaction(tx)) {
                is RepoResult.Success -> showToast(BuddyMood.HAPPY, "লেনদেনটি পুনরুদ্ধার করা হয়েছে!")
                is RepoResult.Error -> showToast(BuddyMood.WORRIED, res.messageBn, isError = true)
            }
        }
    }

    // --- Reminders ---
    fun addReminder(personId: Long, title: String, message: String, amountRaw: String, dueDate: Long, onSuccess: () -> Unit = {}) {
        val poisha = CalculationEngine.parseTakaToPoisha(amountRaw) ?: 0L
        viewModelScope.launch {
            repository.addReminder(personId, title, message, poisha, dueDate)
            showToast(BuddyMood.HAPPY, "রিমাইন্ডার সেট করা হয়েছে!")
            if (uiState.value.prefs.remindersEnabled) {
                NotificationHelper.showReminderNotification(
                    getApplication(),
                    (System.currentTimeMillis() and 0xFFFF).toInt(),
                    title.ifBlank { "PARA Reminder" },
                    message.ifBlank { "ভাই, টাকা ফেরতের দিন চলে এসেছে!" }
                )
            }
            onSuccess()
        }
    }

    fun toggleReminderComplete(reminder: ReminderEntity) {
        viewModelScope.launch {
            repository.toggleReminderComplete(reminder)
            if (!reminder.isCompleted) {
                showToast(BuddyMood.CELEBRATING, "রিমাইন্ডার সম্পন্ন! একটা প্যারা শেষ!")
            }
        }
    }

    fun deleteReminder(id: Long) {
        viewModelScope.launch {
            repository.deleteReminder(id)
            showToast(BuddyMood.THINKING, "রিমাইন্ডার মুছে ফেলা হয়েছে।")
        }
    }

    // --- Calculator ---
    fun calcDigit(d: String) {
        sound.playClick()
        _calcState.value = calculatorEngine.onDigit(d)
    }

    fun calcOp(op: String) {
        sound.playClick()
        _calcState.value = calculatorEngine.onOperator(op)
    }

    fun calcPercent() {
        sound.playClick()
        _calcState.value = calculatorEngine.onPercent()
    }

    fun calcBackspace() {
        sound.playClick()
        _calcState.value = calculatorEngine.onBackspace()
    }

    fun calcClear() {
        sound.playClick()
        _calcState.value = calculatorEngine.onClear()
    }

    fun calcUndo() {
        sound.playClick()
        _calcState.value = calculatorEngine.onUndo()
    }

    fun calcEquals() {
        sound.playCoin()
        _calcState.value = calculatorEngine.onEquals()
    }

    fun prepareCalculatorAmountForTransaction(): Boolean {
        val value = _calcState.value.lastNumericValue
        if (value == null || value.signum() <= 0) {
            showToast(BuddyMood.CONFUSED, "লেনদেনে ব্যবহার করতে ০ এর বড় ফলাফল লাগবে!", isError = true)
            return false
        }
        _pendingCalcAmount.value = value.stripTrailingZeros().toPlainString()
        return true
    }

    fun consumePendingCalcAmount(): String? {
        val v = _pendingCalcAmount.value
        _pendingCalcAmount.value = null
        return v
    }

    // --- Preferences ---
    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    fun setShowIntro(show: Boolean) = viewModelScope.launch { prefsRepo.setShowIntro(show) }
    fun setSoundEnabled(enabled: Boolean) = viewModelScope.launch { prefsRepo.setSoundEnabled(enabled) }
    fun setMascotAnimation(enabled: Boolean) = viewModelScope.launch { prefsRepo.setMascotAnimation(enabled) }
    fun setRemindersEnabled(enabled: Boolean) = viewModelScope.launch { prefsRepo.setRemindersEnabled(enabled) }
    fun setCurrencyStyle(style: CurrencyStyle) = viewModelScope.launch { prefsRepo.setCurrencyStyle(style) }
    fun setDateFormatStyle(style: DateFormatStyle) = viewModelScope.launch { prefsRepo.setDateFormatStyle(style) }

    // --- Demo Mode ---
    fun loadDemoData() {
        viewModelScope.launch {
            repository.loadDemoData()
            showToast(BuddyMood.EXCITED, "ডেমো ডাটা লোড হয়েছে! চাইলে যেকোনো সময় মুছে ফেলুন।")
        }
    }

    fun clearDemoData() {
        viewModelScope.launch {
            repository.clearDemoData()
            showToast(BuddyMood.COOL, "সব ডেমো ডাটা মুছে ফেলা হয়েছে!")
        }
    }

    fun clearAllLocalData() {
        viewModelScope.launch {
            repository.clearAllData()
            showToast(BuddyMood.CONFUSED, "সব লোকাল ডাটা পরিষ্কার করা হয়েছে!")
        }
    }

    // --- Export & Backup ---
    fun exportJsonBackup(uri: Uri) {
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                val json = ExportBackupService.buildBackupJson(
                    repository.getAllPeopleOnce(),
                    repository.getAllTransactionsOnce(),
                    repository.getAllRemindersOnce(),
                    repository.getAllAuditLogsOnce()
                )
                ExportBackupService.writeTextToUri(getApplication(), uri, json)
            }
            if (res.isSuccess) showToast(BuddyMood.CELEBRATING, "JSON ব্যাকআপ সফলভাবে সংরক্ষিত হয়েছে!")
            else showToast(BuddyMood.WORRIED, "ব্যাকআপ সেভ করা যায়নি: ${res.exceptionOrNull()?.message}", isError = true)
        }
    }

    fun inspectBackupFile(uri: Uri) {
        viewModelScope.launch {
            val parsed = withContext(Dispatchers.IO) {
                val text = ExportBackupService.readTextFromUri(getApplication(), uri).getOrThrow()
                ExportBackupService.parseAndValidateBackupJson(text)
            }
            parsed.onSuccess {
                _pendingRestorePayload.value = it
            }.onFailure { err ->
                showToast(BuddyMood.WORRIED, err.message ?: "ব্যাকআপ ফাইলটি বৈধ নয়!", isError = true)
            }
        }
    }

    fun cancelPendingRestore() {
        _pendingRestorePayload.value = null
    }

    fun confirmRestoreBackup() {
        val payload = _pendingRestorePayload.value ?: return
        _pendingRestorePayload.value = null
        viewModelScope.launch {
            runCatching {
                repository.replaceAllData(
                    payload.people,
                    payload.transactions,
                    payload.reminders,
                    payload.auditLogs
                )
            }.onSuccess {
                showToast(BuddyMood.CELEBRATING, "ব্যাকআপ সফলভাবে রিস্টোর হয়েছে! (${payload.transactions.size} লেনদেন)")
            }.onFailure {
                showToast(BuddyMood.WORRIED, "রিস্টোর করতে সমস্যা হয়েছে: ${it.message}", isError = true)
            }
        }
    }

    fun exportCsvReport(uri: Uri, title: String, filteredTxs: List<TransactionEntity>) {
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                val peopleMap = repository.getAllPeopleOnce().associateBy { it.id }
                val csv = ExportBackupService.buildCsv(peopleMap, filteredTxs, title)
                ExportBackupService.writeTextToUri(getApplication(), uri, csv)
            }
            if (res.isSuccess) showToast(BuddyMood.HAPPY, "CSV রিপোর্ট ডাউনলোড সম্পন্ন!")
            else showToast(BuddyMood.WORRIED, "CSV এক্সপোর্ট ব্যর্থ: ${res.exceptionOrNull()?.message}", isError = true)
        }
    }

    fun exportPdfReport(uri: Uri, title: String, dateRangeText: String, filteredTxs: List<TransactionEntity>) {
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    val context = getApplication<Application>()
                    val peopleMap = repository.getAllPeopleOnce().associateBy { it.id }
                    val symbol = uiState.value.prefs.currencyStyle.symbol
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        ExportBackupService.writePdfReport(
                            context = context,
                            outputStream = out,
                            reportTitle = title,
                            dateRangeText = dateRangeText,
                            peopleMap = peopleMap,
                            transactions = filteredTxs,
                            currencySymbol = symbol
                        )
                    } ?: error("PDF ফাইল খুলতে ব্যর্থ হয়েছে!")
                }
            }
            if (res.isSuccess) showToast(BuddyMood.CELEBRATING, "লোগোসহ PDF রিপোর্ট তৈরি সম্পন্ন!")
            else showToast(BuddyMood.WORRIED, "PDF এক্সপোর্ট ব্যর্থ: ${res.exceptionOrNull()?.message}", isError = true)
        }
    }

    // --- MODULE 01: Individual Member Report Exports & Share ---
    fun exportIndividualReportPdf(
        uri: Uri,
        person: PersonEntity,
        personTxs: List<TransactionEntity>,
        options: com.example.data.export.IndividualReportOptions
    ) {
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    val context = getApplication<Application>()
                    val symbol = uiState.value.prefs.currencyStyle.symbol
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        com.example.data.export.CardAndReportRenderer.writeIndividualReportPdf(
                            context, out, person, personTxs, options, symbol
                        )
                    } ?: error("PDF ফাইল খুলতে ব্যর্থ!")
                }
            }
            if (res.isSuccess) showToast(BuddyMood.CELEBRATING, "${person.fullName}-এর PDF রিপোর্ট সেভ হয়েছে!")
            else showToast(BuddyMood.WORRIED, "PDF ব্যর্থ: ${res.exceptionOrNull()?.message}", isError = true)
        }
    }

    fun exportIndividualReportPng(
        uri: Uri,
        person: PersonEntity,
        personTxs: List<TransactionEntity>,
        options: com.example.data.export.IndividualReportOptions
    ) {
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    val context = getApplication<Application>()
                    val symbol = uiState.value.prefs.currencyStyle.symbol
                    val bmp = com.example.data.export.CardAndReportRenderer.renderIndividualReportBitmap(
                        context, person, personTxs, options, symbol
                    )
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        com.example.data.export.CardAndReportRenderer.writeBitmapAsPng(bmp, out)
                    } ?: error("PNG ফাইল খুলতে ব্যর্থ!")
                    bmp.recycle()
                }
            }
            if (res.isSuccess) showToast(BuddyMood.CELEBRATING, "${person.fullName}-এর রিপোর্ট ইমেজ (1080×1350) সেভ হয়েছে!")
            else showToast(BuddyMood.WORRIED, "PNG ব্যর্থ: ${res.exceptionOrNull()?.message}", isError = true)
        }
    }

    fun shareIndividualReportPng(
        person: PersonEntity,
        personTxs: List<TransactionEntity>,
        options: com.example.data.export.IndividualReportOptions
    ) {
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                val context = getApplication<Application>()
                val symbol = uiState.value.prefs.currencyStyle.symbol
                val safe = com.example.data.export.CardAndReportRenderer.sanitizeFileName(person.fullName)
                val bmp = com.example.data.export.CardAndReportRenderer.renderIndividualReportBitmap(
                    context, person, personTxs, options, symbol
                )
                val out = com.example.data.export.CardAndReportRenderer.saveTempAndShare(
                    context, "PARA_${safe}_Debt_Report.png", "image/png"
                ) { stream ->
                    com.example.data.export.CardAndReportRenderer.writeBitmapAsPng(bmp, stream)
                }
                bmp.recycle()
                out
            }
            if (res.isFailure) showToast(BuddyMood.WORRIED, "শেয়ার করতে ব্যর্থ: ${res.exceptionOrNull()?.message}", isError = true)
        }
    }

    // --- MODULE 02: PARA Funny Debt Card Exports, Share & History ---
    fun exportFunnyCardPng(
        uri: Uri,
        person: PersonEntity,
        config: com.example.data.export.DebtCardConfig
    ) {
        viewModelScope.launch {
            val allTxs = uiState.value.transactions
            val pSum = CalculationEngine.calculatePersonSummary(person, allTxs)
            val dueDate = uiState.value.reminders.firstOrNull { it.personId == person.id && !it.isCompleted }?.dueDate
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    val context = getApplication<Application>()
                    val symbol = uiState.value.prefs.currencyStyle.symbol
                    val bmp = com.example.data.export.CardAndReportRenderer.renderFunnyDebtCardBitmap(
                        context, person, pSum, dueDate, config, symbol
                    )
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        com.example.data.export.CardAndReportRenderer.writeBitmapAsPng(bmp, out)
                    } ?: error("PNG ফাইল খুলতে ব্যর্থ!")
                    bmp.recycle()
                }
            }
            if (res.isSuccess) {
                recordCardHistory(person, pSum, config, "PNG")
                showToast(BuddyMood.CELEBRATING, "মজার কার্ড (PNG) সেভ হয়েছে! হিস্টোরিতে রাখা হলো।")
            } else {
                showToast(BuddyMood.WORRIED, "কার্ড সেভ ব্যর্থ: ${res.exceptionOrNull()?.message}", isError = true)
            }
        }
    }

    fun exportFunnyCardPdf(
        uri: Uri,
        person: PersonEntity,
        config: com.example.data.export.DebtCardConfig
    ) {
        viewModelScope.launch {
            val allTxs = uiState.value.transactions
            val pSum = CalculationEngine.calculatePersonSummary(person, allTxs)
            val dueDate = uiState.value.reminders.firstOrNull { it.personId == person.id && !it.isCompleted }?.dueDate
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    val context = getApplication<Application>()
                    val symbol = uiState.value.prefs.currencyStyle.symbol
                    val bmp = com.example.data.export.CardAndReportRenderer.renderFunnyDebtCardBitmap(
                        context, person, pSum, dueDate, config, symbol
                    )
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        com.example.data.export.CardAndReportRenderer.writeBitmapAsPdf(bmp, out)
                    } ?: error("PDF ফাইল খুলতে ব্যর্থ!")
                    bmp.recycle()
                }
            }
            if (res.isSuccess) {
                recordCardHistory(person, pSum, config, "PDF")
                showToast(BuddyMood.CELEBRATING, "মজার কার্ড (PDF) সেভ হয়েছে!")
            } else {
                showToast(BuddyMood.WORRIED, "PDF কার্ড ব্যর্থ: ${res.exceptionOrNull()?.message}", isError = true)
            }
        }
    }

    fun shareFunnyCardPng(
        person: PersonEntity,
        config: com.example.data.export.DebtCardConfig
    ) {
        viewModelScope.launch {
            val allTxs = uiState.value.transactions
            val pSum = CalculationEngine.calculatePersonSummary(person, allTxs)
            val dueDate = uiState.value.reminders.firstOrNull { it.personId == person.id && !it.isCompleted }?.dueDate
            val res = withContext(Dispatchers.IO) {
                val context = getApplication<Application>()
                val symbol = uiState.value.prefs.currencyStyle.symbol
                val safe = com.example.data.export.CardAndReportRenderer.sanitizeFileName(person.fullName)
                val bmp = com.example.data.export.CardAndReportRenderer.renderFunnyDebtCardBitmap(
                    context, person, pSum, dueDate, config, symbol
                )
                val shared = com.example.data.export.CardAndReportRenderer.saveTempAndShare(
                    context, "PARA_${safe}_Funny_Card.png", "image/png"
                ) { stream ->
                    com.example.data.export.CardAndReportRenderer.writeBitmapAsPng(bmp, stream)
                }
                bmp.recycle()
                shared
            }
            if (res.isSuccess) {
                recordCardHistory(person, pSum, config, "SHARE_PNG")
            } else {
                showToast(BuddyMood.WORRIED, "শেয়ার করতে ব্যর্থ: ${res.exceptionOrNull()?.message}", isError = true)
            }
        }
    }

    fun saveCardOnlyToHistory(person: PersonEntity, config: com.example.data.export.DebtCardConfig) {
        viewModelScope.launch {
            val pSum = CalculationEngine.calculatePersonSummary(person, uiState.value.transactions)
            recordCardHistory(person, pSum, config, "SAVED")
            showToast(BuddyMood.HAPPY, "কার্ডটি লোকাল হিস্টোরিতে সংরক্ষিত হয়েছে!")
        }
    }

    fun deleteCardHistory(id: Long) {
        viewModelScope.launch {
            repository.deleteCardHistory(id)
            showToast(BuddyMood.THINKING, "কার্ড হিস্টোরি মুছে ফেলা হয়েছে।")
        }
    }

    private suspend fun recordCardHistory(
        person: PersonEntity,
        pSum: CalculationEngine.PersonBalanceSummary,
        config: com.example.data.export.DebtCardConfig,
        format: String
    ) {
        val rem = if (pSum.totalLentPoisha > 0L) pSum.receivableRemainingPoisha else pSum.payableRemainingPoisha
        repository.saveCardHistory(
            com.example.data.local.DebtCardHistoryEntity(
                personId = person.id,
                personName = person.fullName,
                templateId = config.template.id,
                templateLabelBn = config.template.labelBn,
                headline = config.headline,
                customMessage = config.message,
                mascotMood = config.mood.name,
                bgThemeId = config.bgTheme.id,
                glassStyleId = config.glassStyle.id,
                aspectMode = config.aspectMode.id,
                exportFormat = format,
                showPhone = config.showPhone,
                showNotes = config.showNotes,
                showDueDate = config.showDueDate,
                snapshotRemainingPoisha = rem
            )
        )
    }
}
