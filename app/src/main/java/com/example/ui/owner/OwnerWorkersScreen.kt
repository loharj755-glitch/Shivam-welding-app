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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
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
import androidx.compose.material3.OutlinedButton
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
import com.example.data.OrderStatus
import com.example.data.WeldingOrder
import com.example.data.WorkerEntry
import com.example.data.WorkerEntryType
import com.example.data.WorkerProfile
import com.example.data.WorkerRole
import com.example.data.dateIsoToday
import com.example.data.formatMonthLabel
import com.example.ui.AppStrings
import com.example.ui.ShopIntents
import com.example.ui.UiState
import com.example.ui.formatInr
import com.example.ui.theme.ForgeAmber
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StatusCancelledFg
import com.example.ui.theme.StatusDoneFg
import com.example.ui.theme.StatusPendingFg
import com.example.ui.theme.SteelSlate
import com.example.ui.theme.WhatsAppGreen

@Composable
fun OwnerWorkersScreen(
    workersState: UiState<List<WorkerProfile>>,
    entriesState: UiState<List<WorkerEntry>>,
    ordersState: UiState<List<WeldingOrder>>,
    selectedMonthKey: String,
    language: AppLanguage,
    isSubmitting: Boolean,
    onShiftMonth: (Int) -> Unit,
    onSaveWorker: (
        workerId: String?,
        name: String,
        phone: String,
        role: WorkerRole,
        dailyWage: Long,
        email: String,
        active: Boolean,
        onDone: () -> Unit,
    ) -> Unit,
    onDeleteWorker: (String) -> Unit,
    onMarkAttendance: (WorkerProfile, String, WorkerEntryType) -> Unit,
    onAddMoneyEntry: (WorkerProfile, WorkerEntryType, Long, String, () -> Unit) -> Unit,
) {
    val context = LocalContext.current
    val strings = remember(language) { AppStrings(language) }
    val today = remember { dateIsoToday() }
    val monthLabel = remember(selectedMonthKey, language) { formatMonthLabel(selectedMonthKey, language) }

    var showWorkerSheet by remember { mutableStateOf(false) }
    var editingWorker by remember { mutableStateOf<WorkerProfile?>(null) }
    var moneyDialogTarget by remember { mutableStateOf<Pair<WorkerProfile, WorkerEntryType>?>(null) }
    var deletingWorker by remember { mutableStateOf<WorkerProfile?>(null) }

    val entries = (entriesState as? UiState.Success)?.data ?: emptyList()
    val activeOrders = remember(ordersState) {
        when (ordersState) {
            is UiState.Success -> ordersState.data.filter {
                it.statusEnum != OrderStatus.COMPLETED && it.statusEnum != OrderStatus.CANCELLED
            }
            else -> emptyList()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        when (workersState) {
            is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = ForgeAmber)
            }
            is UiState.Error -> Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(workersState.message, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
            }
            is UiState.Success -> {
                val workers = workersState.data
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item(key = "workers_header") {
                        Surface(color = SteelSlate, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(strings.workersTitle, style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
                                    Surface(color = ForgeAmber, shape = RoundedCornerShape(8.dp)) {
                                        Text(
                                            text = "${workers.size} ${if (language == AppLanguage.HI) "कारीगर" else "Workers"}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color(0x22FFFFFF), RoundedCornerShape(12.dp)),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    IconButton(onClick = { onShiftMonth(-1) }) {
                                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous month", tint = Color.White)
                                    }
                                    Text(monthLabel, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                                    IconButton(onClick = { onShiftMonth(1) }) {
                                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next month", tint = Color.White)
                                    }
                                }
                            }
                        }
                    }

                    if (workers.isEmpty()) {
                        item(key = "workers_empty") {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Default.Groups, contentDescription = null, tint = ForgeAmber, modifier = Modifier.size(44.dp))
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(strings.workersEmpty, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
                                }
                            }
                        }
                    } else {
                        items(workers, key = { it.id }) { worker ->
                            val wEntries = entries.filter { it.workerId == worker.id }
                            val todayStatus = wEntries.firstOrNull {
                                it.dateIso == today && it.entryTypeEnum in listOf(WorkerEntryType.PRESENT, WorkerEntryType.HALF_DAY, WorkerEntryType.ABSENT)
                            }?.entryTypeEnum
                            val presentDays = wEntries.count { it.entryTypeEnum == WorkerEntryType.PRESENT }
                            val halfDays = wEntries.count { it.entryTypeEnum == WorkerEntryType.HALF_DAY }
                            val earned = wEntries.filter { it.entryTypeEnum == WorkerEntryType.PRESENT || it.entryTypeEnum == WorkerEntryType.HALF_DAY }.sumOf { it.amount }
                            val advances = wEntries.filter { it.entryTypeEnum == WorkerEntryType.ADVANCE }.sumOf { it.amount }
                            val paid = wEntries.filter { it.entryTypeEnum == WorkerEntryType.PAYMENT }.sumOf { it.amount }
                            val balance = earned - advances - paid
                            val assignedCount = activeOrders.count { it.assignedWorkerId == worker.id }

                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(worker.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(
                                                text = "${worker.roleEnum.label(language)} • ${formatInr(worker.dailyWage)}/day" +
                                                    if (assignedCount > 0) " • $assignedCount orders" else "",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        if (worker.phone.isNotBlank()) {
                                            IconButton(onClick = { ShopIntents.dialPhone(context, worker.phone) }) {
                                                Icon(Icons.Default.Call, contentDescription = "Call worker", tint = ForgeAmber, modifier = Modifier.size(20.dp))
                                            }
                                        }
                                        IconButton(onClick = { editingWorker = worker }) {
                                            Icon(Icons.Default.Edit, contentDescription = "Edit worker", tint = SteelSlate, modifier = Modifier.size(20.dp))
                                        }
                                        IconButton(onClick = { deletingWorker = worker }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete worker", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                                        }
                                    }

                                    // Today attendance row
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = if (language == AppLanguage.HI) "आज:" else "Today:",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        listOf(
                                            WorkerEntryType.PRESENT to StatusDoneFg,
                                            WorkerEntryType.HALF_DAY to StatusPendingFg,
                                            WorkerEntryType.ABSENT to StatusCancelledFg,
                                        ).forEach { (type, col) ->
                                            FilterChip(
                                                selected = todayStatus == type,
                                                onClick = { onMarkAttendance(worker, today, type) },
                                                label = { Text(type.shortCode, fontWeight = FontWeight.Bold) },
                                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = col, selectedLabelColor = Color.White),
                                                modifier = Modifier
                                                    .height(48.dp)
                                                    .testTag("att_${worker.id}_${type.name.lowercase()}"),
                                            )
                                        }
                                    }

                                    // Monthly summary box
                                    Surface(color = MaterialTheme.colorScheme.background, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            WorkerStatCol(if (language == AppLanguage.HI) "हाज़िर" else "Days", "${presentDays}P/${halfDays}H")
                                            WorkerStatCol(if (language == AppLanguage.HI) "कमाई" else "Earned", formatInr(earned))
                                            WorkerStatCol(if (language == AppLanguage.HI) "खर्ची" else "Adv", formatInr(advances))
                                            WorkerStatCol(if (language == AppLanguage.HI) "बाकी" else "Due", formatInr(balance), if (balance > 0) ForgeAmber else StatusDoneFg)
                                        }
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = { moneyDialogTarget = worker to WorkerEntryType.ADVANCE },
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp),
                                        ) { Text(strings.addKharchi, maxLines = 1) }
                                        OutlinedButton(
                                            onClick = { moneyDialogTarget = worker to WorkerEntryType.PAYMENT },
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp),
                                        ) { Text(strings.paySalary, maxLines = 1) }
                                        if (worker.phone.isNotBlank()) {
                                            Button(
                                                onClick = {
                                                    val slip = ShopIntents.buildWorkerSalarySlip(worker, monthLabel, presentDays, halfDays, earned, advances, paid, balance)
                                                    ShopIntents.openWhatsApp(context, worker.phone, slip)
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen),
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp),
                                                modifier = Modifier.height(48.dp),
                                            ) {
                                                Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = "Send salary slip", modifier = Modifier.size(18.dp))
                                            }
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
            onClick = { showWorkerSheet = true },
            containerColor = ForgeAmber,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_worker_fab"),
        ) {
            Icon(Icons.Default.Add, contentDescription = strings.addWorker)
        }
    }

    if (showWorkerSheet || editingWorker != null) {
        WorkerEditorSheet(
            existing = editingWorker,
            language = language,
            strings = strings,
            isSubmitting = isSubmitting,
            onDismiss = {
                showWorkerSheet = false
                editingWorker = null
            },
            onSave = { name, phone, role, wage, email ->
                onSaveWorker(editingWorker?.id, name, phone, role, wage, email, true) {
                    showWorkerSheet = false
                    editingWorker = null
                }
            },
        )
    }

    moneyDialogTarget?.let { (worker, entryType) ->
        WorkerMoneyDialog(
            worker = worker,
            entryType = entryType,
            language = language,
            isSubmitting = isSubmitting,
            onDismiss = { moneyDialogTarget = null },
            onSave = { amt, note ->
                onAddMoneyEntry(worker, entryType, amt, note) {
                    moneyDialogTarget = null
                }
            },
        )
    }

    deletingWorker?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingWorker = null },
            title = { Text(strings.delete) },
            text = { Text(target.name) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteWorker(target.id)
                        deletingWorker = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) { Text(strings.delete) }
            },
            dismissButton = { TextButton(onClick = { deletingWorker = null }) { Text(strings.cancel) } },
        )
    }
}

