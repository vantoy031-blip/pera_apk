package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.CallMade
import androidx.compose.material.icons.automirrored.rounded.CallReceived
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.domain.CalculationEngine
import com.example.ui.components.BuddyBannerCard
import com.example.ui.components.BuddyMood
import com.example.ui.components.CrystalButton
import com.example.ui.components.CrystalProgressBar
import com.example.ui.components.GlassBadge
import com.example.ui.components.GlassCard
import com.example.ui.components.OriginalParaLogo
import com.example.ui.theme.CoralPayable
import com.example.ui.theme.CrystalAqua
import com.example.ui.theme.CrystalAquaDark
import com.example.ui.theme.CrystalCyan
import com.example.ui.theme.LimeGreen
import com.example.ui.theme.MoneyBody
import com.example.ui.theme.MoneyDisplayLarge
import com.example.ui.theme.MoneyDisplayMedium
import com.example.ui.theme.ParaTheme
import com.example.ui.theme.SoftPurple
import com.example.ui.theme.SunshineYellow
import com.example.utils.DateUtils

@Composable
fun DashboardScreen(
    state: com.example.viewmodel.ParaUiState,
    onQuickAction: (TransactionType) -> Unit,
    onOpenCalculator: () -> Unit,
    onOpenCardGenerator: () -> Unit = {},
    onOpenReminders: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPerson: (Long) -> Unit,
    onOpenTransactions: () -> Unit,
    onOpenTransactionEdit: (TransactionEntity) -> Unit,
    onLoadDemo: () -> Unit,
    onClearDemo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ParaTheme.colors
    val sym = state.prefs.currencyStyle.symbol
    val summary = state.summary
    val animateMascot = state.prefs.mascotAnimationEnabled
    val recentTxs = state.transactions.take(6)
    val outstandingPeople = state.peopleSummaries
        .filter { it.receivableRemainingPoisha > 0L || it.payableRemainingPoisha > 0L }
        .sortedByDescending { maxOf(it.receivableRemainingPoisha, it.payableRemainingPoisha) }
        .take(5)

    val calStart = DateUtils.startOfMonth()
    val monthTxs = state.transactions.filter { !it.isReversed && it.timestamp >= calStart }
    val monthSummary = CalculationEngine.calculateSummary(monthTxs)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header with Original PARA Logo
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OriginalParaLogo(size = 54.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "স্বাগতম! আজকে কত প্যারা সামলাবে?",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = DateUtils.formatTodayHeader(),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary
                    )
                }
                Box {
                    IconButton(
                        onClick = onOpenReminders,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(colors.glassSurface)
                            .border(1.dp, colors.glassBorder, CircleShape)
                            .testTag("dashboard_reminders_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Notifications,
                            contentDescription = "রিমাইন্ডার",
                            tint = colors.textPrimary
                        )
                    }
                    val alertCount = state.overdueReminders.size + state.upcomingReminders.size
                    if (alertCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(CoralPayable)
                                .border(1.5.dp, Color.White, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = alertCount.coerceAtMost(9).toString(),
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.glassSurface)
                        .border(1.dp, colors.glassBorder, CircleShape)
                        .testTag("dashboard_settings_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "সেটিংস",
                        tint = colors.textPrimary
                    )
                }
            }
        }

        // Demo Data Warning Banner (only shown if user explicitly enabled Demo Mode)
        if (state.hasDemoData) {
            item {
                GlassCard(
                    tintColor = SunshineYellow.copy(alpha = 0.20f),
                    borderColor = SunshineYellow.copy(alpha = 0.65f),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.Science, contentDescription = null, tint = colors.warning)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "ডেমো মোড চালু আছে",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.textPrimary
                            )
                            Text(
                                text = "নমুনা হিসাব দেখানো হচ্ছে — বাস্তব ডাটা থেকে আলাদা।",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                        CrystalButton(
                            onClick = onClearDemo,
                            gradientColors = listOf(CoralPayable, Color(0xFFFF7A59)),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            testTag = "clear_demo_btn"
                        ) {
                            Text("মুছুন", style = MaterialTheme.typography.labelMedium, color = Color.White)
                        }
                    }
                }
            }
        }

        // PARA BUDDY Mood Banner
        item {
            BuddyBannerCard(
                mood = state.dashboardMood(),
                message = state.dashboardFunnyMessage(),
                subtitle = if (summary.activeTransactionCount == 0) {
                    "প্রথম হিসাব যোগ করে প্যারা কমানো শুরু করো!"
                } else {
                    "সক্রিয় লেনদেন: ${summary.activeTransactionCount}টি • ব্যক্তি: ${state.people.size}জন"
                },
                animate = animateMascot,
                action = if (summary.activeTransactionCount == 0) {
                    {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CrystalButton(
                                onClick = { onQuickAction(TransactionType.LENT) },
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                testTag = "empty_add_first_btn"
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("প্রথম হিসাব যোগ করো", style = MaterialTheme.typography.labelMedium)
                            }
                            CrystalButton(
                                onClick = onLoadDemo,
                                gradientColors = listOf(SoftPurple, CrystalAqua),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                testTag = "load_demo_btn"
                            ) {
                                Text("ডেমো", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                } else null
            )
        }

        // CARD 05: NET BALANCE (Hero Crystal Card)
        item {
            val netColor = when {
                summary.netBalancePoisha > 0L -> colors.receivable
                summary.netBalancePoisha < 0L -> colors.payable
                else -> colors.textPrimary
            }
            val netLabel = when {
                summary.netBalancePoisha > 0L -> "পজিটিভ ব্যালেন্স — তুমি এগিয়ে!"
                summary.netBalancePoisha < 0L -> "নেগেটিভ ব্যালেন্স — দেনা বেশি!"
                else -> "ব্যালেন্স শূন্য — কোনো চাপ নেই!"
            }
            GlassCard(
                strong = true,
                shape = RoundedCornerShape(28.dp),
                borderColor = netColor.copy(alpha = 0.55f),
                elevation = 12.dp,
                contentPadding = PaddingValues(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        Brush.linearGradient(listOf(CrystalCyan, SoftPurple))
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.AccountBalanceWallet,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "নিট ব্যালেন্স (Net Balance)",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.textSecondary
                                )
                                Text(
                                    text = "মোট পাবো − মোট দিতে হবে",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary.copy(alpha = 0.8f)
                                )
                            }
                        }
                        GlassBadge(
                            text = when {
                                summary.netBalancePoisha > 0L -> "ভালো"
                                summary.netBalancePoisha < 0L -> "চাপ"
                                else -> "শূন্য"
                            },
                            color = netColor,
                            icon = when {
                                summary.netBalancePoisha > 0L -> Icons.Rounded.TrendingUp
                                summary.netBalancePoisha < 0L -> Icons.Rounded.TrendingDown
                                else -> Icons.Rounded.CheckCircle
                            }
                        )
                    }

                    Text(
                        text = CalculationEngine.formatPoisha(summary.netBalancePoisha, sym, showSign = true),
                        style = MoneyDisplayLarge,
                        color = netColor,
                        modifier = Modifier.testTag("dashboard_net_balance")
                    )

                    Text(
                        text = netLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary
                    )
                }
            }
        }

        // 2x2 Summary Cards: 01 Receivable, 02 Payable, 03 Received, 04 Paid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SummaryMetricCard(
                        title = "আমি মোট পাবো",
                        subtitle = "Total Receivable",
                        amount = CalculationEngine.formatPoisha(summary.totalReceivablePoisha, sym),
                        accent = colors.receivable,
                        icon = Icons.AutoMirrored.Rounded.CallMade,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("card_total_receivable"),
                        onClick = { onQuickAction(TransactionType.RECEIVED) }
                    )
                    SummaryMetricCard(
                        title = "আমাকে মোট দিতে হবে",
                        subtitle = "Total Payable",
                        amount = CalculationEngine.formatPoisha(summary.totalPayablePoisha, sym),
                        accent = colors.payable,
                        icon = Icons.AutoMirrored.Rounded.CallReceived,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("card_total_payable"),
                        onClick = { onQuickAction(TransactionType.REPAID) }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SummaryMetricCard(
                        title = "মোট ফেরত পেয়েছি",
                        subtitle = "Total Received",
                        amount = CalculationEngine.formatPoisha(summary.totalReceivedPoisha, sym),
                        accent = colors.received,
                        icon = Icons.Rounded.TrendingUp,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("card_total_received")
                    )
                    SummaryMetricCard(
                        title = "মোট ফেরত দিয়েছি",
                        subtitle = "Total Paid",
                        amount = CalculationEngine.formatPoisha(summary.totalRepaidPoisha, sym),
                        accent = colors.repaid,
                        icon = Icons.Rounded.CheckCircle,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("card_total_paid")
                    )
                }
            }
        }

        // 5 Quick Action Buttons
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "দ্রুত কাজ (Quick Actions)",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionPill("টাকা ধার দিলাম", Icons.AutoMirrored.Rounded.CallMade, listOf(CrystalAqua, LimeGreen), "qa_lent") {
                        onQuickAction(TransactionType.LENT)
                    }
                    QuickActionPill("টাকা ধার নিলাম", Icons.AutoMirrored.Rounded.CallReceived, listOf(CoralPayable, Color(0xFFFF7A59)), "qa_borrowed") {
                        onQuickAction(TransactionType.BORROWED)
                    }
                    QuickActionPill("টাকা ফেরত পেলাম", Icons.Rounded.TrendingUp, listOf(Color(0xFF0EA5E9), CrystalCyan), "qa_received") {
                        onQuickAction(TransactionType.RECEIVED)
                    }
                    QuickActionPill("টাকা ফেরত দিলাম", Icons.Rounded.CheckCircle, listOf(SoftPurple, CrystalAqua), "qa_repaid") {
                        onQuickAction(TransactionType.REPAID)
                    }
                    QuickActionPill("ক্যালকুলেটর", Icons.Rounded.Calculate, listOf(SunshineYellow, Color(0xFFFF8A00)), "qa_calc") {
                        onOpenCalculator()
                    }
                    QuickActionPill("কার্ড বানান 🎨", Icons.Rounded.AutoAwesome, listOf(Color(0xFFFFB703), CoralPayable), "qa_card_gen") {
                        onOpenCardGenerator()
                    }
                }
            }
        }

        // Lent vs Borrowed Visual Chart + Repayment Progress
        item {
            GlassCard(strong = true) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ধার দেওয়া বনাম ধার নেওয়া",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        GlassBadge(
                            text = "চলতি মাস: ${monthTxs.size}",
                            color = CrystalAquaDark
                        )
                    }

                    LentVsBorrowedBarChart(
                        lentPoisha = summary.totalLentPoisha,
                        borrowedPoisha = summary.totalBorrowedPoisha,
                        receivedPoisha = summary.totalReceivedPoisha,
                        repaidPoisha = summary.totalRepaidPoisha
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "পাওনা আদায় হয়েছে: ${CalculationEngine.formatPercent(summary.receivableRepaidPercent)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.receivable
                        )
                        Text(
                            text = "দেনা শোধ হয়েছে: ${CalculationEngine.formatPercent(summary.payableRepaidPercent)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.repaid
                        )
                    }
                    CrystalProgressBar(
                        progress = (summary.receivableRepaidPercent / 100.0).toFloat(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp),
                        gradient = listOf(LimeGreen, CrystalCyan)
                    )
                    CrystalProgressBar(
                        progress = (summary.payableRepaidPercent / 100.0).toFloat(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp),
                        gradient = listOf(SoftPurple, CoralPayable)
                    )
                    Text(
                        text = "এই মাসে দিয়েছেন ${CalculationEngine.formatPoisha(monthSummary.totalLentPoisha, sym)} • নিয়েছেন ${CalculationEngine.formatPoisha(monthSummary.totalBorrowedPoisha, sym)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }
        }

        // Upcoming / Overdue Reminders
        val activeReminders = (state.overdueReminders + state.upcomingReminders).take(3)
        if (activeReminders.isNotEmpty()) {
            item {
                SectionHeader("আসন্ন রিমাইন্ডার", "সব দেখুন", onOpenReminders)
            }
            items(activeReminders, key = { "rem_${it.id}" }) { rem ->
                val isOverdue = rem.dueDate < DateUtils.startOfToday()
                GlassCard(
                    borderColor = (if (isOverdue) CoralPayable else SunshineYellow).copy(alpha = 0.5f),
                    contentPadding = PaddingValues(14.dp),
                    onClick = onOpenReminders
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background((if (isOverdue) CoralPayable else SunshineYellow).copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Alarm,
                                contentDescription = null,
                                tint = if (isOverdue) CoralPayable else colors.warning
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rem.title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                            Text(rem.message, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                CalculationEngine.formatPoisha(rem.amountPoisha, sym),
                                style = MoneyBody,
                                color = if (isOverdue) CoralPayable else colors.textPrimary
                            )
                            Text(
                                if (isOverdue) "মেয়াদোত্তীর্ণ" else DateUtils.formatDate(rem.dueDate, state.prefs.dateFormatStyle),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isOverdue) CoralPayable else colors.textSecondary
                            )
                        }
                    }
                }
            }
        }

        // People with Outstanding Balances
        if (outstandingPeople.isNotEmpty()) {
            item {
                Text(
                    text = "বাকি থাকা মানুষজন",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
            }
            items(outstandingPeople, key = { "out_${it.person.id}" }) { pSum ->
                GlassCard(
                    onClick = { onOpenPerson(pSum.person.id) },
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        PersonInitialAvatar(pSum.person.fullName, pSum.person.photoUri, size = 44.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(pSum.person.fullName, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                            val subText = when {
                                pSum.receivableRemainingPoisha > 0 && pSum.payableRemainingPoisha > 0 ->
                                    "পাবো ${CalculationEngine.formatPoisha(pSum.receivableRemainingPoisha, sym)} • দেবো ${CalculationEngine.formatPoisha(pSum.payableRemainingPoisha, sym)}"
                                pSum.receivableRemainingPoisha > 0 -> "তোমার পাওনা বাকি"
                                else -> "তোমার দেনা বাকি"
                            }
                            Text(subText, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        }
                        val netColor = if (pSum.netBalancePoisha >= 0) colors.receivable else colors.payable
                        Text(
                            text = CalculationEngine.formatPoisha(pSum.netBalancePoisha, sym, showSign = true),
                            style = MoneyBody,
                            color = netColor
                        )
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = colors.textSecondary)
                    }
                }
            }
        }

        // Recent Transactions
        item {
            SectionHeader("সাম্প্রতিক লেনদেন", "সব দেখুন", onOpenTransactions)
        }
        if (recentTxs.isEmpty()) {
            item {
                GlassCard(contentPadding = PaddingValues(18.dp)) {
                    Text(
                        text = "বাহ! এখনো কোনো লেনদেন নেই — নতুন লেনদেন যোগ করতে নিচের '+' বাটনে চাপ দিন।",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                }
            }
        } else {
            items(recentTxs, key = { "rec_${it.id}" }) { tx ->
                TransactionRowCard(
                    tx = tx,
                    personName = state.peopleMap[tx.personId]?.fullName ?: "অজানা ব্যক্তি",
                    currencySymbol = sym,
                    dateFormat = state.prefs.dateFormatStyle,
                    onClick = { onOpenTransactionEdit(tx) }
                )
            }
        }
    }
}

