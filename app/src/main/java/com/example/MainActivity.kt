package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.data.prefs.ThemeMode
import com.example.ui.components.CrystalBackground
import com.example.ui.components.FloatingGlassBottomNav
import com.example.ui.components.GlassCard
import com.example.ui.components.IntroSplashScreen
import com.example.ui.components.MainTab
import com.example.ui.components.ParaBuddyMascot
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.CalculatorScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FunnyCardGeneratorScreen
import com.example.ui.screens.IndividualReportScreen
import com.example.ui.screens.PeopleScreen
import com.example.ui.screens.PersonDetailsScreen
import com.example.ui.screens.RemindersScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TransactionFormSheet
import com.example.ui.screens.TransactionsScreen
import com.example.ui.theme.CoralPayable
import com.example.ui.theme.PARATheme
import com.example.ui.theme.ParaTheme
import com.example.viewmodel.ParaViewModel
import com.example.viewmodel.ToastFeedback
import kotlinx.coroutines.delay

private sealed interface ParaOverlay {
    data object None : ParaOverlay
    data class PersonDetails(val personId: Long) : ParaOverlay
    data class IndividualReport(val personId: Long) : ParaOverlay
    data class FunnyCardGenerator(val initialPersonId: Long? = null) : ParaOverlay
    data object Calculator : ParaOverlay
    data object Reminders : ParaOverlay
    data object Settings : ParaOverlay
    data object About : ParaOverlay
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ParaAppRoot()
        }
    }
}