@Composable
private fun WorkerStatCol(label: String, value: String, valueColor: Color = MaterialTheme.colorScheme.onSurface) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = valueColor)
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WorkerEditorSheet(
    existing: WorkerProfile?,
    language: AppLanguage,
    strings: AppStrings,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, WorkerRole, Long, String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var phone by remember { mutableStateOf(existing?.phone ?: "") }
    var role by remember { mutableStateOf(existing?.roleEnum ?: WorkerRole.WELDER) }
    var wage by remember { mutableStateOf(existing?.dailyWage?.toString() ?: "600") }
    var email by remember { mutableStateOf(existing?.email ?: "") }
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
            Text(if (existing == null) strings.addWorker else strings.editWorker, style = MaterialTheme.typography.headlineSmall)
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(100) },
                label = { Text(if (language == AppLanguage.HI) "कारीगर का नाम *" else "Worker Name *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(WorkerRole.entries) { r ->
                    FilterChip(
                        selected = role == r,
                        onClick = { role = r },
                        label = { Text(r.label(language)) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ForgeAmber, selectedLabelColor = Color.White),
                        modifier = Modifier.height(48.dp),
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = wage,
                    onValueChange = { wage = it.filter(Char::isDigit).take(6) },
                    label = { Text(strings.dailyWageLabel) },
                    prefix = { Text("₹") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.filter(Char::isDigit).take(15) },
                    label = { Text(if (language == AppLanguage.HI) "मोबाइल" else "Phone") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }
            OutlinedTextField(
                value = email,
                onValueChange = { email = it.take(120) },
                label = { Text(strings.workerEmailHint) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            if (err != null) Text(err ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            Button(
                onClick = {
                    if (name.isBlank()) {
                        err = if (language == AppLanguage.HI) "कारीगर का नाम लिखें" else "Enter worker name"
                    } else {
                        onSave(name.trim(), phone.trim(), role, wage.toLongOrNull() ?: 500L, email.trim())
                    }
                },
                enabled = !isSubmitting,
                colors = ButtonDefaults.buttonColors(containerColor = ForgeAmber),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_worker_button"),
            ) { Text(strings.saveChanges, style = MaterialTheme.typography.titleMedium) }
        }
    }
}

@Composable
private fun WorkerMoneyDialog(
    worker: WorkerProfile,
    entryType: WorkerEntryType,
    language: AppLanguage,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSave: (Long, String) -> Unit,
) {
    var amount by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${worker.name} — ${entryType.label(language)}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it.filter(Char::isDigit).take(7) },
                    label = { Text(if (language == AppLanguage.HI) "राशि (₹) *" else "Amount (₹) *") },
                    prefix = { Text("₹") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(300) },
                    label = { Text(if (language == AppLanguage.HI) "नोट (वैकल्पिक)" else "Note (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amount.toLongOrNull() ?: 0L
                    if (amt > 0L) onSave(amt, note.trim())
                },
                enabled = !isSubmitting && (amount.toLongOrNull() ?: 0L) > 0L,
                colors = ButtonDefaults.buttonColors(containerColor = ForgeAmber),
            ) { Text(if (language == AppLanguage.HI) "सेव करें" else "Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(if (language == AppLanguage.HI) "रद्द करें" else "Cancel") } },
    )
}