@Composable
private fun SummaryMetricCard(
    title: String,
    subtitle: String,
    amount: String,
    accent: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val colors = ParaTheme.colors
    GlassCard(
        modifier = modifier,
        borderColor = accent.copy(alpha = 0.42f),
        onClick = onClick,
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                }
                if (onClick != null) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = accent.copy(alpha = 0.7f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Text(
                text = amount,
                style = MoneyDisplayMedium,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun QuickActionPill(
    label: String,
    icon: ImageVector,
    gradient: List<Color>,
    testTag: String,
    onClick: () -> Unit
) {
    CrystalButton(
        onClick = onClick,
        gradientColors = gradient,
        shape = RoundedCornerShape(20.dp),
        testTag = testTag,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
            maxLines = 1
        )
    }
}

@Composable
fun SectionHeader(title: String, actionLabel: String, onAction: () -> Unit) {
    val colors = ParaTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onAction)
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge,
                color = if (colors.isDark) CrystalCyan else CrystalAquaDark
            )
        }
    }
}

@Composable
fun LentVsBorrowedBarChart(
    lentPoisha: Long,
    borrowedPoisha: Long,
    receivedPoisha: Long,
    repaidPoisha: Long,
    modifier: Modifier = Modifier
) {
    val colors = ParaTheme.colors
    val maxVal = maxOf(lentPoisha, borrowedPoisha, receivedPoisha, repaidPoisha, 1L).toFloat()
    val lentF by animateFloatAsState(lentPoisha / maxVal, tween(450), label = "lent")
    val borF by animateFloatAsState(borrowedPoisha / maxVal, tween(450), label = "bor")
    val recF by animateFloatAsState(receivedPoisha / maxVal, tween(450), label = "rec")
    val repF by animateFloatAsState(repaidPoisha / maxVal, tween(450), label = "rep")

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp)
        ) {
            val barWidth = (size.width - 72.dp.toPx()) / 4f
            val gap = 18.dp.toPx()
            val values = listOf(
                lentF to colors.receivable,
                recF to colors.received,
                borF to colors.payable,
                repF to colors.repaid
            )
            // baseline
            drawLine(
                color = colors.glassBorderSubtle,
                start = Offset(0f, size.height - 4f),
                end = Offset(size.width, size.height - 4f),
                strokeWidth = 2f
            )
            values.forEachIndexed { i, (ratio, col) ->
                val x = i * (barWidth + gap) + 6.dp.toPx()
                val h = (ratio * (size.height - 16.dp.toPx())).coerceAtLeast(if (ratio > 0f) 10f else 4f)
                drawRoundRect(
                    color = col.copy(alpha = 0.14f),
                    topLeft = Offset(x, 6f),
                    size = Size(barWidth, size.height - 12f),
                    cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
                )
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(col.copy(alpha = 0.95f), col.copy(alpha = 0.65f))),
                    topLeft = Offset(x, size.height - 6f - h),
                    size = Size(barWidth, h),
                    cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            Text("ধার দিয়েছি", style = MaterialTheme.typography.labelSmall, color = colors.receivable)
            Text("ফেরত পেয়েছি", style = MaterialTheme.typography.labelSmall, color = colors.received)
            Text("ধার নিয়েছি", style = MaterialTheme.typography.labelSmall, color = colors.payable)
            Text("ফেরত দিয়েছি", style = MaterialTheme.typography.labelSmall, color = colors.repaid)
        }
    }
}
