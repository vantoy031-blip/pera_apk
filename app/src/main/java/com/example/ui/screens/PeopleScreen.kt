package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.PersonEntity
import com.example.domain.CalculationEngine
import com.example.ui.components.BuddyBannerCard
import com.example.ui.components.BuddyMood
import com.example.ui.components.CrystalButton
import com.example.ui.components.CrystalSecondaryChip
import com.example.ui.components.GlassBadge
import com.example.ui.components.GlassCard
import com.example.ui.theme.CrystalAqua
import com.example.ui.theme.CrystalCyan
import com.example.ui.theme.LimeGreen
import com.example.ui.theme.MoneyBody
import com.example.ui.theme.ParaTheme
import com.example.ui.theme.SoftPurple
import com.example.viewmodel.ParaUiState

private enum class PeopleFilter(val labelBn: String) {
    ALL("সবাই"),
    RECEIVABLE("পাওনা বাকি"),
    PAYABLE("দেনা বাকি"),
    SETTLED("সেটেল")
}

private enum class PeopleSort(val labelBn: String) {
    NAME("নাম"),
    AMOUNT("টাকার পরিমাণ")
}

@Composable
fun PeopleScreen(
    state: ParaUiState,
    onPersonClick: (Long) -> Unit,
    onAddPerson: (String, String, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ParaTheme.colors
    val sym = state.prefs.currencyStyle.symbol
    var search by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(PeopleFilter.ALL) }
    var sort by remember { mutableStateOf(PeopleSort.AMOUNT) }
    var showAddDialog by remember { mutableStateOf(false) }

    val filtered = remember(state.peopleSummaries, search, filter, sort) {
        val base = state.peopleSummaries.filter { s ->
            val matchesQuery = search.isBlank() ||
                s.person.fullName.contains(search, ignoreCase = true) ||
                s.person.phoneNumber.contains(search, ignoreCase = true) ||
                s.person.notes.contains(search, ignoreCase = true)
            val matchesFilter = when (filter) {
                PeopleFilter.ALL -> true
                PeopleFilter.RECEIVABLE -> s.receivableRemainingPoisha > 0L
                PeopleFilter.PAYABLE -> s.payableRemainingPoisha > 0L
                PeopleFilter.SETTLED -> s.isSettled || (s.receivableRemainingPoisha == 0L && s.payableRemainingPoisha == 0L && s.transactionCount == 0)
            }
            matchesQuery && matchesFilter
        }
        when (sort) {
            PeopleSort.NAME -> base.sortedBy { it.person.fullName.lowercase() }
            PeopleSort.AMOUNT -> base.sortedByDescending { maxOf(it.receivableRemainingPoisha, it.payableRemainingPoisha) }
        }
    }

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
                    Text("মানুষজন (People)", style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
                    Text(
                        "${state.people.size} জন সংরক্ষিত • আলাদা লেজার",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
                CrystalButton(
                    onClick = { showAddDialog = true },
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    testTag = "add_person_btn"
                ) {
                    Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("নতুন ব্যক্তি", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("people_search_input"),
                placeholder = { Text("নাম, ফোন বা নোট দিয়ে খুঁজুন...") },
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

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PeopleFilter.entries.forEach { f ->
                    CrystalSecondaryChip(
                        label = f.labelBn,
                        selected = filter == f,
                        onClick = { filter = f }
                    )
                }
                CrystalSecondaryChip(
                    label = "সর্ট: ${sort.labelBn}",
                    selected = false,
                    icon = Icons.Rounded.Sort,
                    onClick = {
                        sort = if (sort == PeopleSort.NAME) PeopleSort.AMOUNT else PeopleSort.NAME
                    }
                )
            }
        }

        if (filtered.isEmpty()) {
            item {
                BuddyBannerCard(
                    mood = if (state.people.isEmpty()) BuddyMood.CONFUSED else BuddyMood.COOL,
                    message = if (state.people.isEmpty()) {
                        "এখনো কোনো ব্যক্তি যোগ করা হয়নি!"
                    } else {
                        "এই ফিল্টারে কোনো ব্যক্তি পাওয়া যায়নি।"
                    },
                    subtitle = "বন্ধু, রুমমেট বা আত্মীয়দের নাম যোগ করে আলাদা হিসাব রাখো।",
                    animate = state.prefs.mascotAnimationEnabled,
                    action = {
                        CrystalButton(
                            onClick = { showAddDialog = true },
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("প্রথম ব্যক্তি যোগ করো", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                )
            }
        } else {
            items(filtered, key = { it.person.id }) { pSum ->
                GlassCard(
                    onClick = { onPersonClick(pSum.person.id) },
                    contentPadding = PaddingValues(14.dp),
                    modifier = Modifier.testTag("person_card_${pSum.person.id}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        PersonInitialAvatar(pSum.person.fullName, pSum.person.photoUri, size = 50.dp)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = pSum.person.fullName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (pSum.isSettled) {
                                    GlassBadge("সেটেল", LimeGreen, icon = Icons.Rounded.CheckCircle)
                                }
                            }
                            if (pSum.person.phoneNumber.isNotBlank()) {
                                Text(
                                    text = pSum.person.phoneNumber,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary
                                )
                            }
                            Text(
                                text = when {
                                    pSum.receivableRemainingPoisha > 0 && pSum.payableRemainingPoisha > 0 ->
                                        "পাবো ${CalculationEngine.formatPoisha(pSum.receivableRemainingPoisha, sym)} | দেবো ${CalculationEngine.formatPoisha(pSum.payableRemainingPoisha, sym)}"
                                    pSum.receivableRemainingPoisha > 0 -> "বাকি পাওনা: ${CalculationEngine.formatPoisha(pSum.receivableRemainingPoisha, sym)}"
                                    pSum.payableRemainingPoisha > 0 -> "বাকি দেনা: ${CalculationEngine.formatPoisha(pSum.payableRemainingPoisha, sym)}"
                                    pSum.transactionCount > 0 -> "সব হিসাব পরিশোধিত!"
                                    else -> "এখনো কোনো লেনদেন নেই"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            val netColor = when {
                                pSum.netBalancePoisha > 0 -> colors.receivable
                                pSum.netBalancePoisha < 0 -> colors.payable
                                else -> colors.textSecondary
                            }
                            Text(
                                text = CalculationEngine.formatPoisha(pSum.netBalancePoisha, sym, showSign = true),
                                style = MoneyBody,
                                color = netColor
                            )
                            Text(
                                text = "${pSum.transactionCount} লেনদেন",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                        }
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = colors.textSecondary)
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        PersonEditorDialog(
            initial = null,
            onDismiss = { showAddDialog = false },
            onSave = { name, phone, photoUri, notes ->
                onAddPerson(name, phone, photoUri, notes)
                showAddDialog = false
            }
        )
    }
}

@Composable
fun PersonInitialAvatar(
    fullName: String,
    photoUri: String = "",
    size: Dp = 44.dp
) {
    val initial = fullName.trim().take(1).uppercase().ifEmpty { "P" }
    val hash = fullName.hashCode()
    val palette = listOf(
        listOf(CrystalCyan, SoftPurple),
        listOf(LimeGreen, CrystalAqua),
        listOf(Color(0xFFFFB800), Color(0xFFFF6F61)),
        listOf(SoftPurple, Color(0xFFE11D48)),
        listOf(CrystalAqua, Color(0xFF0284C7))
    )
    val grad = palette[(hash and 0x7FFFFFFF) % palette.size]

    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.linearGradient(grad))
            .border(1.5.dp, Color.White.copy(alpha = 0.85f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (photoUri.isNotBlank()) {
            AsyncImage(
                model = Uri.parse(photoUri),
                contentDescription = fullName,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Text(
                text = initial,
                color = Color.White,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        }
    }
}

@Composable
fun PersonEditorDialog(
    initial: PersonEntity?,
    onDismiss: () -> Unit,
    onSave: (name: String, phone: String, photoUri: String, notes: String) -> Unit
) {
    var name by remember { mutableStateOf(initial?.fullName ?: "") }
    var phone by remember { mutableStateOf(initial?.phoneNumber ?: "") }
    var photoUri by remember { mutableStateOf(initial?.photoUri ?: "") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var nameError by remember { mutableStateOf(false) }

    // Zero-permission Android Photo Picker
    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            photoUri = uri.toString()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (initial == null) "নতুন ব্যক্তি যোগ করুন" else "প্রোফাইল সম্পাদনা",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PersonInitialAvatar(name.ifBlank { "P" }, photoUri, size = 56.dp)
                    CrystalButton(
                        onClick = {
                            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        gradientColors = listOf(CrystalAqua, SoftPurple),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("ছবি বেছে নিন", style = MaterialTheme.typography.labelMedium)
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        nameError = false
                    },
                    label = { Text("পুরো নাম *") },
                    isError = nameError,
                    supportingText = if (nameError) {{ Text("নাম লেখা আবশ্যক") }} else null,
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("person_name_input")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("ফোন নম্বর (ঐচ্ছিক)") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("ঠিকানা বা নোট (ঐচ্ছিক)") },
                    maxLines = 2,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            CrystalButton(
                onClick = {
                    if (name.trim().isEmpty()) {
                        nameError = true
                    } else {
                        onSave(name.trim(), phone.trim(), photoUri, notes.trim())
                    }
                },
                testTag = "save_person_btn"
            ) {
                Text(if (initial == null) "যোগ করুন" else "সংরক্ষণ করুন")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল") }
        }
    )
}
