package com.example.ui.owner

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.GAUGE_OPTIONS
import com.example.data.MATERIAL_OPTIONS
import com.example.data.OrderStatus
import com.example.data.WeldingCategory
import com.example.data.WeldingOrder
import com.example.data.WorkerProfile
import com.example.data.calculateAreaSqFt
import com.example.ui.AppStrings
import com.example.ui.OwnerOrderFilter
import com.example.ui.ShopIntents
import com.example.ui.StatusChip
import com.example.ui.UiState
import com.example.ui.WeldingImage
import com.example.ui.drawableForImageKey
import com.example.ui.formatInr
import com.example.ui.theme.ForgeAmber
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StatusDoneFg
import com.example.ui.theme.StatusPendingFg
import com.example.ui.theme.StatusReadyFg
import com.example.ui.theme.SteelSlate
import com.example.ui.theme.WhatsAppGreen

@Composable
fun OwnerDashboardScreen(
    ordersState: UiState<List<WeldingOrder>>,
    workers: List<WorkerProfile>,
    filter: OwnerOrderFilter,
    language: AppLanguage,
    isSubmitting: Boolean,
    onSelectFilter: (OwnerOrderFilter) -> Unit,
    onUpdateOrder: (
        orderId: String,
        status: OrderStatus,
        quotedPrice: Long,
        advancePaid: Long,
        estimatedDays: Long,
        ownerNote: String,
        materialCost: Long,
        laborCost: Long,
        deliveryDate: String,
        assignedWorkerId: String,
        assignedWorkerName: String,
        onDone: () -> Unit,
    ) -> Unit,
    onCreateWalkInOrder: (
        customerName: String,
        customerPhone: String,
        address: String,
        category: WeldingCategory,
        designTitle: String,
        widthFt: Long,
        widthIn: Long,
        heightFt: Long,
        heightIn: Long,
        quantity: Long,
        material: String,
        gauge: String,
        notes: String,
        quotedPrice: Long,
        advancePaid: Long,
        estimatedDays: Long,
        status: OrderStatus,
        materialCost: Long,
        laborCost: Long,
        deliveryDate: String,
        assignedWorkerId: String,
        assignedWorkerName: String,
        onDone: () -> Unit,
    ) -> Unit,
    onDeleteOrder: (String, () -> Unit) -> Unit,
) {
    val strings = remember(language) { AppStrings(language) }
    var managingOrder by remember { mutableStateOf<WeldingOrder?>(null) }
    var showWalkInSheet by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        when (ordersState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = ForgeAmber)
                }
            }
            is UiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Text(
                            text = ordersState.message,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(16.dp),
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
            is UiState.Success -> {
                val allOrders = ordersState.data
                val pendingCount = allOrders.count { it.statusEnum == OrderStatus.PENDING }
                val activeCount = allOrders.count {
                    it.statusEnum == OrderStatus.QUOTED || it.statusEnum == OrderStatus.IN_PROGRESS
                }
                val readyCount = allOrders.count { it.statusEnum == OrderStatus.READY }
                val balanceTotal = allOrders
                    .filter { it.statusEnum != OrderStatus.CANCELLED && it.statusEnum != OrderStatus.COMPLETED }
                    .sumOf { it.balanceDue }

                val filtered = remember(allOrders, filter) {
                    when (filter) {
                        OwnerOrderFilter.PENDING -> allOrders.filter { it.statusEnum == OrderStatus.PENDING }
                        OwnerOrderFilter.ACTIVE -> allOrders.filter {
                            it.statusEnum == OrderStatus.QUOTED || it.statusEnum == OrderStatus.IN_PROGRESS
                        }
                        OwnerOrderFilter.READY -> allOrders.filter { it.statusEnum == OrderStatus.READY }
                        OwnerOrderFilter.ALL -> allOrders
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 14.dp,
                        bottom = 88.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // KPI Summary Panel
                    item(key = "kpi_panel") {
                        Surface(
                            color = SteelSlate,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column {
                                        Text(
                                            text = strings.ownerName,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = strings.shopName,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFFFFCBA3),
                                        )
                                    }
                                    Surface(
                                        color = ForgeAmber,
                                        shape = RoundedCornerShape(10.dp),
                                    ) {
                                        Text(
                                            text = "${strings.totalOrdersLabel}: ${allOrders.size}",
                                            fontFamily = JetBrainsMonoFontFamily,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    KpiTile(
                                        label = strings.pendingLabel,
                                        value = pendingCount.toString(),
                                        accent = Color(0xFFFBBF24),
                                        modifier = Modifier.weight(1f),
                                        onClick = { onSelectFilter(OwnerOrderFilter.PENDING) },
                                    )
                                    KpiTile(
                                        label = strings.activeLabel,
                                        value = activeCount.toString(),
                                        accent = Color(0xFFFF8F42),
                                        modifier = Modifier.weight(1f),
                                        onClick = { onSelectFilter(OwnerOrderFilter.ACTIVE) },
                                    )
                                    KpiTile(
                                        label = strings.readyLabel,
                                        value = readyCount.toString(),
                                        accent = Color(0xFF2DD4BF),
                                        modifier = Modifier.weight(1f),
                                        onClick = { onSelectFilter(OwnerOrderFilter.READY) },
                                    )
                                }
                                if (balanceTotal > 0) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color(0x22FFFFFF))
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = strings.balanceToCollectLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color(0xFFD5E0EC),
                                        )
                                        Text(
                                            text = formatInr(balanceTotal),
                                            fontFamily = JetBrainsMonoFontFamily,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF6EE7B7),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Filter tabs
                    item(key = "filter_row") {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val chips = listOf(
                                Triple(OwnerOrderFilter.PENDING, "${strings.filterPending} ($pendingCount)", StatusPendingFg),
                                Triple(OwnerOrderFilter.ACTIVE, "${strings.filterActive} ($activeCount)", ForgeAmber),
                                Triple(OwnerOrderFilter.READY, "${strings.filterReady} ($readyCount)", StatusReadyFg),
                                Triple(OwnerOrderFilter.ALL, "${strings.filterAll} (${allOrders.size})", SteelSlate),
                            )
                            items(chips) { (f, label, color) ->
                                FilterChip(
                                    selected = filter == f,
                                    onClick = { onSelectFilter(f) },
                                    label = { Text(label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = color,
                                        selectedLabelColor = Color.White,
                                    ),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("owner_filter_${f.name.lowercase()}"),
                                )
                            }
                        }
                    }

                    // Order list
                    if (filtered.isEmpty()) {
                        item(key = "empty_owner") {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(28.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Inbox,
                                        contentDescription = null,
                                        tint = ForgeAmber,
                                        modifier = Modifier.size(44.dp),
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = strings.noOwnerOrders,
                                        style = MaterialTheme.typography.titleMedium,
                                        textAlign = TextAlign.Center,
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    OutlinedButton(
                                        onClick = { showWalkInSheet = true },
                                        modifier = Modifier.height(48.dp),
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(strings.walkInOrder)
                                    }
                                }
                            }
                        }
                    } else {
                        items(filtered, key = { it.id }) { order ->
                            OwnerOrderCard(
                                order = order,
                                language = language,
                                strings = strings,
                                onManage = { managingOrder = order },
                            )
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showWalkInSheet = true },
            containerColor = ForgeAmber,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("owner_add_order_fab"),
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = strings.walkInOrder,
            )
        }
    }

    managingOrder?.let { order ->
        ManageOrderSheet(
            order = order,
            workers = workers,
            language = language,
            strings = strings,
            isSubmitting = isSubmitting,
            onDismiss = { managingOrder = null },
            onSave = { status, quote, advance, days, note, matCost, labCost, delDate, wId, wName ->
                onUpdateOrder(order.id, status, quote, advance, days, note, matCost, labCost, delDate, wId, wName) {
                    managingOrder = null
                }
            },
            onDelete = {
                onDeleteOrder(order.id) {
                    managingOrder = null
                }
            },
        )
    }

    if (showWalkInSheet) {
        WalkInOrderSheet(
            workers = workers,
            language = language,
            strings = strings,
            isSubmitting = isSubmitting,
            onDismiss = { showWalkInSheet = false },
            onCreate = { name, phone, addr, cat, title, wFt, wIn, hFt, hIn, qty, mat, gauge, note, quote, adv, days, status, matCost, labCost, delDate, wId, wName ->
                onCreateWalkInOrder(
                    name, phone, addr, cat, title, wFt, wIn, hFt, hIn, qty, mat, gauge, note,
                    quote, adv, days, status, matCost, labCost, delDate, wId, wName,
                ) {
                    showWalkInSheet = false
                }
            },
        )
    }
}

