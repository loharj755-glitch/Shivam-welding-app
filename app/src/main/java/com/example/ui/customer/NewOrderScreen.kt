package com.example.ui.customer

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AppLanguage
import com.example.data.GAUGE_OPTIONS
import com.example.data.MATERIAL_OPTIONS
import com.example.data.RateUnit
import com.example.data.ShopInfo
import com.example.data.ShopRateItem
import com.example.data.UserProfile
import com.example.data.WeldingCategory
import com.example.data.WeldingOrder
import com.example.data.calculateAreaSqFt
import com.example.ui.AppStrings
import com.example.ui.DesignPhoto
import com.example.ui.PreselectedOrderDesign
import com.example.ui.ShopIntents
import com.example.ui.formatInr
import com.example.ui.theme.ForgeAmber
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SteelSlate
import com.example.ui.theme.WhatsAppGreen
import kotlin.math.roundToLong

@Composable
fun NewOrderScreen(
    language: AppLanguage,
    userProfile: UserProfile?,
    defaultUserName: String?,
    liveRates: List<ShopRateItem>,
    preselectedDesign: PreselectedOrderDesign?,
    editingOrder: WeldingOrder?,
    isSubmitting: Boolean,
    onCancelEdit: () -> Unit,
    onSubmitOrder: (
        customerName: String,
        customerPhone: String,
        address: String,
        category: WeldingCategory,
        designId: String,
        designTitle: String,
        imageKey: String,
        widthFt: Long,
        widthIn: Long,
        heightFt: Long,
        heightIn: Long,
        quantity: Long,
        material: String,
        gauge: String,
        notes: String,
        rateUnit: RateUnit,
        photoUri: Uri?,
    ) -> Unit,
) {
    val context = LocalContext.current
    val strings = remember(language) { AppStrings(language) }

    var category by remember { mutableStateOf(editingOrder?.categoryEnum ?: preselectedDesign?.category ?: WeldingCategory.SHUTTER) }
    var designId by remember { mutableStateOf(editingOrder?.designId ?: preselectedDesign?.designId ?: "") }
    var designTitle by remember { mutableStateOf(editingOrder?.designTitle ?: preselectedDesign?.title ?: "") }
    var imageKey by remember { mutableStateOf(editingOrder?.imageKey ?: preselectedDesign?.imageKey ?: category.defaultImageKey) }
    var photoBase64 by remember { mutableStateOf(preselectedDesign?.photoBase64 ?: "") }
    var rateUnit by remember { mutableStateOf(editingOrder?.rateUnitEnum ?: preselectedDesign?.rateUnit ?: category.defaultUnit) }
    var unitRate by remember {
        mutableStateOf(
            preselectedDesign?.ratePerUnit
                ?: liveRates.firstOrNull { it.categoryEnum == category }?.rate
                ?: category.typicalRate
        )
    }

    var widthFt by remember { mutableStateOf(editingOrder?.widthFt?.takeIf { it > 0 }?.toString() ?: "10") }
    var widthIn by remember { mutableStateOf(editingOrder?.widthIn?.takeIf { it > 0 }?.toString() ?: "0") }
    var heightFt by remember { mutableStateOf(editingOrder?.heightFt?.takeIf { it > 0 }?.toString() ?: "8") }
    var heightIn by remember { mutableStateOf(editingOrder?.heightIn?.takeIf { it > 0 }?.toString() ?: "0") }
    var quantity by remember { mutableStateOf(editingOrder?.quantity?.toString() ?: "1") }

    var material by remember { mutableStateOf(editingOrder?.material ?: preselectedDesign?.material ?: MATERIAL_OPTIONS.first()) }
    var gauge by remember { mutableStateOf(editingOrder?.gauge ?: preselectedDesign?.gauge ?: GAUGE_OPTIONS[1]) }

    var customerName by remember { mutableStateOf(editingOrder?.customerName ?: userProfile?.displayName ?: defaultUserName ?: "") }
    var customerPhone by remember { mutableStateOf(editingOrder?.customerPhone ?: userProfile?.phone ?: "") }
    var address by remember { mutableStateOf(editingOrder?.address ?: userProfile?.address ?: "") }
    var notes by remember { mutableStateOf(editingOrder?.customerNotes ?: "") }
    var selectedPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(preselectedDesign, editingOrder) {
        when {
            editingOrder != null -> {
                category = editingOrder.categoryEnum
                designId = editingOrder.designId
                designTitle = editingOrder.designTitle
                imageKey = editingOrder.imageKey
                photoBase64 = ""
                rateUnit = editingOrder.rateUnitEnum
                unitRate = liveRates.firstOrNull { it.categoryEnum == editingOrder.categoryEnum }?.rate
                    ?: editingOrder.categoryEnum.typicalRate
                widthFt = editingOrder.widthFt.toString()
                widthIn = editingOrder.widthIn.toString()
                heightFt = editingOrder.heightFt.toString()
                heightIn = editingOrder.heightIn.toString()
                quantity = editingOrder.quantity.toString()
                material = editingOrder.material
                gauge = editingOrder.gauge
                customerName = editingOrder.customerName
                customerPhone = editingOrder.customerPhone
                address = editingOrder.address
                notes = editingOrder.customerNotes
                selectedPhotoUri = null
            }
            preselectedDesign != null -> {
                category = preselectedDesign.category
                designId = preselectedDesign.designId
                designTitle = preselectedDesign.title
                imageKey = preselectedDesign.imageKey
                photoBase64 = preselectedDesign.photoBase64
                rateUnit = preselectedDesign.rateUnit
                material = preselectedDesign.material
                gauge = preselectedDesign.gauge
                unitRate = preselectedDesign.ratePerUnit
            }
        }
    }

    LaunchedEffect(userProfile) {
        if (editingOrder == null && userProfile != null) {
            if (customerName.isBlank()) customerName = userProfile.displayName
            if (customerPhone.isBlank()) customerPhone = userProfile.phone
            if (address.isBlank()) address = userProfile.address
        }
    }

    // Zero-permission Android Photo Picker (no READ_MEDIA_IMAGES / READ_EXTERNAL_STORAGE needed)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedPhotoUri = uri
        }
    }

    val wFt = widthFt.toLongOrNull() ?: 0L
    val wIn = (widthIn.toLongOrNull() ?: 0L).coerceIn(0L, 11L)
    val hFt = heightFt.toLongOrNull() ?: 0L
    val hIn = (heightIn.toLongOrNull() ?: 0L).coerceIn(0L, 11L)
    val qty = (quantity.toLongOrNull() ?: 1L).coerceIn(1L, 500L)
    val areaSqFt = calculateAreaSqFt(wFt, wIn, hFt, hIn, qty)
    val estCost = if (rateUnit == RateUnit.SQFT) (areaSqFt * unitRate).roundToLong() else 0L

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (editingOrder != null) strings.editMeasurements else strings.customOrderCta,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = if (language == AppLanguage.HI) {
                            "सटीक नाप और विवरण भेजें — मालिक तुरंत रेट बताएंगे"
                        } else {
                            "Send exact size and metal specs for a live quote"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (editingOrder != null) {
                    IconButton(
                        onClick = onCancelEdit,
                        modifier = Modifier.testTag("cancel_edit_order_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.cd_close),
                        )
                    }
                }
            }
        }

        // Selected design preview banner (renders real Base64 photo if preselected from Owner catalog!)
        if (designTitle.isNotBlank()) {
            item(key = "selected_design_banner") {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, ForgeAmber.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        DesignPhoto(
                            photoBase64 = photoBase64,
                            imageKey = imageKey,
                            contentDescription = designTitle,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(12.dp)),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.designNameLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = ForgeAmber,
                            )
                            Text(
                                text = designTitle,
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = "${category.label(language)} • ~${formatInr(unitRate)}/${rateUnit.shortLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        // Category picker (locked when editing an existing PENDING order to respect live Firestore rules)
        if (editingOrder == null) {
            item(key = "category_picker") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (language == AppLanguage.HI) "क्या बनवाना है?" else "What do you need built?",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(WeldingCategory.entries) { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = {
                                    category = cat
                                    imageKey = cat.defaultImageKey
                                    photoBase64 = ""
                                    designId = ""
                                    val matchingRate = liveRates.firstOrNull { it.categoryEnum == cat }
                                    unitRate = matchingRate?.rate ?: cat.typicalRate
                                    rateUnit = matchingRate?.unitEnum ?: cat.defaultUnit
                                    if (designTitle.isBlank()) {
                                        designTitle = cat.label(language)
                                    }
                                },
                                label = { Text(cat.label(language)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SteelSlate,
                                    selectedLabelColor = Color.White,
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("order_cat_${cat.name.lowercase()}"),
                            )
                        }
                    }
                    OutlinedTextField(
                        value = designTitle,
                        onValueChange = { designTitle = it.take(120) },
                        label = { Text(strings.designNameLabel) },
                        placeholder = {
                            Text(
                                if (language == AppLanguage.HI) "जैसे: दुकान का रोलिंग शटर, CNC गेट" else "e.g. Shop Rolling Shutter, CNC Gate"
                            )
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("order_design_title_input"),
                    )
                }
            }
        }

        // Measurements Card with live Sq.Ft. + Estimate
        item(key = "measurements_card") {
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Straighten,
                            contentDescription = null,
                            tint = ForgeAmber,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.measurementsTitle,
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = widthFt,
                            onValueChange = { widthFt = it.filter(Char::isDigit).take(3) },
                            label = { Text(strings.widthFt) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1.3f)
                                .testTag("input_width_ft"),
                        )
                        OutlinedTextField(
                            value = widthIn,
                            onValueChange = {
                                val clean = it.filter(Char::isDigit).take(2)
                                if ((clean.toIntOrNull() ?: 0) <= 11) widthIn = clean
                            },
                            label = { Text(strings.widthIn) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(0.9f)
                                .testTag("input_width_in"),
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = heightFt,
                            onValueChange = { heightFt = it.filter(Char::isDigit).take(3) },
                            label = { Text(strings.heightFt) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1.3f)
                                .testTag("input_height_ft"),
                        )
                        OutlinedTextField(
                            value = heightIn,
                            onValueChange = {
                                val clean = it.filter(Char::isDigit).take(2)
                                if ((clean.toIntOrNull() ?: 0) <= 11) heightIn = clean
                            },
                            label = { Text(strings.heightIn) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(0.9f)
                                .testTag("input_height_in"),
                        )
                    }

                    OutlinedTextField(
                        value = quantity,
                        onValueChange = { quantity = it.filter(Char::isDigit).take(3) },
                        label = { Text(strings.quantity) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_quantity"),
                    )

                    Surface(
                        color = MaterialTheme.colorScheme.secondary,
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
                                    text = strings.totalArea,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFBDCBD9),
                                )
                                Text(
                                    text = "$areaSqFt sq.ft.",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = if (estCost > 0) strings.approxEstimate else strings.approxEstimate,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFFFD0AA),
                                )
                                Text(
                                    text = if (estCost > 0) formatInr(estCost) else "${formatInr(unitRate)}/${rateUnit.shortLabel}",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFFFB273),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Material & Gauge selectors
        item(key = "material_gauge") {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(strings.materialLabel, style = MaterialTheme.typography.titleSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(MATERIAL_OPTIONS) { opt ->
                            FilterChip(
                                selected = material == opt,
                                onClick = { material = opt },
                                label = { Text(opt) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ForgeAmber,
                                    selectedLabelColor = Color.White,
                                ),
                                modifier = Modifier.height(48.dp),
                            )
                        }
                    }
                    Text(strings.gaugeLabel, style = MaterialTheme.typography.titleSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(GAUGE_OPTIONS) { opt ->
                            FilterChip(
                                selected = gauge == opt,
                                onClick = { gauge = opt },
                                label = { Text(opt) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SteelSlate,
                                    selectedLabelColor = Color.White,
                                ),
                                modifier = Modifier.height(48.dp),
                            )
                        }
                    }
                }
            }
        }

        // Reference photo picker (Zero-permission Android Photo Picker)
        item(key = "photo_picker") {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(strings.photoSectionTitle, style = MaterialTheme.typography.titleSmall)
                    if (selectedPhotoUri != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                                .clip(RoundedCornerShape(14.dp)),
                        ) {
                            AsyncImage(
                                model = selectedPhotoUri,
                                contentDescription = stringResource(R.string.cd_pick_photo),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                            Surface(
                                color = Color(0xCC1E2A36),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(50))
                                    .clickable { selectedPhotoUri = null },
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = stringResource(R.string.cd_close),
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = WhatsAppGreen,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.photoSelectedHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = WhatsAppGreen,
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("pick_reference_photo_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.AddPhotoAlternate,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.pickPhoto)
                    }
                }
            }
        }

        // Customer details & notes (all editable while status == PENDING!)
        item(key = "customer_info") {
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
                    Text(strings.customerDetails, style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = customerName,
                        onValueChange = { customerName = it.take(100) },
                        label = { Text(strings.customerName) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_customer_name"),
                    )
                    OutlinedTextField(
                        value = customerPhone,
                        onValueChange = { customerPhone = it.filter(Char::isDigit).take(15) },
                        label = { Text(strings.customerPhone) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_customer_phone"),
                    )
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it.take(300) },
                        label = { Text(strings.siteAddress) },
                        maxLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_site_address"),
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it.take(1000) },
                        label = { Text(strings.whatToBuild) },
                        placeholder = {
                            Text(
                                if (language == AppLanguage.HI) {
                                    "जैसे: डबल लॉक रिंग चाहिए, मैट ब्लैक पेंट, ऊपर बॉक्स..."
                                } else {
                                    "e.g. Double lock ring, matte black paint, box cover..."
                                }
                            )
                        },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_work_notes"),
                    )
                }
            }
        }

        if (validationError != null) {
            item(key = "validation_error") {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = validationError ?: "",
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }
        }

        item(key = "actions") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        validationError = null
                        val cleanName = customerName.trim()
                        val cleanPhone = customerPhone.filter(Char::isDigit)
                        when {
                            cleanName.isBlank() || cleanPhone.length !in 8..20 -> {
                                validationError = strings.requiredFieldError
                            }
                            areaSqFt <= 0.0 -> {
                                validationError = strings.invalidSizeError
                            }
                            else -> {
                                onSubmitOrder(
                                    cleanName,
                                    cleanPhone,
                                    address.trim(),
                                    category,
                                    designId,
                                    designTitle.trim().ifBlank { category.label(language) },
                                    imageKey,
                                    wFt,
                                    wIn,
                                    hFt,
                                    hIn,
                                    qty,
                                    material,
                                    gauge,
                                    notes.trim(),
                                    rateUnit,
                                    selectedPhotoUri,
                                )
                            }
                        }
                    },
                    enabled = !isSubmitting,
                    colors = ButtonDefaults.buttonColors(containerColor = ForgeAmber),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("submit_order_button"),
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = Color.White,
                            strokeWidth = 2.5.dp,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (editingOrder != null) strings.saveChanges else strings.submitOrder,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                OutlinedButton(
                    onClick = {
                        val sizeText = "${wFt}' ${wIn}\" × ${hFt}' ${hIn}\" (Qty: $qty, $areaSqFt sq.ft.)"
                        val msg = "नमस्ते ${ShopInfo.OWNER_NAME_HI} (${ShopInfo.SHOP_NAME_HI}),\n" +
                            "काम: ${designTitle.ifBlank { category.label(language) }}\n" +
                            "नाप: $sizeText\n" +
                            "मटेरियल: $material | $gauge\n" +
                            "नाम: $customerName ($customerPhone)\n" +
                            (if (address.isNotBlank()) "पता: $address\n" else "") +
                            (if (notes.isNotBlank()) "नोट: $notes" else "")
                        val uri = selectedPhotoUri
                        if (uri != null) {
                            ShopIntents.sharePhotoWithText(context, uri, msg)
                        } else {
                            ShopIntents.openWhatsApp(context, msg)
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("order_whatsapp_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Chat,
                        contentDescription = null,
                        tint = WhatsAppGreen,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.sendOnWhatsApp, color = WhatsAppGreen)
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}
