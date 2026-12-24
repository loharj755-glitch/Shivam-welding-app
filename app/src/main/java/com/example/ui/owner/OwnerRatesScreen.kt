package com.example.ui.owner

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.MaterialGroup
import com.example.data.RateUnit
import com.example.data.ShopRateItem
import com.example.data.WeldingCategory
import com.example.ui.AppStrings
import com.example.ui.ShopIntents
import com.example.ui.formatInr
import com.example.ui.theme.ForgeAmber
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SteelSlate
import com.example.ui.theme.WhatsAppGreen

@Composable
fun OwnerRatesScreen(
    rates: List<ShopRateItem>,
    hasLiveRates: Boolean,
    language: AppLanguage,
    isSubmitting: Boolean,
    onBack: () -> Unit,
    onSeedStarterRates: () -> Unit,
    onSaveRate: (
        rateId: String?,
        nameEn: String,
        nameHi: String,
        category: WeldingCategory,
        materialGroup: MaterialGroup,
        spec: String,
        unit: RateUnit,
        rate: Long,
        sortOrder: Long,
        onDone: () -> Unit,
    ) -> Unit,
    onDeleteRate: (String) -> Unit,
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val strings = remember(language) { AppStrings(language) }
    var filterGroup by remember { mutableStateOf<MaterialGroup?>(null) }
    var editingRate by remember { mutableStateOf<ShopRateItem?>(null) }
    var showCreateSheet by remember { mutableStateOf(false) }
    var showCalc by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<ShopRateItem?>(null) }

    val visibleRates = remember(rates, filterGroup) {
        if (filterGroup == null) rates else rates.filter { it.materialGroupEnum == filterGroup }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "rates_header") {
                Surface(
                    color = SteelSlate,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = onBack) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = Color.White,
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.rateCardTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = strings.rateCardSub,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFD5E0EC),
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    val msg = ShopIntents.buildRateCardWhatsAppMessage(rates, language)
                                    ShopIntents.openWhatsApp(context, "", msg)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("share_rate_card_button"),
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (language == AppLanguage.HI) "भाव भेजें" else "Share", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { showCalc = true },
                                border = BorderStroke(1.dp, Color(0x66FFFFFF)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("open_rate_calc_button"),
                            ) {
                                Icon(Icons.Default.Calculate, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (language == AppLanguage.HI) "अनुमान जोड़ें" else "Calculator", maxLines = 1)
                            }
                        }
                    }
                }
            }

            if (!hasLiveRates) {
                item(key = "seed_rates") {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = if (language == AppLanguage.HI) "अभी डिफ़ॉल्ट भाव दिख रहे हैं। इन्हें लाइव सेव करने के लिए टैप करें।" else "Showing default starter rates. Tap below to save them live.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Button(
                                onClick = onSeedStarterRates,
                                enabled = !isSubmitting,
                                colors = ButtonDefaults.buttonColors(containerColor = ForgeAmber),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("seed_starter_rates_button"),
                            ) {
                                Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(strings.seedStarterRates)
                            }
                        }
                    }
                }
            }

            item(key = "group_filter") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = filterGroup == null,
                        onClick = { filterGroup = null },
                        label = { Text(strings.allCategories) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ForgeAmber, selectedLabelColor = Color.White),
                        modifier = Modifier.height(48.dp),
                    )
                    MaterialGroup.entries.forEach { g ->
                        FilterChip(
                            selected = filterGroup == g,
                            onClick = { filterGroup = g },
                            label = { Text(g.label(language)) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ForgeAmber, selectedLabelColor = Color.White),
                            modifier = Modifier.height(48.dp),
                        )
                    }
                }
            }

            items(visibleRates, key = { it.id }) { item ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.displayName(language),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${item.materialGroupEnum.label(language)}${if (item.spec.isNotBlank()) " • ${item.spec}" else ""}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Text(
                                text = "${formatInr(item.rate)}/${item.unitEnum.shortLabel}",
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = ForgeAmber,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                        IconButton(onClick = { editingRate = item }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit rate", tint = SteelSlate, modifier = Modifier.size(20.dp))
                        }
                        if (hasLiveRates) {
                            IconButton(onClick = { deleteTarget = item }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete rate", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showCreateSheet = true },
            containerColor = ForgeAmber,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_rate_fab"),
        ) {
            Icon(Icons.Default.Add, contentDescription = strings.addRate)
        }
    }

    if (showCreateSheet || editingRate != null) {
        RateEditorSheet(
            existing = editingRate,
            language = language,
            strings = strings,
            isSubmitting = isSubmitting,
            onDismiss = {
                showCreateSheet = false
                editingRate = null
            },
            onSave = { nameEn, nameHi, cat, grp, spec, unit, rateVal, sort ->
                onSaveRate(editingRate?.id, nameEn, nameHi, cat, grp, spec, unit, rateVal, sort) {
                    showCreateSheet = false
                    editingRate = null
                }
            },
        )
    }

    if (showCalc) {
        QuickRateCalcDialog(
            rates = rates,
            language = language,
            onDismiss = { showCalc = false },
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text(strings.delete) },
            text = { Text(target.displayName(language)) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteRate(target.id)
                        deleteTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) { Text(strings.delete) }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text(strings.cancel) } },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RateEditorSheet(
    existing: ShopRateItem?,
    language: AppLanguage,
    strings: AppStrings,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, WeldingCategory, MaterialGroup, String, RateUnit, Long, Long) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var nameHi by remember { mutableStateOf(existing?.nameHi ?: "") }
    var nameEn by remember { mutableStateOf(existing?.nameEn ?: "") }
    var spec by remember { mutableStateOf(existing?.spec ?: "") }
    var rate by remember { mutableStateOf(existing?.rate?.toString() ?: "") }
    var category by remember { mutableStateOf(existing?.categoryEnum ?: WeldingCategory.GATE) }
    var group by remember { mutableStateOf(existing?.materialGroupEnum ?: MaterialGroup.IRON) }
    var unit by remember { mutableStateOf(existing?.unitEnum ?: RateUnit.SQFT) }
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
            Text(if (existing == null) strings.addRate else strings.editRate, style = MaterialTheme.typography.headlineSmall)
            OutlinedTextField(
                value = nameHi,
                onValueChange = { nameHi = it.take(120) },
                label = { Text(if (language == AppLanguage.HI) "आइटम का नाम (हिंदी) *" else "Item Name (Hindi)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = nameEn,
                onValueChange = { nameEn = it.take(120) },
                label = { Text(if (language == AppLanguage.HI) "आइटम का नाम (English)" else "Item Name (English) *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MaterialGroup.entries.forEach { g ->
                    FilterChip(
                        selected = group == g,
                        onClick = { group = g },
                        label = { Text(g.label(language)) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ForgeAmber, selectedLabelColor = Color.White),
                        modifier = Modifier.height(48.dp),
                    )
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(RateUnit.entries) { u ->
                    FilterChip(
                        selected = unit == u,
                        onClick = { unit = u },
                        label = { Text(u.label(language)) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SteelSlate, selectedLabelColor = Color.White),
                        modifier = Modifier.height(48.dp),
                    )
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(WeldingCategory.entries) { c ->
                    FilterChip(
                        selected = category == c,
                        onClick = {
                            category = c
                            if (existing == null) group = c.materialGroup
                        },
                        label = { Text(c.label(language)) },
                        modifier = Modifier.height(48.dp),
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = rate,
                    onValueChange = { rate = it.filter(Char::isDigit).take(6) },
                    label = { Text(if (language == AppLanguage.HI) "भाव (₹) *" else "Rate (₹) *") },
                    prefix = { Text("₹") },
                    suffix = { Text("/${unit.shortLabel}") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = spec,
                    onValueChange = { spec = it.take(80) },
                    label = { Text(if (language == AppLanguage.HI) "गेज/विवरण" else "Spec/Gauge") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }
            if (err != null) Text(err ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            Button(
                onClick = {
                    val en = nameEn.trim().ifBlank { nameHi.trim() }
                    val hi = nameHi.trim().ifBlank { nameEn.trim() }
                    val rv = rate.toLongOrNull() ?: -1L
                    if (en.isBlank() || rv < 0L) {
                        err = if (language == AppLanguage.HI) "कृपया नाम और सही भाव लिखें" else "Enter valid name and rate"
                    } else {
                        onSave(en, hi, category, group, spec.trim(), unit, rv, existing?.sortOrder ?: 50L)
                    }
                },
                enabled = !isSubmitting,
                colors = ButtonDefaults.buttonColors(containerColor = ForgeAmber),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_rate_button"),
            ) { Text(strings.saveChanges, style = MaterialTheme.typography.titleMedium) }
        }
    }
}

@Composable
private fun QuickRateCalcDialog(
    rates: List<ShopRateItem>,
    language: AppLanguage,
    onDismiss: () -> Unit,
) {
    var selected by remember { mutableStateOf(rates.firstOrNull()) }
    var qtyInput by remember { mutableStateOf("50") }
    val qtyVal = qtyInput.toDoubleOrNull() ?: 0.0
    val unitRate = selected?.rate ?: 0L
    val total = (qtyVal * unitRate).toLong()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (language == AppLanguage.HI) "तुरंत भाव कैलकुलेटर" else "Quick Rate Calculator") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(rates, key = { it.id }) { item ->
                        FilterChip(
                            selected = selected?.id == item.id,
                            onClick = { selected = item },
                            label = { Text(item.displayName(language), maxLines = 1) },
                            modifier = Modifier.height(48.dp),
                        )
                    }
                }
                OutlinedTextField(
                    value = qtyInput,
                    onValueChange = { qtyInput = it.filter { ch -> ch.isDigit() || ch == '.' }.take(8) },
                    label = { Text(selected?.unitEnum?.label(language) ?: "Quantity") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${qtyInput.ifBlank { "0" }} ${selected?.unitEnum?.shortLabel ?: ""} × ${formatInr(unitRate)}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Text(
                            text = formatInr(total),
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = ForgeAmber,
                        )
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("OK") } },
    )
}
