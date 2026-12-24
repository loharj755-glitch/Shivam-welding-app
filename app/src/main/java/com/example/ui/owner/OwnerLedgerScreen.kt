package com.example.ui.owner

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.LedgerEntry
import com.example.data.LedgerEntryType
import com.example.data.LedgerPartyType
import com.example.data.OrderStatus
import com.example.data.WeldingOrder
import com.example.data.dateIsoToday
import com.example.ui.AppStrings
import com.example.ui.ShopIntents
import com.example.ui.UiState
import com.example.ui.formatInr
import com.example.ui.theme.ForgeAmber
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StatusCancelledFg
import com.example.ui.theme.StatusDoneFg
import com.example.ui.theme.SteelSlate
import com.example.ui.theme.WhatsAppGreen

@Composable
fun OwnerLedgerScreen(
    ledgerState: UiState<List<LedgerEntry>>,
    ordersState: UiState<List<WeldingOrder>>,
    language: AppLanguage,
    isSubmitting: Boolean,
    onSaveEntry: (
        entryId: String?,
        partyName: String,
        partyPhone: String,
        partyType: LedgerPartyType,
        entryType: LedgerEntryType,
        amount: Long,
        note: String,
        linkedOrderId: String,
        dateIso: String,
        onDone: () -> Unit,
    ) -> Unit,
    onDeleteEntry: (String) -> Unit,
) {
    val context = LocalContext.current
    val strings = remember(language) { AppStrings(language) }
    var partyFilter by remember { mutableStateOf<LedgerPartyType?>(null) }
    var showSheet by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<LedgerEntry?>(null) }
    var deleting by remember { mutableStateOf<LedgerEntry?>(null) }

    val orderBalanceTotal = remember(ordersState) {
        when (ordersState) {
            is UiState.Success -> ordersState.data
                .filter { it.statusEnum != OrderStatus.CANCELLED }
                .sumOf { it.balanceDue }
            else -> 0L
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        when (ledgerState) {
            is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = ForgeAmber)
            }
            is UiState.Error -> Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(ledgerState.message, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
            }
            is UiState.Success -> {
                val entries = ledgerState.data
                val netReceivable = remember(entries) {
                    entries.sumOf {
                        when (it.entryTypeEnum) {
                            LedgerEntryType.RECEIVE_DUE -> it.amount
                            LedgerEntryType.RECEIVED -> -it.amount
                            else -> 0L
                        }
                    }.coerceAtLeast(0L)
                }
                val netPayable = remember(entries) {
                    entries.filter { it.partyTypeEnum == LedgerPartyType.SUPPLIER }.sumOf {
                        when (it.entryTypeEnum) {
                            LedgerEntryType.PAY_DUE -> it.amount
                            LedgerEntryType.PAID -> -it.amount
                            else -> 0L
                        }
                    }.coerceAtLeast(0L)
                }
                val totalExpenses = remember(entries) {
                    entries.filter { it.partyTypeEnum == LedgerPartyType.EXPENSE }.sumOf { it.amount }
                }

                val filtered = remember(entries, partyFilter) {
                    if (partyFilter == null) entries else entries.filter { it.partyTypeEnum == partyFilter }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item(key = "khata_kpi") {
                        Surface(color = SteelSlate, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(strings.khataTitle, style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    LedgerKpiBox(strings.totalReceivable, formatInr(netReceivable), Color(0xFF6EE7B7), Modifier.weight(1f))
                                    LedgerKpiBox(strings.totalPayable, formatInr(netPayable), Color(0xFFFCA5A5), Modifier.weight(1f))
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color(0x22FFFFFF), RoundedCornerShape(12.dp))
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "${strings.balanceToCollectLabel} (Orders)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color(0xFFD5E0EC),
                                    )
                                    Text(
                                        text = formatInr(orderBalanceTotal),
                                        fontFamily = JetBrainsMonoFontFamily,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFFBBF24),
                                    )
                                }
                                if (totalExpenses > 0L) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(strings.shopExpensesLabel, style = MaterialTheme.typography.bodySmall, color = Color(0xFFD5E0EC))
                                        Text(formatInr(totalExpenses), fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.bodySmall, color = Color(0xFFFFCBA3))
                                    }
                                }
                            }
                        }
                    }

                    item(key = "khata_filters") {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = partyFilter == null,
                                    onClick = { partyFilter = null },
                                    label = { Text(strings.allCategories) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ForgeAmber, selectedLabelColor = Color.White),
                                    modifier = Modifier.height(48.dp),
                                )
                            }
                            items(LedgerPartyType.entries) { p ->
                                FilterChip(
                                    selected = partyFilter == p,
                                    onClick = { partyFilter = p },
                                    label = { Text(p.label(language)) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ForgeAmber, selectedLabelColor = Color.White),
                                    modifier = Modifier.height(48.dp),
                                )
                            }
                        }
                    }

                    if (filtered.isEmpty()) {
                        item(key = "khata_empty") {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = ForgeAmber, modifier = Modifier.size(40.dp))
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(strings.khataEmpty, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
                                }
                            }
                        }
                    } else {
                        items(filtered, key = { it.id }) { entry ->
                            val isReceiveSide = entry.entryTypeEnum == LedgerEntryType.RECEIVE_DUE || entry.entryTypeEnum == LedgerEntryType.RECEIVED
                            val isPositive = entry.entryTypeEnum == LedgerEntryType.RECEIVED || entry.entryTypeEnum == LedgerEntryType.RECEIVE_DUE
                            val amountColor = when (entry.entryTypeEnum) {
                                LedgerEntryType.RECEIVED -> StatusDoneFg
                                LedgerEntryType.RECEIVE_DUE -> ForgeAmber
                                LedgerEntryType.PAY_DUE -> StatusCancelledFg
                                LedgerEntryType.PAID -> SteelSlate
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(entry.partyName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(
                                                text = "${entry.partyTypeEnum.label(language)} • ${entry.entryTypeEnum.label(language)} • ${entry.dateIso}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        Text(
                                            text = "${if (isPositive) "+" else "-"}${formatInr(entry.amount)}",
                                            fontFamily = JetBrainsMonoFontFamily,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = amountColor,
                                        )
                                    }
                                    if (entry.note.isNotBlank()) {
                                        Text(entry.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                                    }
                                    Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                                        if (entry.partyPhone.isNotBlank() && isReceiveSide) {
                                            IconButton(
                                                onClick = {
                                                    val msg = ShopIntents.buildLedgerReminderMessage(
                                                        partyName = entry.partyName,
                                                        balance = entry.amount,
                                                        isReceivable = entry.entryTypeEnum == LedgerEntryType.RECEIVE_DUE,
                                                        lang = language,
                                                    )
                                                    ShopIntents.openWhatsApp(context, entry.partyPhone, msg)
                                                }
                                            ) {
                                                Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = "WhatsApp reminder", tint = WhatsAppGreen, modifier = Modifier.size(20.dp))
                                            }
                                        }
                                        IconButton(onClick = { editing = entry }) {
                                            Icon(Icons.Default.Edit, contentDescription = "Edit entry", tint = SteelSlate, modifier = Modifier.size(20.dp))
                                        }
                                        IconButton(onClick = { deleting = entry }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete entry", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showSheet = true },
            containerColor = ForgeAmber,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_ledger_fab"),
        ) {
            Icon(Icons.Default.Add, contentDescription = strings.addKhataEntry)
        }
    }

    if (showSheet || editing != null) {
        LedgerEditorSheet(
            existing = editing,
            language = language,
            strings = strings,
            isSubmitting = isSubmitting,
            onDismiss = {
                showSheet = false
                editing = null
            },
            onSave = { name, phone, partyType, entryType, amount, note, dateIso ->
                onSaveEntry(editing?.id, name, phone, partyType, entryType, amount, note, editing?.linkedOrderId ?: "", dateIso) {
                    showSheet = false
                    editing = null
                }
            },
        )
    }

    deleting?.let { target ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(strings.delete) },
            text = { Text("${target.partyName} — ${formatInr(target.amount)}") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteEntry(target.id)
                        deleting = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) { Text(strings.delete) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text(strings.cancel) } },
        )
    }
}

