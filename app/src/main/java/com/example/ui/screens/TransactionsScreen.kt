package com.example.ui.screens

import android.app.DatePickerDialog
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CallMade
import androidx.compose.material.icons.automirrored.rounded.CallReceived
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.data.prefs.DateFormatStyle
import com.example.domain.CalculationEngine
import com.example.ui.components.BuddyBannerCard
import com.example.ui.components.BuddyMood
import com.example.ui.components.CrystalButton
import com.example.ui.components.CrystalSecondaryChip
import com.example.ui.components.GlassBadge
import com.example.ui.components.GlassCard
import com.example.ui.theme.CoralPayable
import com.example.ui.theme.MoneyBody
import com.example.ui.theme.ParaTheme
import com.example.utils.DateUtils
import com.example.viewmodel.ParaUiState
import java.util.Calendar

private enum class DateFilter(val labelBn: String) {
    ALL("সব সময়"),
    TODAY("আজ"),
    YESTERDAY("গতকাল"),
    THIS_WEEK("এই সপ্তাহ"),
    THIS_MONTH("এই মাস"),
    LAST_MONTH("গত মাস"),
    CUSTOM("কাস্টম")
}

@Composable
fun TransactionsScreen(
    state: ParaUiState,
    onAddClick: () -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onRestoreTransaction: (TransactionEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ParaTheme.colors
    val context = LocalContext.current
    val sym = state.prefs.currencyStyle.symbol
    var search by remember { mutableStateOf("") }
    var dateFilter by remember { mutableStateOf(DateFilter.ALL) }
    var typeFilter by remember { mutableStateOf<TransactionType?>(null) }
    var showAuditLogs by remember { mutableStateOf(false) }
    var customStart by remember { mutableStateOf<Long?>(null) }
    var customEnd by remember { mutableStateOf<Long?>(null) }

    fun pickDateRange() {
        val cal = Calendar.getInstance()
        DatePickerDialog(context, { _, y1, m1, d1 ->
            val startCal = Calendar.getInstance().apply { set(y1, m1, d1, 0, 0, 0); set(Calendar.MILLISECOND, 0) }
            customStart = startCal.timeInMillis
            DatePickerDialog(context, { _, y2, m2, d2 ->
                val endCal = Calendar.getInstance().apply { set(y2, m2, d2, 23, 59, 59); set(Calendar.MILLISECOND, 999) }
                customEnd = endCal.timeInMillis
                dateFilter = DateFilter.CUSTOM
            }, y1, m1, d1).show()
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
    }

    val filtered = remember(state.transactions, state.peopleMap, search, dateFilter, typeFilter, customStart, customEnd) {
        val todayStart = DateUtils.startOfToday()
        val yesterdayStart = DateUtils.startOfYesterday()
        val weekStart = DateUtils.startOfWeek()
        val monthStart = DateUtils.startOfMonth()
        val lastMonthStart = DateUtils.startOfLastMonth()
        val lastMonthEnd = DateUtils.endOfLastMonth()
        val q = search.trim()

        state.transactions.filter { tx ->
            val matchesDate = when (dateFilter) {
                DateFilter.ALL -> true
                DateFilter.TODAY -> tx.timestamp >= todayStart
                DateFilter.YESTERDAY -> tx.timestamp in yesterdayStart until todayStart
                DateFilter.THIS_WEEK -> tx.timestamp >= weekStart
                DateFilter.THIS_MONTH -> tx.timestamp >= monthStart
                DateFilter.LAST_MONTH -> tx.timestamp in lastMonthStart..lastMonthEnd
                DateFilter.CUSTOM -> {
                    val s = customStart ?: 0L
                    val e = customEnd ?: Long.MAX_VALUE
                    tx.timestamp in s..e
                }
            }
            val matchesType = typeFilter == null || tx.txType == typeFilter
            val personName = state.peopleMap[tx.personId]?.fullName ?: ""
            val amountStr = CalculationEngine.formatPlainPoisha(tx.amountPoisha)
            val dateStr = DateUtils.formatDate(tx.timestamp, state.prefs.dateFormatStyle)
            val matchesSearch = q.isEmpty() ||
                personName.contains(q, ignoreCase = true) ||
                tx.note.contains(q, ignoreCase = true) ||
                amountStr.contains(q) ||
                dateStr.contains(q, ignoreCase = true) ||
                tx.txType.labelBn.contains(q, ignoreCase = true) ||
                tx.txType.labelEn.contains(q, ignoreCase = true)
            matchesDate && matchesType && matchesSearch
        }
    }

    val filteredSummary = remember(filtered) { CalculationEngine.calculateSummary(filtered) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        if (showAuditLogs) "অডিট লগ (Audit Trail)" else "লেনদেন ইতিহাস",
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.textPrimary
                    )
                    Text(
                        if (showAuditLogs) "সব পরিবর্তন ও বাতিলের রেকর্ড" else "${filtered.count { !it.isReversed }}টি সক্রিয় • ${filtered.count { it.isReversed }}টি বাতিল",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
                CrystalSecondaryChip(
                    label = if (showAuditLogs) "লেনদেন" else "অডিট লগ",
                    selected = showAuditLogs,
                    icon = Icons.Rounded.History,
                    onClick = { showAuditLogs = !showAuditLogs },
                    testTag = "toggle_audit_btn"
                )
            }
        }

        if (showAuditLogs) {
            if (state.auditLogs.isEmpty()) {
                item {
                    BuddyBannerCard(
                        mood = BuddyMood.SLEEPING,
                        message = "এখনো কোনো অডিট রেকর্ড তৈরি হয়নি!",
                        animate = state.prefs.mascotAnimationEnabled
                    )
                }
            } else {
                items(state.auditLogs, key = { "audit_${it.id}" }) { log ->
                    GlassCard(contentPadding = PaddingValues(14.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                GlassBadge(log.action, if (log.action == "REVERSED") CoralPayable else colors.received)
                                Text(
                                    DateUtils.formatDateTime(log.createdAt, state.prefs.dateFormatStyle),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary
                                )
                            }
                            Text(log.summary, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                        }
                    }
                }
            }
        } else {
            item {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tx_search_input"),
                    placeholder = { Text("ব্যক্তি, টাকা, তারিখ বা নোট দিয়ে খুঁজুন...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (search.isNotEmpty()) {
                            IconButton(onClick = { search = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "মুছুন")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(20.dp)
                )
            }

            // Date Filter Chips
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DateFilter.entries.forEach { df ->
                        CrystalSecondaryChip(
                            label = if (df == DateFilter.CUSTOM && customStart != null && customEnd != null) {
                                "${DateUtils.formatDate(customStart!!)}–${DateUtils.formatDate(customEnd!!)}"
                            } else df.labelBn,
                            selected = dateFilter == df,
                            icon = if (df == DateFilter.CUSTOM) Icons.Rounded.DateRange else null,
                            onClick = {
                                if (df == DateFilter.CUSTOM) pickDateRange() else dateFilter = df
                            }
                        )
                    }
                }
            }

            // Transaction Type Chips
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CrystalSecondaryChip(
                        label = "সব ধরন",
                        selected = typeFilter == null,
                        onClick = { typeFilter = null }
                    )
                    TransactionType.entries.forEach { t ->
                        CrystalSecondaryChip(
                            label = t.shortBn,
                            selected = typeFilter == t,
                            onClick = { typeFilter = if (typeFilter == t) null else t }
                        )
                    }
                }
            }

            // Live Filtered Summary Pill
            item {
                GlassCard(contentPadding = PaddingValues(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("ধার দিয়েছি", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                            Text(CalculationEngine.formatPoisha(filteredSummary.totalLentPoisha, sym), style = MoneyBody, color = colors.receivable)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("ধার নিয়েছি", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                            Text(CalculationEngine.formatPoisha(filteredSummary.totalBorrowedPoisha, sym), style = MoneyBody, color = colors.payable)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("নিট", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                            Text(
                                CalculationEngine.formatPoisha(filteredSummary.netBalancePoisha, sym, showSign = true),
                                style = MoneyBody,
                                color = if (filteredSummary.netBalancePoisha >= 0) colors.receivable else colors.payable
                            )
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    BuddyBannerCard(
                        mood = BuddyMood.CONFUSED,
                        message = if (state.transactions.isEmpty()) "এখনো কোনো প্যারা তৈরি হয়নি!" else "এই ফিল্টারে কোনো লেনদেন পাওয়া যায়নি।",
                        animate = state.prefs.mascotAnimationEnabled,
                        action = {
                            CrystalButton(
                                onClick = onAddClick,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("প্রথম হিসাব যোগ করো", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    )
                }
            } else {
                items(filtered, key = { "tx_${it.id}" }) { tx ->
                    TransactionRowCard(
                        tx = tx,
                        personName = state.peopleMap[tx.personId]?.fullName ?: "অজানা ব্যক্তি",
                        currencySymbol = sym,
                        dateFormat = state.prefs.dateFormatStyle,
                        onClick = { onEditTransaction(tx) },
                        onRestore = if (tx.isReversed) ({ onRestoreTransaction(tx) }) else null
                    )
                }
            }
        }
    }
}

@Composable
fun TransactionRowCard(
    tx: TransactionEntity,
    personName: String,
    currencySymbol: String,
    dateFormat: DateFormatStyle,
    onClick: () -> Unit,
    onRestore: (() -> Unit)? = null
) {
    val colors = ParaTheme.colors
    val (accent, icon) = when (tx.txType) {
        TransactionType.LENT -> colors.receivable to Icons.AutoMirrored.Rounded.CallMade
        TransactionType.BORROWED -> colors.payable to Icons.AutoMirrored.Rounded.CallReceived
        TransactionType.RECEIVED -> colors.received to Icons.Rounded.TrendingUp
        TransactionType.REPAID -> colors.repaid to Icons.Rounded.CheckCircle
    }

    GlassCard(
        modifier = Modifier.alpha(if (tx.isReversed) 0.65f else 1f),
        borderColor = accent.copy(alpha = if (tx.isReversed) 0.25f else 0.42f),
        onClick = onClick,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent.copy(alpha = 0.16f))
                    .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = personName,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            textDecoration = if (tx.isReversed) TextDecoration.LineThrough else TextDecoration.None
                        ),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (tx.isReversed) {
                        GlassBadge("বাতিল", CoralPayable)
                    } else if (tx.isDemo) {
                        GlassBadge("Demo", colors.warning)
                    }
                }
                Text(
                    text = "${tx.txType.shortBn} • ${DateUtils.formatDateTime(tx.timestamp, dateFormat)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (tx.note.isNotBlank()) {
                    Text(
                        text = tx.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                val amountPrefix = when (tx.txType) {
                    TransactionType.RECEIVED -> "+"
                    TransactionType.REPAID -> "-"
                    TransactionType.LENT, TransactionType.BORROWED -> ""
                }
                Text(
                    text = "$amountPrefix${CalculationEngine.formatPoisha(tx.amountPoisha, currencySymbol)}",
                    style = MoneyBody.copy(
                        textDecoration = if (tx.isReversed) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    color = if (tx.isReversed) colors.textSecondary else accent
                )
                if (onRestore != null) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onRestore)
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Restore, contentDescription = "পুনরুদ্ধার", tint = colors.receivable, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(2.dp))
                        Text("ফেরত আনুন", style = MaterialTheme.typography.labelSmall, color = colors.receivable)
                    }
                }
            }
        }
    }
}
