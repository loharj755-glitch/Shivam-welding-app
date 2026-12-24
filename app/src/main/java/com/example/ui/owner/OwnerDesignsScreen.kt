package com.example.ui.owner

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppLanguage
import com.example.data.DesignItem
import com.example.data.DesignStatus
import com.example.data.GAUGE_OPTIONS
import com.example.data.IMAGE_KEY_OPTIONS
import com.example.data.MATERIAL_OPTIONS
import com.example.data.MaterialGroup
import com.example.data.PhotoCompressor
import com.example.data.RateUnit
import com.example.data.ShopInfo
import com.example.data.WeldingCategory
import com.example.ui.AppStrings
import com.example.ui.DesignPhoto
import com.example.ui.ShopIntents
import com.example.ui.WeldingImage
import com.example.ui.drawableForImageKey
import com.example.ui.formatInr
import com.example.ui.theme.ForgeAmber
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SteelSlate
import com.example.ui.theme.WhatsAppGreen
import kotlinx.coroutines.launch

@Composable
fun OwnerDesignsScreen(
    designs: List<DesignItem>,
    hasLiveDesigns: Boolean,
    language: AppLanguage,
    isSubmitting: Boolean,
    onSeedStarterDesigns: () -> Unit,
    onSaveDesign: (
        designId: String?,
        title: String,
        titleHi: String,
        category: WeldingCategory,
        description: String,
        material: String,
        gauge: String,
        ratePerSqFt: Long,
        rateUnit: RateUnit,
        materialGroup: MaterialGroup,
        imageKey: String,
        photoBase64: String,
        status: DesignStatus,
        onDone: () -> Unit,
    ) -> Unit,
    onToggleStatus: (DesignItem) -> Unit,
    onDeleteDesign: (String) -> Unit,
) {
    val strings = remember(language) { AppStrings(language) }
    var groupFilter by remember { mutableStateOf<MaterialGroup?>(null) }
    var editingDesign by remember { mutableStateOf<DesignItem?>(null) }
    var showCreateSheet by remember { mutableStateOf(false) }
    var designToDelete by remember { mutableStateOf<DesignItem?>(null) }

    val filtered = remember(designs, groupFilter) {
        if (groupFilter == null) designs else designs.filter { it.materialGroupEnum == groupFilter }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "catalog_header") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "${strings.navCatalog} (${designs.size})",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = strings.shareCatalogNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (!hasLiveDesigns) {
                item(key = "seed_banner") {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = strings.starterBanner,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Button(
                                onClick = onSeedStarterDesigns,
                                enabled = !isSubmitting,
                                colors = ButtonDefaults.buttonColors(containerColor = ForgeAmber),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("seed_starter_designs_button"),
                            ) {
                                Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(strings.seedStarter)
                            }
                        }
                    }
                }
            }

            item(key = "design_group_filter") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = groupFilter == null,
                        onClick = { groupFilter = null },
                        label = { Text(strings.allCategories) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ForgeAmber, selectedLabelColor = Color.White),
                        modifier = Modifier.height(48.dp),
                    )
                    MaterialGroup.entries.forEach { g ->
                        FilterChip(
                            selected = groupFilter == g,
                            onClick = { groupFilter = g },
                            label = { Text(g.label(language)) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ForgeAmber, selectedLabelColor = Color.White),
                            modifier = Modifier.height(48.dp),
                        )
                    }
                }
            }

            items(filtered, key = { it.id }) { design ->
                OwnerDesignCard(
                    design = design,
                    language = language,
                    onEdit = { editingDesign = design },
                    onToggle = { onToggleStatus(design) },
                    onDelete = { designToDelete = design },
                )
            }
        }

        FloatingActionButton(
            onClick = { showCreateSheet = true },
            containerColor = ForgeAmber,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("owner_add_design_fab"),
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = stringResource(R.string.cd_add_design),
            )
        }
    }

    if (showCreateSheet || editingDesign != null) {
        DesignEditorSheet(
            existing = editingDesign,
            language = language,
            strings = strings,
            isSubmitting = isSubmitting,
            onDismiss = {
                showCreateSheet = false
                editingDesign = null
            },
            onSave = { title, titleHi, cat, desc, mat, gauge, rate, rateUnit, group, imgKey, photoB64, status ->
                onSaveDesign(
                    editingDesign?.id,
                    title,
                    titleHi,
                    cat,
                    desc,
                    mat,
                    gauge,
                    rate,
                    rateUnit,
                    group,
                    imgKey,
                    photoB64,
                    status,
                ) {
                    showCreateSheet = false
                    editingDesign = null
                }
            },
        )
    }

    designToDelete?.let { d ->
        AlertDialog(
            onDismissRequest = { designToDelete = null },
            title = { Text(strings.delete) },
            text = { Text(d.displayTitle(language)) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteDesign(d.id)
                        designToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) { Text(strings.delete) }
            },
            dismissButton = {
                TextButton(onClick = { designToDelete = null }) { Text(strings.cancel) }
            },
        )
    }
}

