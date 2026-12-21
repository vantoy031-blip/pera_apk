package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.CalculatorState
import com.example.ui.components.BuddyMood
import com.example.ui.components.CrystalButton
import com.example.ui.components.GlassCard
import com.example.ui.components.ParaBuddyMascot
import com.example.ui.theme.CoralPayable
import com.example.ui.theme.CrystalAqua
import com.example.ui.theme.CrystalCyan
import com.example.ui.theme.LimeGreen
import com.example.ui.theme.MoneyDisplayLarge
import com.example.ui.theme.ParaTheme
import com.example.ui.theme.SoftPurple
import com.example.ui.theme.SunshineYellow

@Composable
fun CalculatorScreen(
    calcState: CalculatorState,
    animateMascot: Boolean,
    onBack: () -> Unit,
    onDigit: (String) -> Unit,
    onOp: (String) -> Unit,
    onPercent: () -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onUndo: () -> Unit,
    onEquals: () -> Unit,
    onUseInTransaction: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val colors = ParaTheme.colors

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 560.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("calc_back_btn")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "পিছনে", tint = colors.textPrimary)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("ক্রিস্টাল ক্যালকুলেটর", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                Text("সঠিক দশমিক ও পয়সা হিসাব • স্বাধীন মোড", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
            }
            ParaBuddyMascot(mood = BuddyMood.THINKING, size = 48.dp, animate = animateMascot, showMoodBadge = false)
        }

        // Display Card
        GlassCard(
            strong = true,
            shape = RoundedCornerShape(28.dp),
            borderColor = CrystalCyan.copy(alpha = 0.6f),
            contentPadding = PaddingValues(20.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = calcState.expressionPreview.ifEmpty { " " },
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textSecondary,
                    maxLines = 1
                )
                Text(
                    text = calcState.display,
                    style = MoneyDisplayLarge.copy(
                        fontSize = if (calcState.error != null) 20.sp else 36.sp
                    ),
                    color = if (calcState.error != null) CoralPayable else colors.textPrimary,
                    textAlign = TextAlign.End,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("calc_display")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onUndo, modifier = Modifier.testTag("calc_undo_btn")) {
                        Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "আনডু", tint = colors.textSecondary)
                    }
                    CrystalButton(
                        onClick = onUseInTransaction,
                        gradientColors = listOf(LimeGreen, CrystalAqua),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        testTag = "calc_use_in_tx_btn"
                    ) {
                        Icon(Icons.Rounded.AddCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("লেনদেনে ব্যবহার করুন", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // Floating Crystal Keypad
        val rows = listOf(
            listOf("AC", "⌫", "%", "÷"),
            listOf("7", "8", "9", "×"),
            listOf("4", "5", "6", "-"),
            listOf("1", "2", "3", "+"),
            listOf("00", "0", ".", "=")
        )

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            rows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    row.forEach { key ->
                        val isOperator = key in listOf("÷", "×", "-", "+", "%")
                        val isEquals = key == "="
                        val isClear = key == "AC" || key == "⌫"
                        val grad = when {
                            isEquals -> listOf(LimeGreen, CrystalCyan)
                            isClear -> listOf(CoralPayable, Color(0xFFFF7A59))
                            isOperator -> listOf(SoftPurple, CrystalAqua)
                            else -> if (colors.isDark) {
                                listOf(Color(0xFF173B63), Color(0xFF0E2948))
                            } else {
                                listOf(Color(0xF5FFFFFF), Color(0xFFDFF4FF))
                            }
                        }
                        val fg = if (isEquals || isClear || isOperator) Color.White else colors.textPrimary

                        CrystalButton(
                            onClick = {
                                when (key) {
                                    "AC" -> onClear()
                                    "⌫" -> onBackspace()
                                    "%" -> onPercent()
                                    "÷", "×", "-", "+" -> onOp(key)
                                    "=" -> onEquals()
                                    "00" -> { onDigit("0"); onDigit("0") }
                                    else -> onDigit(key)
                                }
                            },
                            gradientColors = grad,
                            contentColor = fg,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(62.dp),
                            testTag = "calc_key_$key"
                        ) {
                            if (key == "⌫") {
                                Icon(Icons.AutoMirrored.Rounded.Backspace, contentDescription = "মুছুন", modifier = Modifier.size(22.dp))
                            } else {
                                Text(
                                    text = key,
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Recent Calculator History Strip (independent from ledger)
        if (calcState.history.isNotEmpty()) {
            GlassCard(contentPadding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "হিসাবের ইতিহাস (অস্থায়ী)",
                        style = MaterialTheme.typography.labelLarge,
                        color = SunshineYellow
                    )
                    calcState.history.take(5).forEach { line ->
                        Text(line, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))
    }
}