@Composable
private fun ParaAppRoot(vm: ParaViewModel = viewModel()) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val calcState by vm.calcState.collectAsStateWithLifecycle()
    val toast by vm.toast.collectAsStateWithLifecycle()
    val pendingRestore by vm.pendingRestorePayload.collectAsStateWithLifecycle()

    val isDark = when (state.prefs.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    var showIntro by remember { mutableStateOf<Boolean?>(null) }
    var selectedTab by remember { mutableStateOf(MainTab.HOME) }
    var overlay by remember { mutableStateOf<ParaOverlay>(ParaOverlay.None) }

    // Transaction Form Sheet state
    var showTxSheet by remember { mutableStateOf(false) }
    var sheetInitialType by remember { mutableStateOf(TransactionType.LENT) }
    var sheetInitialPersonId by remember { mutableStateOf<Long?>(null) }
    var sheetInitialAmount by remember { mutableStateOf("") }
    var sheetEditingTx by remember { mutableStateOf<TransactionEntity?>(null) }

    // Initialize intro visibility once preferences load
    LaunchedEffect(state.isLoaded) {
        if (state.isLoaded && showIntro == null) {
            showIntro = state.prefs.showIntroAnimation
        }
    }

    // Auto-dismiss funny toast feedback
    LaunchedEffect(toast?.id) {
        if (toast != null) {
            delay(3200)
            vm.clearToast()
        }
    }

    fun openAddTxSheet(
        type: TransactionType = TransactionType.LENT,
        personId: Long? = null,
        amount: String = ""
    ) {
        sheetEditingTx = null
        sheetInitialType = type
        sheetInitialPersonId = personId
        sheetInitialAmount = amount
        showTxSheet = true
    }

    fun openEditTxSheet(tx: TransactionEntity) {
        sheetEditingTx = tx
        sheetInitialType = tx.txType
        sheetInitialPersonId = tx.personId
        sheetInitialAmount = ""
        showTxSheet = true
    }

    PARATheme(darkTheme = isDark) {
        if (showIntro == true) {
            IntroSplashScreen(
                onFinished = { showIntro = false },
                onRevealSound = { vm.sound.playReveal() }
            )
        } else {
            CrystalBackground {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.statusBars),
                    contentAlignment = Alignment.TopCenter
                ) {
                    // Main content switcher (Tabs & Overlays)
                    AnimatedContent(
                        targetState = Pair(overlay, selectedTab),
                        transitionSpec = {
                            fadeIn(tween(200)) togetherWith fadeOut(tween(150))
                        },
                        label = "para_nav_content",
                        modifier = Modifier.fillMaxSize()
                    ) { (activeOverlay, activeTab) ->
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                            when (activeOverlay) {
                                is ParaOverlay.PersonDetails -> PersonDetailsScreen(
                                    personId = activeOverlay.personId,
                                    state = state,
                                    onBack = { overlay = ParaOverlay.None },
                                    onUpdatePerson = { vm.updatePerson(it) },
                                    onAddTransactionForPerson = { pid, t -> openAddTxSheet(type = t, personId = pid) },
                                    onEditTransaction = { openEditTxSheet(it) },
                                    onOpenIndividualReport = { overlay = ParaOverlay.IndividualReport(it) },
                                    onOpenCardGenerator = { overlay = ParaOverlay.FunnyCardGenerator(it) }
                                )
                                is ParaOverlay.IndividualReport -> IndividualReportScreen(
                                    personId = activeOverlay.personId,
                                    state = state,
                                    onBack = { overlay = ParaOverlay.PersonDetails(activeOverlay.personId) },
                                    onExportPdf = vm::exportIndividualReportPdf,
                                    onExportPng = vm::exportIndividualReportPng,
                                    onExportCsv = vm::exportCsvReport,
                                    onSharePng = vm::shareIndividualReportPng
                                )
                                is ParaOverlay.FunnyCardGenerator -> FunnyCardGeneratorScreen(
                                    state = state,
                                    initialPersonId = activeOverlay.initialPersonId,
                                    onBack = {
                                        overlay = if (activeOverlay.initialPersonId != null) {
                                            ParaOverlay.PersonDetails(activeOverlay.initialPersonId)
                                        } else {
                                            ParaOverlay.None
                                        }
                                    },
                                    onExportPng = vm::exportFunnyCardPng,
                                    onExportPdf = vm::exportFunnyCardPdf,
                                    onSharePng = vm::shareFunnyCardPng,
                                    onSaveHistoryOnly = vm::saveCardOnlyToHistory,
                                    onDeleteHistory = vm::deleteCardHistory
                                )
                                ParaOverlay.Calculator -> CalculatorScreen(
                                    calcState = calcState,
                                    animateMascot = state.prefs.mascotAnimationEnabled,
                                    onBack = { overlay = ParaOverlay.None },
                                    onDigit = vm::calcDigit,
                                    onOp = vm::calcOp,
                                    onPercent = vm::calcPercent,
                                    onBackspace = vm::calcBackspace,
                                    onClear = vm::calcClear,
                                    onUndo = vm::calcUndo,
                                    onEquals = vm::calcEquals,
                                    onUseInTransaction = {
                                        if (vm.prepareCalculatorAmountForTransaction()) {
                                            val amt = vm.consumePendingCalcAmount().orEmpty()
                                            overlay = ParaOverlay.None
                                            openAddTxSheet(type = TransactionType.LENT, amount = amt)
                                        }
                                    }
                                )
                                ParaOverlay.Reminders -> RemindersScreen(
                                    state = state,
                                    onBack = { overlay = ParaOverlay.None },
                                    onAddReminder = { pid, title, msg, amt, due ->
                                        vm.addReminder(pid, title, msg, amt, due)
                                    },
                                    onToggleComplete = vm::toggleReminderComplete,
                                    onDeleteReminder = vm::deleteReminder
                                )
                                ParaOverlay.Settings -> SettingsScreen(
                                    state = state,
                                    pendingRestore = pendingRestore,
                                    onBack = { overlay = ParaOverlay.None },
                                    onOpenAbout = { overlay = ParaOverlay.About },
                                    onReplayIntro = { showIntro = true },
                                    onSetTheme = vm::setThemeMode,
                                    onSetIntro = vm::setShowIntro,
                                    onSetSound = vm::setSoundEnabled,
                                    onSetMascotAnim = vm::setMascotAnimation,
                                    onSetReminders = vm::setRemindersEnabled,
                                    onSetCurrency = vm::setCurrencyStyle,
                                    onSetDateFormat = vm::setDateFormatStyle,
                                    onExportJsonBackup = vm::exportJsonBackup,
                                    onInspectBackupFile = vm::inspectBackupFile,
                                    onConfirmRestore = vm::confirmRestoreBackup,
                                    onCancelRestore = vm::cancelPendingRestore,
                                    onExportAllCsv = { uri -> vm.exportCsvReport(uri, "All Transactions", state.transactions) },
                                    onLoadDemo = vm::loadDemoData,
                                    onClearDemo = vm::clearDemoData,
                                    onClearAllData = vm::clearAllLocalData
                                )
                                ParaOverlay.About -> AboutScreen(
                                    animateMascot = state.prefs.mascotAnimationEnabled,
                                    onBack = { overlay = ParaOverlay.Settings }
                                )
                                ParaOverlay.None -> {
                                    when (activeTab) {
                                        MainTab.HOME -> DashboardScreen(
                                            state = state,
                                            onQuickAction = { openAddTxSheet(type = it) },
                                            onOpenCalculator = { overlay = ParaOverlay.Calculator },
                                            onOpenCardGenerator = { overlay = ParaOverlay.FunnyCardGenerator(null) },
                                            onOpenReminders = { overlay = ParaOverlay.Reminders },
                                            onOpenSettings = { overlay = ParaOverlay.Settings },
                                            onOpenPerson = { overlay = ParaOverlay.PersonDetails(it) },
                                            onOpenTransactions = { selectedTab = MainTab.TRANSACTIONS },
                                            onOpenTransactionEdit = { openEditTxSheet(it) },
                                            onLoadDemo = vm::loadDemoData,
                                            onClearDemo = vm::clearDemoData
                                        )
                                        MainTab.TRANSACTIONS -> TransactionsScreen(
                                            state = state,
                                            onAddClick = { openAddTxSheet() },
                                            onEditTransaction = { openEditTxSheet(it) },
                                            onRestoreTransaction = vm::restoreTransaction
                                        )
                                        MainTab.PEOPLE -> PeopleScreen(
                                            state = state,
                                            onPersonClick = { overlay = ParaOverlay.PersonDetails(it) },
                                            onAddPerson = { name, phone, photo, notes ->
                                                vm.addPerson(name, phone, photo, notes)
                                            }
                                        )
                                        MainTab.REPORTS -> ReportsScreen(
                                            state = state,
                                            onExportPdf = vm::exportPdfReport,
                                            onExportCsv = vm::exportCsvReport,
                                            onExportJsonBackup = vm::exportJsonBackup
                                        )
                                        MainTab.ADD -> Unit
                                    }
                                }
                            }
                        }
                    }

                    // Floating Bottom Navigation Bar (only shown on primary tabs)
                    if (overlay == ParaOverlay.None) {
                        FloatingGlassBottomNav(
                            selectedTab = selectedTab,
                            onSelectTab = {
                                vm.sound.playClick()
                                selectedTab = it
                            },
                            onAddClick = {
                                vm.sound.playClick()
                                openAddTxSheet()
                            },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .widthIn(max = 600.dp)
                        )
                    }

                    // Animated Mascot Feedback Toast Banner
                    AnimatedVisibility(
                        visible = toast != null,
                        enter = slideInVertically { -it } + fadeIn(),
                        exit = slideOutVertically { -it } + fadeOut(),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 12.dp, start = 16.dp, end = 16.dp)
                            .widthIn(max = 520.dp)
                    ) {
                        toast?.let { fb ->
                            MascotToastBanner(fb, animate = state.prefs.mascotAnimationEnabled)
                        }
                    }
                }
            }

            if (showTxSheet) {
                TransactionFormSheet(
                    state = state,
                    initialType = sheetInitialType,
                    initialPersonId = sheetInitialPersonId,
                    initialAmount = sheetInitialAmount,
                    editingTx = sheetEditingTx,
                    onDismiss = { showTxSheet = false },
                    onAddQuickPerson = { name, phone, onCreated ->
                        vm.addPerson(name, phone, "", "", onSuccess = onCreated)
                    },
                    onSaveNew = { pid, type, amount, ts, due, note, uri ->
                        vm.addTransaction(pid, type, amount, ts, due, note, uri)
                    },
                    onSaveEdit = { existing, type, amount, ts, due, note, uri ->
                        vm.updateTransaction(existing, type, amount, ts, due, note, uri)
                    },
                    onReverse = vm::reverseTransaction,
                    onRestore = vm::restoreTransaction
                )
            }
        }
    }
}

@Composable
private fun MascotToastBanner(feedback: ToastFeedback, animate: Boolean) {
    val colors = ParaTheme.colors
    val borderCol = if (feedback.isError) CoralPayable else feedback.mood.badgeColor
    GlassCard(
        strong = true,
        shape = RoundedCornerShape(24.dp),
        borderColor = borderCol.copy(alpha = 0.75f),
        elevation = 14.dp,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ParaBuddyMascot(
                mood = feedback.mood,
                size = 42.dp,
                animate = animate,
                showMoodBadge = true
            )
            Text(
                text = feedback.message,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (feedback.isError) CoralPayable else colors.textPrimary,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