@Composable
private fun LedgerKpiBox(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Surface(color = Color(0x20FFFFFF), shape = RoundedCornerShape(14.dp), modifier = modifier) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(value, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.titleLarge, color = accent, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color(0xFFE5ECF3), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LedgerEditorSheet(
    existing: LedgerEntry?,
    language: AppLanguage,
    strings: AppStrings,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, LedgerPartyType, LedgerEntryType, Long, String, String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var partyName by remember { mutableStateOf(existing?.partyName ?: "") }
    var partyPhone by remember { mutableStateOf(existing?.partyPhone ?: "") }
    var partyType by remember { mutableStateOf(existing?.partyTypeEnum ?: LedgerPartyType.CUSTOMER) }
    var entryType by remember { mutableStateOf(existing?.entryTypeEnum ?: LedgerEntryType.RECEIVE_DUE) }
    var amount by remember { mutableStateOf(existing?.amount?.toString() ?: "") }
    var note by remember { mutableStateOf(existing?.note ?: "") }
    var dateIso by remember { mutableStateOf(existing?.dateIso?.ifBlank { dateIsoToday() } ?: dateIsoToday()) }
    var err by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(strings.addKhataEntry, style = MaterialTheme.typography.headlineSmall)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(LedgerPartyType.entries) { p ->
                    FilterChip(
                        selected = partyType == p,
                        onClick = {
                            partyType = p
                            if (existing == null) {
                                entryType = when (p) {
                                    LedgerPartyType.CUSTOMER -> LedgerEntryType.RECEIVE_DUE
                                    LedgerPartyType.SUPPLIER -> LedgerEntryType.PAY_DUE
                                    LedgerPartyType.EXPENSE -> LedgerEntryType.PAID
                                }
                            }
                        },
                        label = { Text(p.label(language)) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ForgeAmber, selectedLabelColor = Color.White),
                        modifier = Modifier.height(48.dp),
                    )
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(LedgerEntryType.entries) { et ->
                    FilterChip(
                        selected = entryType == et,
                        onClick = { entryType = et },
                        label = { Text(et.label(language)) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SteelSlate, selectedLabelColor = Color.White),
                        modifier = Modifier.height(48.dp),
                    )
                }
            }
            OutlinedTextField(
                value = partyName,
                onValueChange = { partyName = it.take(120) },
                label = { Text(if (language == AppLanguage.HI) "पार्टी / ग्राहक / खर्च का नाम *" else "Party / Expense Name *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it.filter(Char::isDigit).take(8) },
                    label = { Text(if (language == AppLanguage.HI) "राशि (₹) *" else "Amount (₹) *") },
                    prefix = { Text("₹") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = dateIso,
                    onValueChange = { dateIso = it.take(20) },
                    label = { Text(if (language == AppLanguage.HI) "तारीख" else "Date") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }
            OutlinedTextField(
                value = partyPhone,
                onValueChange = { partyPhone = it.filter(Char::isDigit).take(15) },
                label = { Text(if (language == AppLanguage.HI) "मोबाइल नंबर (WhatsApp के लिए)" else "Phone (for WhatsApp)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(500) },
                label = { Text(if (language == AppLanguage.HI) "विवरण / बिल नोट" else "Note / Bill details") },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth(),
            )
            if (err != null) Text(err ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            Button(
                onClick = {
                    val amt = amount.toLongOrNull() ?: 0L
                    if (partyName.isBlank() || amt <= 0L) {
                        err = if (language == AppLanguage.HI) "नाम और 0 से ज़्यादा राशि लिखें" else "Enter party name and amount > 0"
                    } else {
                        onSave(partyName.trim(), partyPhone.trim(), partyType, entryType, amt, note.trim(), dateIso.trim().ifBlank { dateIsoToday() })
                    }
                },
                enabled = !isSubmitting,
                colors = ButtonDefaults.buttonColors(containerColor = ForgeAmber),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_ledger_button"),
            ) { Text(strings.saveChanges, style = MaterialTheme.typography.titleMedium) }
        }
    }
}