@Composable
private fun OwnerDesignCard(
    design: DesignItem,
    language: AppLanguage,
    onEdit: () -> Unit,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
) {
    val context = LocalContext.current
    val isPublished = design.statusEnum == DesignStatus.PUBLISHED

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("owner_design_card_${design.id}"),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DesignPhoto(
                photoBase64 = design.photoBase64,
                imageKey = design.imageKey,
                contentDescription = design.displayTitle(language),
                modifier = Modifier
                    .size(84.dp)
                    .clip(RoundedCornerShape(14.dp)),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = design.displayTitle(language),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${design.categoryEnum.label(language)} • ${formatInr(design.ratePerSqFt)}/${design.rateUnitEnum.shortLabel}",
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.bodySmall,
                    color = ForgeAmber,
                )
                Text(
                    text = "${design.materialGroupEnum.label(language)} • ${design.statusEnum.label(language)}" +
                        if (design.photoBase64.isNotBlank()) " • 📷" else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isPublished) WhatsAppGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onToggle) {
                        Icon(
                            imageVector = if (isPublished) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                            contentDescription = "Toggle visibility",
                            tint = if (isPublished) WhatsAppGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(onClick = onEdit) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit design",
                            tint = SteelSlate,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(
                        onClick = {
                            val msg = "*${ShopInfo.SHOP_NAME_HI}*\n" +
                                "डिज़ाइन: ${design.titleHi} (${design.title})\n" +
                                "मटेरियल: ${design.material} | ${design.gauge}\n" +
                                "अनुमानित दर: ${formatInr(design.ratePerSqFt)} / ${design.rateUnitEnum.shortLabel}\n" +
                                "संपर्क: ${ShopInfo.OWNER_NAME_HI} - ${ShopInfo.OWNER_PHONE}"
                            ShopIntents.openWhatsApp(context, "", msg)
                        }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Chat,
                            contentDescription = "Share design",
                            tint = WhatsAppGreen,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    if (!design.id.startsWith("starter_")) {
                        IconButton(onClick = onDelete) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete design",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DesignEditorSheet(
    existing: DesignItem?,
    language: AppLanguage,
    strings: AppStrings,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, WeldingCategory, String, String, String, Long, RateUnit, MaterialGroup, String, String, DesignStatus) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var titleEn by remember { mutableStateOf(existing?.title ?: "") }
    var titleHi by remember { mutableStateOf(existing?.titleHi ?: "") }
    var category by remember { mutableStateOf(existing?.categoryEnum ?: WeldingCategory.SHUTTER) }
    var materialGroup by remember { mutableStateOf(existing?.materialGroupEnum ?: category.materialGroup) }
    var rateUnit by remember { mutableStateOf(existing?.rateUnitEnum ?: category.defaultUnit) }
    var description by remember { mutableStateOf(existing?.description ?: "") }
    var material by remember { mutableStateOf(existing?.material ?: MATERIAL_OPTIONS.first()) }
    var gauge by remember { mutableStateOf(existing?.gauge ?: GAUGE_OPTIONS[1]) }
    var rate by remember { mutableStateOf(existing?.ratePerSqFt?.toString() ?: category.typicalRate.toString()) }
    var imageKey by remember { mutableStateOf(existing?.imageKey ?: category.defaultImageKey) }
    var photoBase64 by remember { mutableStateOf(existing?.photoBase64 ?: "") }
    var compressingPhoto by remember { mutableStateOf(false) }
    var published by remember { mutableStateOf((existing?.statusEnum ?: DesignStatus.PUBLISHED) == DesignStatus.PUBLISHED) }
    var err by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            compressingPhoto = true
            scope.launch {
                val res = PhotoCompressor.compressToDataUrl(context, uri)
                compressingPhoto = false
                res.onSuccess { dataUrl ->
                    photoBase64 = dataUrl
                }.onFailure {
                    Toast.makeText(
                        context,
                        if (language == AppLanguage.HI) "फोटो लोड नहीं हो सकी" else "Failed to load photo",
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            }
        }
    }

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
            Text(
                text = if (existing == null) strings.addDesign else strings.editDesign,
                style = MaterialTheme.typography.headlineSmall,
            )

            // Real Gallery Photo Upload Card
            Surface(
                color = MaterialTheme.colorScheme.background,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        DesignPhoto(
                            photoBase64 = photoBase64,
                            imageKey = imageKey,
                            contentDescription = "Design preview",
                            modifier = Modifier
                                .size(76.dp)
                                .clip(RoundedCornerShape(12.dp)),
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = {
                                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                enabled = !compressingPhoto,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("pick_design_photo_button"),
                            ) {
                                if (compressingPhoto) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.pickPhoto, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            if (photoBase64.isNotBlank()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = strings.photoSelectedHint,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = WhatsAppGreen,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 2,
                                    )
                                    IconButton(onClick = { photoBase64 = "" }) {
                                        Icon(Icons.Default.Close, contentDescription = strings.removePhoto, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = titleHi,
                onValueChange = { titleHi = it.take(120) },
                label = { Text(if (language == AppLanguage.HI) "डिज़ाइन का नाम (हिंदी) *" else "Design Name (Hindi)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = titleEn,
                onValueChange = { titleEn = it.take(120) },
                label = { Text(if (language == AppLanguage.HI) "डिज़ाइन का नाम (English)" else "Design Name (English) *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MaterialGroup.entries.forEach { g ->
                    FilterChip(
                        selected = materialGroup == g,
                        onClick = { materialGroup = g },
                        label = { Text(g.label(language)) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ForgeAmber, selectedLabelColor = Color.White),
                        modifier = Modifier.height(48.dp),
                    )
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(WeldingCategory.entries) { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = {
                            category = cat
                            if (existing == null) {
                                imageKey = cat.defaultImageKey
                                materialGroup = cat.materialGroup
                                rateUnit = cat.defaultUnit
                                rate = cat.typicalRate.toString()
                            }
                        },
                        label = { Text(cat.label(language)) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ForgeAmber, selectedLabelColor = Color.White),
                        modifier = Modifier.height(48.dp),
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = rate,
                    onValueChange = { rate = it.filter(Char::isDigit).take(6) },
                    label = { Text(strings.approxRate) },
                    prefix = { Text("₹") },
                    suffix = { Text("/${rateUnit.shortLabel}") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(RateUnit.entries) { u ->
                    FilterChip(
                        selected = rateUnit == u,
                        onClick = { rateUnit = u },
                        label = { Text(u.label(language)) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SteelSlate, selectedLabelColor = Color.White),
                        modifier = Modifier.height(48.dp),
                    )
                }
            }

            Text(
                text = if (language == AppLanguage.HI) "डिफ़ॉल्ट कवर फोटो (अगर गैलरी फोटो न हो)" else "Fallback Sample Photo",
                style = MaterialTheme.typography.titleSmall,
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(IMAGE_KEY_OPTIONS) { (key, label) ->
                    val selected = imageKey == key
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(88.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) ForgeAmber else MaterialTheme.colorScheme.outline,
                                shape = RoundedCornerShape(12.dp),
                            )
                            .clickable { imageKey = key }
                            .padding(4.dp),
                    ) {
                        WeldingImage(
                            drawableRes = drawableForImageKey(key),
                            contentDescription = label,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(4f / 3f)
                                .clip(RoundedCornerShape(8.dp)),
                        )
                        Text(label, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(MATERIAL_OPTIONS) { m ->
                    FilterChip(selected = material == m, onClick = { material = m }, label = { Text(m) }, modifier = Modifier.height(48.dp))
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(GAUGE_OPTIONS) { g ->
                    FilterChip(selected = gauge == g, onClick = { gauge = g }, label = { Text(g) }, modifier = Modifier.height(48.dp))
                }
            }

            OutlinedTextField(
                value = description,
                onValueChange = { description = it.take(800) },
                label = { Text(if (language == AppLanguage.HI) "विवरण" else "Description") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (published) DesignStatus.PUBLISHED.label(language) else DesignStatus.HIDDEN.label(language),
                    style = MaterialTheme.typography.titleSmall,
                )
                Switch(checked = published, onCheckedChange = { published = it })
            }

            if (err != null) Text(err ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)

            Button(
                onClick = {
                    val en = titleEn.trim().ifBlank { titleHi.trim() }
                    val hi = titleHi.trim().ifBlank { titleEn.trim() }
                    if (en.isBlank()) {
                        err = if (language == AppLanguage.HI) "कृपया डिज़ाइन का नाम लिखें" else "Please enter a design name"
                    } else {
                        err = null
                        onSave(
                            en, hi, category, description.trim(), material, gauge,
                            rate.toLongOrNull() ?: 0L, rateUnit, materialGroup, imageKey, photoBase64,
                            if (published) DesignStatus.PUBLISHED else DesignStatus.HIDDEN,
                        )
                    }
                },
                enabled = !isSubmitting && !compressingPhoto,
                colors = ButtonDefaults.buttonColors(containerColor = ForgeAmber),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_design_button"),
            ) { Text(strings.saveChanges, style = MaterialTheme.typography.titleMedium) }
        }
    }
}
