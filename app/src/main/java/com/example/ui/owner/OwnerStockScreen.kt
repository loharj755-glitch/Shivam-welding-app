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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Warning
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
import com.example.data.StockCategory
import com.example.data.StockItem
import com.example.data.StockUnit
import com.example.ui.AppStrings
import com.example.ui.ShopIntents
import com.example.ui.UiState
import com.example.ui.formatInr
import com.example.ui.theme.ForgeAmber
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StatusCancelledBg
import com.example.ui.theme.StatusCancelledFg
import com.example.ui.theme.SteelSlate
import com.example.ui.theme.WhatsAppGreen

@Composable
fun OwnerStockScreen(
    stockState: UiState<List<StockItem>>,
    language: AppLanguage,
    isSubmitting: Boolean,
    onSeedStarterStock: () -> Unit,
    onAdjustStock: (StockItem, Long) -> Unit,
    onSaveStock: (
        itemId: String?,
        nameEn: String,
        nameHi: String,
        category: StockCategory,
        unit: StockUnit,
        quantity: Long,
        minQuantity: Long,
        lastRate: Long,
        supplierNote: String,
        onDone: () -> Unit,
    ) -> Unit,
    onDeleteStock: (String) -> Unit,
) {
    val context = LocalContext.current
    val strings = remember(language) { AppStrings(language) }
    var catFilter by remember { mutableStateOf<StockCategory?>(null) }
    var showSheet by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<StockItem?>(null) }
    var deleting by remember { mutableStateOf<StockItem?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        when (stockState) {
            is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = ForgeAmber)
            }
            is UiState.Error -> Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(stockState.message, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
            }
            is UiState.Success -> {
                val items = stockState.data
                val lowItems = remember(items) { items.filter { it.isLowStock } }
                val filtered = remember(items, catFilter) {
                    if (catFilter == null) items else items.filter { it.categoryEnum == catFilter }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item(key = "stock_header") {
                        Text(strings.stockTitle, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    }

                    if (lowItems.isNotEmpty()) {
                        item(key = "low_stock_banner") {
                            Surface(
                                color = StatusCancelledBg,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, StatusCancelledFg.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Warning, contentDescription = null, tint = StatusCancelledFg, modifier = Modifier.size(20.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "${strings.lowStockAlert} (${lowItems.size})",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = StatusCancelledFg,
                                        )
                                    }
                                    Button(
                                        onClick = {
                                            val msg = ShopIntents.buildMandiListWhatsAppMessage(lowItems, language)
                                            ShopIntents.openWhatsApp(context, "", msg)
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("whatsapp_mandi_list_button"),
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(strings.whatsappMandiList)
                                    }
                                }
                            }
                        }
                    }

                    if (items.isEmpty()) {
                        item(key = "seed_stock") {
                            Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        text = if (language == AppLanguage.HI) "लोहा पाइप, एंगल, पत्ती, SS पाइप, शटर स्प्रिंग, वेल्डिंग रॉड व प्राइमर की तैयार लिस्ट लोड करें।" else "Load starter iron/SS pipes, shutter parts, rods & primer list.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                    Button(
                                        onClick = onSeedStarterStock,
                                        enabled = !isSubmitting,
                                        colors = ButtonDefaults.buttonColors(containerColor = ForgeAmber),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("seed_starter_stock_button"),
                                    ) {
                                        Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(strings.seedStarterStock)
                                    }
                                }
                            }
                        }
                    } else {
                        item(key = "stock_filters") {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                item {
                                    FilterChip(
                                        selected = catFilter == null,
                                        onClick = { catFilter = null },
                                        label = { Text(strings.allCategories) },
                                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ForgeAmber, selectedLabelColor = Color.White),
                                        modifier = Modifier.height(48.dp),
                                    )
                                }
                                items(StockCategory.entries) { c ->
                                    FilterChip(
                                        selected = catFilter == c,
                                        onClick = { catFilter = c },
                                        label = { Text(c.label(language)) },
                                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ForgeAmber, selectedLabelColor = Color.White),
                                        modifier = Modifier.height(48.dp),
                                    )
                                }
                            }
                        }

                        items(filtered, key = { it.id }) { s ->
                            Surface(
                                color = if (s.isLowStock) Color(0xFFFFF5F5) else MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, if (s.isLowStock) StatusCancelledFg.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(s.displayName(language), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(
                                                text = "${s.categoryEnum.label(language)} • Min: ${s.minQuantity} ${s.unitEnum.label(language)}" +
                                                    if (s.lastRate > 0) " • ${formatInr(s.lastRate)}" else "",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (s.isLowStock) StatusCancelledFg else MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        IconButton(onClick = { editing = s }) {
                                            Icon(Icons.Default.Edit, contentDescription = "Edit stock item", tint = SteelSlate, modifier = Modifier.size(20.dp))
                                        }
                                        IconButton(onClick = { deleting = s }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete stock item", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = s.supplierNote,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(
                                                onClick = { onAdjustStock(s, -1L) },
                                                enabled = s.quantity > 0L,
                                                modifier = Modifier.testTag("stock_minus_${s.id}"),
                                            ) {
                                                Icon(Icons.Default.Remove, contentDescription = "Decrease quantity")
                                            }
                                            Surface(
                                                color = if (s.isLowStock) StatusCancelledBg else MaterialTheme.colorScheme.primaryContainer,
                                                shape = RoundedCornerShape(10.dp),
                                            ) {
                                                Text(
                                                    text = "${s.quantity} ${s.unitEnum.label(language)}",
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (s.isLowStock) StatusCancelledFg else ForgeAmber,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                )
                                            }
                                            IconButton(
                                                onClick = { onAdjustStock(s, 1L) },
                                                modifier = Modifier.testTag("stock_plus_${s.id}"),
                                            ) {
                                                Icon(Icons.Default.Add, contentDescription = "Increase quantity")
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
            onClick = { showSheet = true },
            containerColor = ForgeAmber,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_stock_fab"),
        ) {
            Icon(Icons.Default.Add, contentDescription = strings.addStockItem)
        }
    }

    if (showSheet || editing != null) {
        StockEditorSheet(
            existing = editing,
            language = language,
            strings = strings,
            isSubmitting = isSubmitting,
            onDismiss = {
                showSheet = false
                editing = null
            },
            onSave = { en, hi, cat, unit, qty, minQty, lastRate, note ->
                onSaveStock(editing?.id, en, hi, cat, unit, qty, minQty, lastRate, note) {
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
            text = { Text(target.displayName(language)) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteStock(target.id)
                        deleting = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) { Text(strings.delete) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text(strings.cancel) } },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StockEditorSheet(
    existing: StockItem?,
    language: AppLanguage,
    strings: AppStrings,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, StockCategory, StockUnit, Long, Long, Long, String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var nameHi by remember { mutableStateOf(existing?.nameHi ?: "") }
    var nameEn by remember { mutableStateOf(existing?.nameEn ?: "") }
    var category by remember { mutableStateOf(existing?.categoryEnum ?: StockCategory.IRON) }
    var unit by remember { mutableStateOf(existing?.unitEnum ?: StockUnit.PCS) }
    var qty by remember { mutableStateOf(existing?.quantity?.toString() ?: "0") }
    var minQty by remember { mutableStateOf(existing?.minQuantity?.toString() ?: "5") }
    var lastRate by remember { mutableStateOf(existing?.lastRate?.takeIf { it > 0 }?.toString() ?: "") }
    var supplierNote by remember { mutableStateOf(existing?.supplierNote ?: "") }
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
            Text(strings.addStockItem, style = MaterialTheme.typography.headlineSmall)
            OutlinedTextField(
                value = nameHi,
                onValueChange = { nameHi = it.take(120) },
                label = { Text(if (language == AppLanguage.HI) "माल का नाम (हिंदी) *" else "Item Name (Hindi)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = nameEn,
                onValueChange = { nameEn = it.take(120) },
                label = { Text(if (language == AppLanguage.HI) "माल का नाम (English)" else "Item Name (English) *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(StockCategory.entries) { c ->
                    FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c.label(language)) }, modifier = Modifier.height(48.dp))
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(StockUnit.entries) { u ->
                    FilterChip(selected = unit == u, onClick = { unit = u }, label = { Text(u.label(language)) }, modifier = Modifier.height(48.dp))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = qty,
                    onValueChange = { qty = it.filter(Char::isDigit).take(7) },
                    label = { Text(if (language == AppLanguage.HI) "अभी स्टॉक" else "Stock Qty") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = minQty,
                    onValueChange = { minQty = it.filter(Char::isDigit).take(7) },
                    label = { Text(if (language == AppLanguage.HI) "कम अलर्ट" else "Min Alert") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = lastRate,
                    onValueChange = { lastRate = it.filter(Char::isDigit).take(7) },
                    label = { Text("₹ Rate") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }
            OutlinedTextField(
                value = supplierNote,
                onValueChange = { supplierNote = it.take(200) },
                label = { Text(if (language == AppLanguage.HI) "सप्लायर / साइज नोट" else "Supplier / Size Note") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            if (err != null) Text(err ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            Button(
                onClick = {
                    val en = nameEn.trim().ifBlank { nameHi.trim() }
                    val hi = nameHi.trim().ifBlank { nameEn.trim() }
                    if (en.isBlank()) {
                        err = if (language == AppLanguage.HI) "कृपया आइटम का नाम लिखें" else "Enter item name"
                    } else {
                        onSave(en, hi, category, unit, qty.toLongOrNull() ?: 0L, minQty.toLongOrNull() ?: 5L, lastRate.toLongOrNull() ?: 0L, supplierNote.trim())
                    }
                },
                enabled = !isSubmitting,
                colors = ButtonDefaults.buttonColors(containerColor = ForgeAmber),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_stock_button"),
            ) { Text(strings.saveChanges, style = MaterialTheme.typography.titleMedium) }
        }
    }
}