@Composable
private fun KpiTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        color = Color(0x20FFFFFF),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() },
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.Start,
        ) {
            Text(
                text = value,
                fontFamily = JetBrainsMonoFontFamily,
                style = MaterialTheme.typography.headlineLarge,
                color = accent,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFE5ECF3),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun OwnerOrderCard(
    order: WeldingOrder,
    language: AppLanguage,
    strings: AppStrings,
    onManage: () -> Unit,
) {
    val context = LocalContext.current
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable { onManage() }
            .testTag("owner_order_card_${order.id}"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                WeldingImage(
                    drawableRes = drawableForImageKey(order.imageKey),
                    contentDescription = order.designTitle,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(12.dp)),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = order.customerName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = order.customerPhone,
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                StatusChip(status = order.statusEnum, lang = language)
            }

            Surface(
                color = MaterialTheme.colorScheme.background,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "${order.designTitle} (${order.categoryEnum.label(language)})",
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        text = "${order.measurementFormatted()} × ${order.quantity} pcs • ${order.areaSqFt} sq.ft.",
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.bodySmall,
                        color = ForgeAmber,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "${order.material} | ${order.gauge}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (order.address.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = order.address,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            if (order.customerNotes.isNotBlank()) {
                Text(
                    text = "\"${order.customerNotes}\"",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (order.assignedWorkerName.isNotBlank() || order.deliveryDate.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (order.assignedWorkerName.isNotBlank()) {
                        Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(8.dp)) {
                            Text(
                                text = "👷 ${order.assignedWorkerName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                maxLines = 1,
                            )
                        }
                    }
                    if (order.deliveryDate.isNotBlank()) {
                        Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(8.dp)) {
                            Text(
                                text = "📅 ${order.deliveryDate}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            if (order.quotedPrice > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "${strings.quotedPriceLabel}: ${formatInr(order.quotedPrice)}",
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "${strings.balanceDueLabel}: ${formatInr(order.balanceDue)}",
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (order.balanceDue == 0L) StatusDoneFg else ForgeAmber,
                        fontWeight = FontWeight.Bold,
                    )
                }
                if (order.totalCost > 0L) {
                    Text(
                        text = "${strings.estimatedProfitLabel}: ${formatInr(order.estimatedProfit)}",
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (order.estimatedProfit >= 0L) StatusDoneFg else MaterialTheme.colorScheme.error,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = { ShopIntents.dialPhone(context, order.customerPhone) },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                ) {
                    Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.callNow, maxLines = 1)
                }
                OutlinedButton(
                    onClick = {
                        val msg = ShopIntents.buildOrderWhatsAppMessage(order, language)
                        ShopIntents.openWhatsApp(context, order.customerPhone, msg)
                    },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Chat,
                        contentDescription = null,
                        tint = WhatsAppGreen,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.whatsapp, color = WhatsAppGreen, maxLines = 1)
                }
                Button(
                    onClick = onManage,
                    colors = ButtonDefaults.buttonColors(containerColor = SteelSlate),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier
                        .weight(1.1f)
                        .height(48.dp),
                ) {
                    Text(
                        text = if (language == AppLanguage.HI) "अपडेट करें" else "Update",
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ManageOrderSheet(
    order: WeldingOrder,
    workers: List<WorkerProfile>,
    language: AppLanguage,
    strings: AppStrings,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSave: (OrderStatus, Long, Long, Long, String, Long, Long, String, String, String) -> Unit,
    onDelete: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var status by remember { mutableStateOf(order.statusEnum) }
    var quote by remember { mutableStateOf(order.quotedPrice.takeIf { it > 0 }?.toString() ?: "") }
    var advance by remember { mutableStateOf(order.advancePaid.takeIf { it > 0 }?.toString() ?: "") }
    var days by remember { mutableStateOf(order.estimatedDays.takeIf { it > 0 }?.toString() ?: "") }
    var materialCost by remember { mutableStateOf(order.materialCost.takeIf { it > 0 }?.toString() ?: "") }
    var laborCost by remember { mutableStateOf(order.laborCost.takeIf { it > 0 }?.toString() ?: "") }
    var deliveryDate by remember { mutableStateOf(order.deliveryDate) }
    var selectedWorkerId by remember { mutableStateOf(order.assignedWorkerId) }
    var selectedWorkerName by remember { mutableStateOf(order.assignedWorkerName) }
    var ownerNote by remember { mutableStateOf(order.ownerNote) }
    var confirmDelete by remember { mutableStateOf(false) }

    val estProfit = (quote.toLongOrNull() ?: 0L) - (materialCost.toLongOrNull() ?: 0L) - (laborCost.toLongOrNull() ?: 0L)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(strings.manageOrderTitle, style = MaterialTheme.typography.headlineSmall)
            Text(
                text = "${order.customerName} • ${order.designTitle} (${order.measurementFormatted()}, ${order.areaSqFt} sq.ft.)",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Text(strings.updateStatusLabel, style = MaterialTheme.typography.titleSmall)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(OrderStatus.entries) { st ->
                    FilterChip(
                        selected = status == st,
                        onClick = { status = st },
                        label = { Text(st.label(language)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ForgeAmber,
                            selectedLabelColor = Color.White,
                        ),
                        modifier = Modifier.height(48.dp),
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = quote,
                    onValueChange = { quote = it.filter(Char::isDigit).take(8) },
                    label = { Text(strings.quotedPriceLabel) },
                    prefix = { Text("₹") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = advance,
                    onValueChange = { advance = it.filter(Char::isDigit).take(8) },
                    label = { Text(strings.advancePaidLabel) },
                    prefix = { Text("₹") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = materialCost,
                    onValueChange = { materialCost = it.filter(Char::isDigit).take(8) },
                    label = { Text(strings.materialCostLabel) },
                    prefix = { Text("₹") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = laborCost,
                    onValueChange = { laborCost = it.filter(Char::isDigit).take(8) },
                    label = { Text(strings.laborCostLabel) },
                    prefix = { Text("₹") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }
            if ((quote.toLongOrNull() ?: 0L) > 0L && ((materialCost.toLongOrNull() ?: 0L) > 0L || (laborCost.toLongOrNull() ?: 0L) > 0L)) {
                Text(
                    text = "${strings.estimatedProfitLabel}: ${formatInr(estProfit)}",
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (estProfit >= 0L) StatusDoneFg else MaterialTheme.colorScheme.error,
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = deliveryDate,
                    onValueChange = { deliveryDate = it.take(20) },
                    label = { Text(strings.deliveryDateLabel) },
                    singleLine = true,
                    modifier = Modifier.weight(1.4f),
                )
                OutlinedTextField(
                    value = days,
                    onValueChange = { days = it.filter(Char::isDigit).take(3) },
                    label = { Text(strings.estimatedDaysLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(0.8f),
                )
            }

            if (workers.isNotEmpty()) {
                Text(strings.assignWorkerLabel, style = MaterialTheme.typography.titleSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedWorkerId.isBlank(),
                            onClick = {
                                selectedWorkerId = ""
                                selectedWorkerName = ""
                            },
                            label = { Text(if (language == AppLanguage.HI) "कोई नहीं" else "None") },
                            modifier = Modifier.height(48.dp),
                        )
                    }
                    items(workers, key = { it.id }) { w ->
                        FilterChip(
                            selected = selectedWorkerId == w.id,
                            onClick = {
                                selectedWorkerId = w.id
                                selectedWorkerName = w.name
                            },
                            label = { Text(w.name) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SteelSlate, selectedLabelColor = Color.White),
                            modifier = Modifier.height(48.dp),
                        )
                    }
                }
            }

            OutlinedTextField(
                value = ownerNote,
                onValueChange = { ownerNote = it.take(1000) },
                label = { Text(strings.ownerMessageLabel) },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth(),
            )

            Button(
                onClick = {
                    onSave(
                        status,
                        quote.toLongOrNull() ?: 0L,
                        advance.toLongOrNull() ?: 0L,
                        days.toLongOrNull() ?: 0L,
                        ownerNote,
                        materialCost.toLongOrNull() ?: 0L,
                        laborCost.toLongOrNull() ?: 0L,
                        deliveryDate.trim(),
                        selectedWorkerId,
                        selectedWorkerName,
                    )
                },
                enabled = !isSubmitting,
                colors = ButtonDefaults.buttonColors(containerColor = ForgeAmber),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("owner_save_order_button"),
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
                } else {
                    Text(strings.saveChanges, style = MaterialTheme.typography.titleMedium)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        val updated = order.copy(
                            status = status.name,
                            quotedPrice = quote.toLongOrNull() ?: 0L,
                            advancePaid = advance.toLongOrNull() ?: 0L,
                            estimatedDays = days.toLongOrNull() ?: 0L,
                            ownerNote = ownerNote,
                        )
                        ShopIntents.openWhatsApp(
                            context,
                            order.customerPhone,
                            ShopIntents.buildOrderWhatsAppMessage(updated, language),
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                ) {
                    Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, tint = WhatsAppGreen, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.whatsapp, color = WhatsAppGreen)
                }
                TextButton(
                    onClick = { confirmDelete = true },
                    modifier = Modifier.height(48.dp),
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.delete, color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(strings.delete) },
            text = { Text("${order.customerName} - ${order.designTitle}") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDelete = false
                        onDelete()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) {
                    Text(strings.delete)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text(strings.cancel) }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WalkInOrderSheet(
    workers: List<WorkerProfile>,
    language: AppLanguage,
    strings: AppStrings,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onCreate: (
        String, String, String, WeldingCategory, String,
        Long, Long, Long, Long, Long, String, String, String,
        Long, Long, Long, OrderStatus, Long, Long, String, String, String,
    ) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var addr by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(WeldingCategory.SHUTTER) }
    var title by remember { mutableStateOf("") }
    var wFt by remember { mutableStateOf("10") }
    var hFt by remember { mutableStateOf("8") }
    var qty by remember { mutableStateOf("1") }
    var quote by remember { mutableStateOf("") }
    var advance by remember { mutableStateOf("") }
    var days by remember { mutableStateOf("7") }
    var deliveryDate by remember { mutableStateOf("") }
    var selectedWorkerId by remember { mutableStateOf("") }
    var selectedWorkerName by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }

    val area = calculateAreaSqFt(wFt.toLongOrNull() ?: 0L, 0L, hFt.toLongOrNull() ?: 0L, 0L, qty.toLongOrNull() ?: 1L)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(strings.walkInOrder, style = MaterialTheme.typography.headlineSmall)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(WeldingCategory.entries) { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat.label(language)) },
                        modifier = Modifier.height(48.dp),
                    )
                }
            }
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(100) },
                label = { Text(strings.customerName) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it.filter(Char::isDigit).take(15) },
                label = { Text(strings.customerPhone) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = title,
                onValueChange = { title = it.take(120) },
                label = { Text(strings.designNameLabel) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = addr,
                onValueChange = { addr = it.take(300) },
                label = { Text(strings.siteAddress) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = wFt,
                    onValueChange = { wFt = it.filter(Char::isDigit).take(3) },
                    label = { Text(strings.widthFt) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = hFt,
                    onValueChange = { hFt = it.filter(Char::isDigit).take(3) },
                    label = { Text(strings.heightFt) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = qty,
                    onValueChange = { qty = it.filter(Char::isDigit).take(3) },
                    label = { Text("Qty") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(0.8f),
                )
            }
            Text(
                text = "${strings.totalArea}: $area sq.ft.",
                fontFamily = JetBrainsMonoFontFamily,
                color = ForgeAmber,
                style = MaterialTheme.typography.labelLarge,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = quote,
                    onValueChange = { quote = it.filter(Char::isDigit).take(8) },
                    label = { Text(strings.quotedPriceLabel) },
                    prefix = { Text("₹") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = advance,
                    onValueChange = { advance = it.filter(Char::isDigit).take(8) },
                    label = { Text(strings.advancePaidLabel) },
                    prefix = { Text("₹") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it.take(1000) },
                label = { Text(strings.whatToBuild) },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth(),
            )
            if (err != null) {
                Text(err ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Button(
                onClick = {
                    if (name.isBlank() || phone.length < 8) {
                        err = strings.requiredFieldError
                    } else if (area <= 0.0) {
                        err = strings.invalidSizeError
                    } else {
                        err = null
                        val q = quote.toLongOrNull() ?: 0L
                        val st = if (q > 0) OrderStatus.QUOTED else OrderStatus.PENDING
                        onCreate(
                            name, phone, addr, category, title,
                            wFt.toLongOrNull() ?: 0L, 0L,
                            hFt.toLongOrNull() ?: 0L, 0L,
                            (qty.toLongOrNull() ?: 1L).coerceAtLeast(1L),
                            MATERIAL_OPTIONS.first(), GAUGE_OPTIONS[1],
                            notes, q, advance.toLongOrNull() ?: 0L, days.toLongOrNull() ?: 0L, st,
                            0L, 0L, deliveryDate.trim(), selectedWorkerId, selectedWorkerName,
                        )
                    }
                },
                enabled = !isSubmitting,
                colors = ButtonDefaults.buttonColors(containerColor = ForgeAmber),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                Text(strings.submitOrder, style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}
