package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.CallMade
import androidx.compose.material.icons.automirrored.rounded.CallReceived
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.PersonEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.domain.CalculationEngine
import com.example.ui.components.BuddyBannerCard
import com.example.ui.components.BuddyMood
import com.example.ui.components.CrystalButton
import com.example.ui.components.CrystalProgressBar
import com.example.ui.components.GlassBadge
import com.example.ui.components.GlassCard
import com.example.ui.theme.CoralPayable
import com.example.ui.theme.CrystalAqua
import com.example.ui.theme.CrystalCyan
import com.example.ui.theme.LimeGreen
import com.example.ui.theme.MoneyDisplayMedium
import com.example.ui.theme.ParaTheme
import com.example.ui.theme.SoftPurple
import com.example.ui.theme.SunshineYellow
import com.example.viewmodel.ParaUiState

@Composable
fun PersonDetailsScreen(
    personId: Long,
    state: ParaUiState,
    onBack: () -> Unit,
    onUpdatePerson: (PersonEntity) -> Unit,
    onAddTransactionForPerson: (Long, TransactionType) -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onOpenIndividualReport: (Long) -> Unit = {},
    onOpenCardGenerator: (Long) -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val colors = ParaTheme.colors
    val sym = state.prefs.currencyStyle.symbol
    val person = state.peopleMap[personId]
    var showEditDialog by remember { mutableStateOf(false) }

    if (person == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("ব্যক্তি পাওয়া যায়নি!", color = colors.textPrimary)
        }
        return
    }

    val summary = CalculationEngine.calculatePersonSummary(person, state.transactions)
    val txs = state.transactions.filter { it.personId == personId }.sortedByDescending { it.timestamp }
    val recRepaidPct = CalculationEngine.safePercentage(summary.totalReceivedPoisha, summary.totalLentPoisha)
    val payRepaidPct = CalculationEngine.safePercentage(summary.totalRepaidPoisha, summary.totalBorrowedPoisha)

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
                IconButton(onClick = onBack, modifier = Modifier.testTag("person_back_btn")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "পিছনে", tint = colors.textPrimary)
                }
                Text(
                    "ব্যক্তির হিসাব খাতা",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { showEditDialog = true }, modifier = Modifier.testTag("edit_person_btn")) {
                    Icon(Icons.Rounded.Edit, contentDescription = "সম্পাদনা", tint = colors.textPrimary)
                }
            }
        }

        // Profile Hero Card
        item {
            GlassCard(strong = true, shape = RoundedCornerShape(26.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        PersonInitialAvatar(person.fullName, person.photoUri, size = 62.dp)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(person.fullName, style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary)
                            if (person.phoneNumber.isNotBlank()) {
                                Text(person.phoneNumber, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            }
                            if (person.notes.isNotBlank()) {
                                Text(person.notes, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            }
                        }
                        if (summary.isSettled) {
                            GlassBadge("সেটেল", LimeGreen, icon = Icons.Rounded.CheckCircle)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("বর্তমান নিট ব্যালেন্স", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                            val netColor = when {
                                summary.netBalancePoisha > 0 -> colors.receivable
                                summary.netBalancePoisha < 0 -> colors.payable
                                else -> colors.textPrimary
                            }
                            Text(
                                CalculationEngine.formatPoisha(summary.netBalancePoisha, sym, showSign = true),
                                style = MoneyDisplayMedium,
                                color = netColor
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("মোট লেনদেন", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                            Text("${summary.transactionCount}টি", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                        }
                    }
                }
            }
        }

        // Breakdown Cards: Lent / Received / Remaining Receivable & Borrowed / Repaid / Remaining Payable
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlassCard(
                    modifier = Modifier.weight(1f),
                    borderColor = colors.receivable.copy(alpha = 0.4f),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("পাওনার হিসাব", style = MaterialTheme.typography.titleSmall, color = colors.receivable)
                        MiniRow("মোট ধার দিয়েছি", CalculationEngine.formatPoisha(summary.totalLentPoisha, sym))
                        MiniRow("ফেরত পেয়েছি", CalculationEngine.formatPoisha(summary.totalReceivedPoisha, sym))
                        MiniRow("বাকি পাবো", CalculationEngine.formatPoisha(summary.receivableRemainingPoisha, sym), boldColor = colors.receivable)
                        if (summary.totalLentPoisha > 0) {
                            CrystalProgressBar(
                                progress = (recRepaidPct / 100.0).toFloat(),
                                modifier = Modifier.fillMaxWidth().height(7.dp),
                                gradient = listOf(LimeGreen, CrystalCyan)
                            )
                            Text(
                                "আদায় ${CalculationEngine.formatPercent(recRepaidPct)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                        }
                    }
                }
                GlassCard(
                    modifier = Modifier.weight(1f),
                    borderColor = colors.payable.copy(alpha = 0.4f),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("দেনার হিসাব", style = MaterialTheme.typography.titleSmall, color = colors.payable)
                        MiniRow("মোট ধার নিয়েছি", CalculationEngine.formatPoisha(summary.totalBorrowedPoisha, sym))
                        MiniRow("পরিশোধ করেছি", CalculationEngine.formatPoisha(summary.totalRepaidPoisha, sym))
                        MiniRow("বাকি দেবো", CalculationEngine.formatPoisha(summary.payableRemainingPoisha, sym), boldColor = colors.payable)
                        if (summary.totalBorrowedPoisha > 0) {
                            CrystalProgressBar(
                                progress = (payRepaidPct / 100.0).toFloat(),
                                modifier = Modifier.fillMaxWidth().height(7.dp),
                                gradient = listOf(SoftPurple, CoralPayable)
                            )
                            Text(
                                "শোধ ${CalculationEngine.formatPercent(payRepaidPct)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                        }
                    }
                }
            }
        }

        // Quick Actions for this specific person
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CrystalButton(
                        onClick = { onAddTransactionForPerson(personId, TransactionType.LENT) },
                        gradientColors = listOf(CrystalAqua, LimeGreen),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 10.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.CallMade, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("ধার দিলাম", style = MaterialTheme.typography.labelLarge)
                    }
                    CrystalButton(
                        onClick = { onAddTransactionForPerson(personId, TransactionType.BORROWED) },
                        gradientColors = listOf(CoralPayable, Color(0xFFFF7A59)),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 10.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.CallReceived, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("ধার নিলাম", style = MaterialTheme.typography.labelLarge)
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CrystalButton(
                        onClick = { onAddTransactionForPerson(personId, TransactionType.RECEIVED) },
                        enabled = summary.receivableRemainingPoisha > 0L,
                        gradientColors = listOf(Color(0xFF0EA5E9), CrystalCyan),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 10.dp)
                    ) {
                        Icon(Icons.Rounded.TrendingUp, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("ফেরত পেলাম", style = MaterialTheme.typography.labelLarge)
                    }
                    CrystalButton(
                        onClick = { onAddTransactionForPerson(personId, TransactionType.REPAID) },
                        enabled = summary.payableRemainingPoisha > 0L,
                        gradientColors = listOf(SoftPurple, CrystalAqua),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 10.dp)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("ফেরত দিলাম", style = MaterialTheme.typography.labelLarge)
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CrystalButton(
                        onClick = { onOpenIndividualReport(personId) },
                        gradientColors = listOf(Color(0xFF0284C7), CrystalAqua),
                        modifier = Modifier.weight(1.25f),
                        contentPadding = PaddingValues(vertical = 11.dp, horizontal = 8.dp),
                        testTag = "open_individual_report_btn"
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("ব্যক্তিগত রিপোর্ট ডাউনলোড", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }
                    CrystalButton(
                        onClick = { onOpenCardGenerator(personId) },
                        gradientColors = listOf(SunshineYellow, Color(0xFFFF8A00)),
                        contentColor = Color(0xFF1F1600),
                        modifier = Modifier.weight(0.9f),
                        contentPadding = PaddingValues(vertical = 11.dp, horizontal = 8.dp),
                        testTag = "open_person_card_gen_btn"
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("কার্ড বানান 🎨", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }
                }
            }
        }

        // Complete Transaction History for this Person
        item {
            Text(
                "সম্পূর্ণ লেনদেন ইতিহাস (${txs.size})",
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary
            )
        }
        if (txs.isEmpty()) {
            item {
                BuddyBannerCard(
                    mood = BuddyMood.SLEEPING,
                    message = "${person.fullName}-এর সাথে এখনো কোনো লেনদেন নেই!",
                    animate = state.prefs.mascotAnimationEnabled
                )
            }
        } else {
            items(txs, key = { "ptx_${it.id}" }) { tx ->
                TransactionRowCard(
                    tx = tx,
                    personName = person.fullName,
                    currencySymbol = sym,
                    dateFormat = state.prefs.dateFormatStyle,
                    onClick = { onEditTransaction(tx) }
                )
            }
        }
    }

    if (showEditDialog) {
        PersonEditorDialog(
            initial = person,
            onDismiss = { showEditDialog = false },
            onSave = { name, phone, photoUri, notes ->
                onUpdatePerson(person.copy(fullName = name, phoneNumber = phone, photoUri = photoUri, notes = notes))
                showEditDialog = false
            }
        )
    }
}

@Composable
private fun MiniRow(label: String, value: String, boldColor: Color? = null) {
    val colors = ParaTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        Text(
            value,
            style = MaterialTheme.typography.labelMedium,
            color = boldColor ?: colors.textPrimary
        )
    }
}
