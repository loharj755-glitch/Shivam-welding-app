package com.example.ui.customer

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.data.MaterialGroup
import com.example.data.RateUnit
import com.example.data.ShopInfo
import com.example.data.ShopRateItem
import com.example.data.calculateAreaSqFt
import com.example.data.calculateRunningFt
import com.example.ui.AppStrings
import com.example.ui.ShopIntents
import com.example.ui.UiState
import com.example.ui.formatInr
import com.example.ui.theme.ForgeAmber
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SteelSlate
import com.example.ui.theme.WhatsAppGreen
import com.example.ui.theme.WorkshopEmerald
import kotlin.math.roundToLong

@Composable
fun RatesScreen(
    ratesState: UiState<List<ShopRateItem>>,
    language: AppLanguage,
    onOrderFromRate: (ShopRateItem) -> Unit,
) {
    val context = LocalContext.current
    val strings = remember(language) { AppStrings(language) }

    val ratesList = (ratesState as? UiState.Success)?.data ?: emptyList()
    var selectedRateId by remember(ratesList) {
        mutableStateOf(ratesList.firstOrNull()?.id)
    }
    val selectedRate = ratesList.firstOrNull { it.id == selectedRateId } ?: ratesList.firstOrNull()

    val ironRates = remember(ratesList) { ratesList.filter { it.materialGroupEnum == MaterialGroup.IRON } }
    val steelRates = remember(ratesList) { ratesList.filter { it.materialGroupEnum == MaterialGroup.STEEL } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "rates_header") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = strings.rateCardTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Surface(
                        color = WorkshopEmerald.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(50),
                    ) {
                        Text(
                            text = strings.liveSyncedBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = WorkshopEmerald,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
                Text(
                    text = strings.rateCardSub,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Interactive Quick Estimate Calculator
        if (selectedRate != null) {
            item(key = "quick_calculator") {
                QuickRateCalculatorCard(
                    rateItem = selectedRate,
                    language = language,
                    strings = strings,
                    onOrderClick = { onOrderFromRate(selectedRate) },
                )
            }
        }

        when (ratesState) {
            is UiState.Loading -> {
                item(key = "loading_rates") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = ForgeAmber)
                    }
                }
            }
            is UiState.Error -> {
                item(key = "error_rates") {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = ratesState.message,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(20.dp),
                        )
                    }
                }
            }
            is UiState.Success -> {
                if (ratesList.isEmpty()) {
                    item(key = "empty_rates") {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CurrencyRupee,
                                    contentDescription = null,
                                    tint = ForgeAmber,
                                    modifier = Modifier.size(40.dp),
                                )
                                Text(
                                    text = strings.emptyRatesTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    textAlign = TextAlign.Center,
                                )
                                Text(
                                    text = strings.emptyRatesDesc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                } else {
                    if (ironRates.isNotEmpty()) {
                        item(key = "iron_group") {
                            RateGroupCard(
                                title = MaterialGroup.IRON.label(language),
                                accentColor = ForgeAmber,
                                items = ironRates,
                                selectedId = selectedRate?.id,
                                language = language,
                                strings = strings,
                                onSelect = { selectedRateId = it.id },
                            )
                        }
                    }
                    if (steelRates.isNotEmpty()) {
                        item(key = "steel_group") {
                            RateGroupCard(
                                title = MaterialGroup.STEEL.label(language),
                                accentColor = WorkshopEmerald,
                                items = steelRates,
                                selectedId = selectedRate?.id,
                                language = language,
                                strings = strings,
                                onSelect = { selectedRateId = it.id },
                            )
                        }
                    }
                }
            }
        }

        // Disclaimer & Direct Call / WhatsApp Shop buttons
        item(key = "rates_footer_actions") {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = strings.rateDisclaimer,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = { ShopIntents.dialPhone(context) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("rates_call_button"),
                        ) {
                            Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.callNow)
                        }
                        Button(
                            onClick = {
                                val msg = if (language == AppLanguage.HI) {
                                    "नमस्ते ${ShopInfo.OWNER_NAME_HI}, मुझे ${ShopInfo.SHOP_NAME_HI} से आज के भाव की जानकारी चाहिए।"
                                } else {
                                    "Hello ${ShopInfo.OWNER_NAME_EN}, I'd like to confirm today's fabrication rates at ${ShopInfo.SHOP_NAME_EN}."
                                }
                                ShopIntents.openWhatsApp(context, msg)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("rates_whatsapp_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.whatsapp)
                        }
                    }
                }
            }
        }

        item(key = "rates_bottom_space") {
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun QuickRateCalculatorCard(
    rateItem: ShopRateItem,
    language: AppLanguage,
    strings: AppStrings,
    onOrderClick: () -> Unit,
) {
    val context = LocalContext.current
    val unit = rateItem.unitEnum
    var widthFt by remember(rateItem.id) { mutableStateOf("10") }
    var widthIn by remember(rateItem.id) { mutableStateOf("0") }
    var heightFt by remember(rateItem.id) { mutableStateOf("8") }
    var heightIn by remember(rateItem.id) { mutableStateOf("0") }
    var lengthFt by remember(rateItem.id) { mutableStateOf("12") }
    var lengthIn by remember(rateItem.id) { mutableStateOf("0") }
    var weightKg by remember(rateItem.id) { mutableStateOf("50") }
    var quantity by remember(rateItem.id) { mutableStateOf("1") }

    val qty = (quantity.toLongOrNull() ?: 1L).coerceIn(1L, 500L)
    val totalUnits = when (unit) {
        RateUnit.SQFT -> calculateAreaSqFt(
            widthFt = widthFt.toLongOrNull() ?: 0L,
            widthIn = (widthIn.toLongOrNull() ?: 0L).coerceIn(0L, 11L),
            heightFt = heightFt.toLongOrNull() ?: 0L,
            heightIn = (heightIn.toLongOrNull() ?: 0L).coerceIn(0L, 11L),
            quantity = qty,
        )
        RateUnit.RFT -> calculateRunningFt(
            lengthFt = lengthFt.toLongOrNull() ?: 0L,
            lengthIn = (lengthIn.toLongOrNull() ?: 0L).coerceIn(0L, 11L),
            quantity = qty,
        )
        RateUnit.KG -> ((weightKg.toDoubleOrNull() ?: 0.0) * qty).let { (it * 10.0).roundToLong() / 10.0 }
        RateUnit.PCS -> qty.toDouble()
    }
    val estimate = (totalUnits * rateItem.rate).roundToLong()

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.5.dp, ForgeAmber.copy(alpha = 0.55f)),
        tonalElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("rate_calculator_card"),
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Default.Calculate,
                        contentDescription = null,
                        tint = ForgeAmber,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(strings.rateCalculatorTitle, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = rateItem.displayName(language),
                            style = MaterialTheme.typography.bodySmall,
                            color = ForgeAmber,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Text(
                        text = "${formatInr(rateItem.rate)}/${unit.shortLabel}",
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            when (unit) {
                RateUnit.SQFT -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = widthFt,
                            onValueChange = { widthFt = it.filter(Char::isDigit).take(3) },
                            label = { Text(strings.widthFt) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1.2f).testTag("calc_width_ft"),
                        )
                        OutlinedTextField(
                            value = widthIn,
                            onValueChange = {
                                val c = it.filter(Char::isDigit).take(2)
                                if ((c.toIntOrNull() ?: 0) <= 11) widthIn = c
                            },
                            label = { Text(strings.widthIn) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(0.9f),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = heightFt,
                            onValueChange = { heightFt = it.filter(Char::isDigit).take(3) },
                            label = { Text(strings.heightFt) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1.2f).testTag("calc_height_ft"),
                        )
                        OutlinedTextField(
                            value = heightIn,
                            onValueChange = {
                                val c = it.filter(Char::isDigit).take(2)
                                if ((c.toIntOrNull() ?: 0) <= 11) heightIn = c
                            },
                            label = { Text(strings.heightIn) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(0.9f),
                        )
                    }
                }
                RateUnit.RFT -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = lengthFt,
                            onValueChange = { lengthFt = it.filter(Char::isDigit).take(4) },
                            label = { Text(strings.lengthFt) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1.2f).testTag("calc_length_ft"),
                        )
                        OutlinedTextField(
                            value = lengthIn,
                            onValueChange = {
                                val c = it.filter(Char::isDigit).take(2)
                                if ((c.toIntOrNull() ?: 0) <= 11) lengthIn = c
                            },
                            label = { Text(strings.widthIn) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(0.9f),
                        )
                    }
                }
                RateUnit.KG -> {
                    OutlinedTextField(
                        value = weightKg,
                        onValueChange = { weightKg = it.filter { ch -> ch.isDigit() || ch == '.' }.take(6) },
                        label = { Text(strings.weightKg) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("calc_weight_kg"),
                    )
                }
                RateUnit.PCS -> Unit
            }

            OutlinedTextField(
                value = quantity,
                onValueChange = { quantity = it.filter(Char::isDigit).take(3) },
                label = { Text(strings.quantity) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("calc_quantity"),
            )

            // Summary strip
            Surface(
                color = SteelSlate,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = if (unit == RateUnit.RFT) strings.totalLength else strings.totalArea,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFBDCBD9),
                        )
                        Text(
                            text = "$totalUnits ${unit.shortLabel}",
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = strings.approxEstimate,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFFFD0AA),
                        )
                        Text(
                            text = formatInr(estimate),
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFFB273),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        val msg = if (language == AppLanguage.HI) {
                            "नमस्ते ${ShopInfo.OWNER_NAME_HI},\nअनुमानित हिसाब (${ShopInfo.SHOP_NAME_HI}):\nकाम: ${rateItem.displayName(language)}\nमाप: $totalUnits ${unit.shortLabel} @ ${formatInr(rateItem.rate)}/${unit.shortLabel}\nअनुमानित खर्च: ${formatInr(estimate)}\nकृपया पक्का रेट बताएं।"
                        } else {
                            "Hello ${ShopInfo.OWNER_NAME_EN},\nQuick Estimate (${ShopInfo.SHOP_NAME_EN}):\nItem: ${rateItem.displayName(language)}\nMeasure: $totalUnits ${unit.shortLabel} @ ${formatInr(rateItem.rate)}/${unit.shortLabel}\nApprox. Cost: ${formatInr(estimate)}\nPlease confirm the final quote."
                        }
                        ShopIntents.openWhatsApp(context, msg)
                    },
                    border = BorderStroke(1.dp, WhatsAppGreen.copy(alpha = 0.65f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("calc_share_whatsapp_button"),
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Chat,
                        contentDescription = null,
                        tint = WhatsAppGreen,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.shareEstimateBtn, color = WhatsAppGreen, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Button(
                    onClick = onOrderClick,
                    colors = ButtonDefaults.buttonColors(containerColor = ForgeAmber),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(0.95f)
                        .height(48.dp)
                        .testTag("calc_create_order_button"),
                ) {
                    Icon(Icons.Default.Straighten, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.requestQuoteBtn, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun RateGroupCard(
    title: String,
    accentColor: Color,
    items: List<ShopRateItem>,
    selectedId: String?,
    language: AppLanguage,
    strings: AppStrings,
    onSelect: (ShopRateItem) -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(vertical = 12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(accentColor)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Text(
                    text = strings.selectRateHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            items.forEachIndexed { idx, item ->
                if (idx > 0) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
                val isSelected = item.id == selectedId
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (isSelected) accentColor.copy(alpha = 0.08f) else Color.Transparent)
                        .clickable { onSelect(item) }
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .testTag("rate_row_${item.id}"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.displayName(language),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        )
                        if (item.spec.isNotBlank()) {
                            Text(
                                text = item.spec,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Surface(
                        color = if (isSelected) accentColor else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text(
                            text = "${formatInr(item.rate)}/${item.unitEnum.shortLabel}",
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) Color.White else accentColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }
    }
}
