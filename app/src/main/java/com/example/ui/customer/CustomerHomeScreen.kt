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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppLanguage
import com.example.data.DesignItem
import com.example.data.MaterialGroup
import com.example.data.PagedResult
import com.example.data.RateUnit
import com.example.data.WeldingCategory
import com.example.data.calculateAreaSqFt
import com.example.data.calculateRunningFt
import com.example.ui.AppStrings
import com.example.ui.DesignPhoto
import com.example.ui.OwnerQuickContactCard
import com.example.ui.ShopIntents
import com.example.ui.UiState
import com.example.ui.WeldingImage
import com.example.ui.formatInr
import com.example.ui.theme.ForgeAmber
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SteelSlate
import com.example.ui.theme.WhatsAppGreen
import com.example.ui.theme.WorkshopEmerald
import kotlin.math.roundToLong

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerHomeScreen(
    designsState: UiState<PagedResult<DesignItem>>,
    isLoadingMore: Boolean,
    selectedMaterialGroup: MaterialGroup?,
    selectedCategory: WeldingCategory?,
    language: AppLanguage,
    onSelectMaterialGroup: (MaterialGroup?) -> Unit,
    onSelectCategory: (WeldingCategory?) -> Unit,
    onLoadMore: () -> Unit,
    onOrderDesign: (DesignItem) -> Unit,
    onStartCustomOrder: () -> Unit,
) {
    val context = LocalContext.current
    val strings = remember(language) { AppStrings(language) }
    var activeDetailDesign by remember { mutableStateOf<DesignItem?>(null) }

    val page = (designsState as? UiState.Success)?.data
    val filteredDesigns = page?.items ?: emptyList()
    val hasMoreDesigns = page?.hasMore == true

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Hero Banner
        item(key = "hero") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 840.dp),
                shape = RoundedCornerShape(22.dp),
                tonalElevation = 2.dp,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f),
                ) {
                    WeldingImage(
                        drawableRes = R.drawable.img_hero_workshop,
                        contentDescription = stringResource(R.string.cd_workshop_hero),
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color(0xEE16202A),
                                        Color(0xAA16202A),
                                        Color(0x3816202A),
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                color = ForgeAmber,
                                shape = RoundedCornerShape(8.dp),
                            ) {
                                Text(
                                    text = strings.heroBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                            Surface(
                                color = Color(0xCC0E7C66),
                                shape = RoundedCornerShape(8.dp),
                            ) {
                                Text(
                                    text = strings.liveSyncedBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                        Column {
                            Text(
                                text = strings.heroTitle,
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White,
                                maxLines = 2,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = strings.heroSub,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFFFD3AE),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = onStartCustomOrder,
                                colors = ButtonDefaults.buttonColors(containerColor = ForgeAmber),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("hero_send_measurements_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Straighten,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = strings.customOrderCta,
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Direct Shop Owner Contact Bar
        item(key = "owner_contact") {
            OwnerQuickContactCard(strings = strings)
        }

        // Section Header
        item(key = "catalog_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = strings.browseCatalogTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                if (designsState is UiState.Success) {
                    val countSuffix = if (hasMoreDesigns) "+" else ""
                    Text(
                        text = "${filteredDesigns.size}$countSuffix ${strings.designsCountSuffix}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Material Group Chips (Iron MS/GI vs Stainless Steel SS)
        item(key = "material_group_chips") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedMaterialGroup == null,
                        onClick = { onSelectMaterialGroup(null) },
                        label = { Text(strings.allCategories) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SteelSlate,
                            selectedLabelColor = Color.White,
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("filter_group_all"),
                    )
                }
                items(MaterialGroup.entries) { group ->
                    val isSteel = group == MaterialGroup.STEEL
                    FilterChip(
                        selected = selectedMaterialGroup == group,
                        onClick = {
                            onSelectMaterialGroup(if (selectedMaterialGroup == group) null else group)
                        },
                        label = { Text(group.label(language)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = if (isSteel) WorkshopEmerald else ForgeAmber,
                            selectedLabelColor = Color.White,
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("filter_group_${group.name.lowercase()}"),
                    )
                }
            }
        }

        // All 10 Category Filter Chips
        item(key = "category_chips") {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp),
            ) {
                item {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { onSelectCategory(null) },
                        label = { Text(strings.allCategories) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SteelSlate,
                            selectedLabelColor = Color.White,
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("filter_cat_all"),
                    )
                }
                items(WeldingCategory.entries) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { onSelectCategory(if (selectedCategory == cat) null else cat) },
                        label = { Text(cat.label(language)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ForgeAmber,
                            selectedLabelColor = Color.White,
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("filter_cat_${cat.name.lowercase()}"),
                    )
                }
            }
        }

        // State handling for Live Published Designs
        when (designsState) {
            is UiState.Loading -> {
                item(key = "loading_designs") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = ForgeAmber)
                    }
                }
            }
            is UiState.Error -> {
                item(key = "error_designs") {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = designsState.message,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(20.dp),
                        )
                    }
                }
            }
            is UiState.Success -> {
                if (filteredDesigns.isEmpty()) {
                    item(key = "empty_designs") {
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
                                    imageVector = Icons.Default.Build,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(40.dp),
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = strings.emptyDesignsTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = strings.emptyDesignsDesc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    if (selectedCategory != null || selectedMaterialGroup != null) {
                                        OutlinedButton(
                                            onClick = {
                                                onSelectMaterialGroup(null)
                                                onSelectCategory(null)
                                            },
                                            modifier = Modifier.height(48.dp),
                                        ) {
                                            Text(strings.allCategories)
                                        }
                                    }
                                    Button(
                                        onClick = onStartCustomOrder,
                                        colors = ButtonDefaults.buttonColors(containerColor = ForgeAmber),
                                        modifier = Modifier.height(48.dp),
                                    ) {
                                        Text(strings.customOrderCta)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    items(filteredDesigns, key = { it.id }) { design ->
                        DesignShowcaseCard(
                            design = design,
                            language = language,
                            strings = strings,
                            onClick = { activeDetailDesign = design },
                            onOrderClick = { onOrderDesign(design) },
                            onWhatsAppShare = {
                                val msg = ShopIntents.buildDesignWhatsAppMessage(design, language)
                                ShopIntents.openWhatsApp(context, msg)
                            },
                        )
                    }
                    if (hasMoreDesigns) {
                        item(key = "load_more_designs") {
                            OutlinedButton(
                                onClick = onLoadMore,
                                enabled = !isLoadingMore,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("load_more_designs_button"),
                            ) {
                                if (isLoadingMore) {
                                    CircularProgressIndicator(
                                        strokeWidth = 2.dp,
                                        color = ForgeAmber,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(strings.loadingMore)
                                } else {
                                    Text(strings.loadMoreDesigns)
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "bottom_space") {
            Spacer(modifier = Modifier.height(20.dp))
        }
    }

    activeDetailDesign?.let { design ->
        DesignDetailSheet(
            design = design,
            language = language,
            strings = strings,
            onDismiss = { activeDetailDesign = null },
            onOrder = {
                activeDetailDesign = null
                onOrderDesign(design)
            },
        )
    }
}

@Composable
private fun DesignShowcaseCard(
    design: DesignItem,
    language: AppLanguage,
    strings: AppStrings,
    onClick: () -> Unit,
    onOrderClick: () -> Unit,
    onWhatsAppShare: () -> Unit,
) {
    val isSteel = design.materialGroupEnum == MaterialGroup.STEEL
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable { onClick() }
            .testTag("design_card_${design.id}"),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        tonalElevation = 1.dp,
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 10f),
            ) {
                DesignPhoto(
                    photoBase64 = design.photoBase64,
                    imageKey = design.imageKey,
                    contentDescription = design.displayTitle(language),
                    modifier = Modifier.fillMaxSize(),
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        color = Color(0xCC1E2A36),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text(
                            text = design.categoryEnum.label(language),
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                    Surface(
                        color = if (isSteel) WorkshopEmerald else Color(0xCC4A3219),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text(
                            text = if (isSteel) "SS" else "MS/GI",
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        )
                    }
                }
                Surface(
                    color = ForgeAmber,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(12.dp),
                ) {
                    Text(
                        text = "${formatInr(design.ratePerSqFt)}/${design.rateUnitEnum.shortLabel}",
                        color = Color.White,
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = design.displayTitle(language),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (design.description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = design.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SpecBadge(label = design.material, modifier = Modifier.weight(1f, fill = false))
                    SpecBadge(label = design.gauge, modifier = Modifier.weight(1f, fill = false))
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Button(
                        onClick = onOrderClick,
                        colors = ButtonDefaults.buttonColors(containerColor = ForgeAmber),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("order_design_btn_${design.id}"),
                    ) {
                        Text(
                            text = strings.orderThisDesign,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    OutlinedButton(
                        onClick = onWhatsAppShare,
                        border = BorderStroke(1.dp, WhatsAppGreen.copy(alpha = 0.65f)),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("share_design_wa_${design.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = stringResource(R.string.cd_share_design),
                            tint = WhatsAppGreen,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.whatsapp, color = WhatsAppGreen, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
fun SpecBadge(label: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(8.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DesignDetailSheet(
    design: DesignItem,
    language: AppLanguage,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onOrder: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val unit = design.rateUnitEnum
    var calcW by remember { mutableStateOf("10") }
    var calcH by remember { mutableStateOf("8") }
    var calcSingle by remember {
        mutableStateOf(
            when (unit) {
                RateUnit.RFT -> "12"
                RateUnit.KG -> "50"
                RateUnit.PCS -> "1"
                RateUnit.SQFT -> "1"
            }
        )
    }

    val unitsCount = when (unit) {
        RateUnit.SQFT -> calculateAreaSqFt(
            widthFt = calcW.toLongOrNull() ?: 0L,
            widthIn = 0L,
            heightFt = calcH.toLongOrNull() ?: 0L,
            heightIn = 0L,
            quantity = 1L,
        )
        RateUnit.RFT -> calculateRunningFt(
            lengthFt = calcSingle.toLongOrNull() ?: 0L,
            lengthIn = 0L,
            quantity = 1L,
        )
        RateUnit.KG -> (calcSingle.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
        RateUnit.PCS -> (calcSingle.toLongOrNull() ?: 0L).toDouble().coerceAtLeast(0.0)
    }
    val estCost = (unitsCount * design.ratePerSqFt).roundToLong()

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
            DesignPhoto(
                photoBase64 = design.photoBase64,
                imageKey = design.imageKey,
                contentDescription = design.displayTitle(language),
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 10f)
                    .clip(RoundedCornerShape(16.dp)),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = design.displayTitle(language),
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    Text(
                        text = "${design.categoryEnum.label(language)} • ${design.materialGroupEnum.label(language)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = ForgeAmber,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text(
                        text = "${formatInr(design.ratePerSqFt)}/${unit.shortLabel}",
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }
            if (design.description.isNotBlank()) {
                Text(
                    text = design.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SpecBadge(label = "${strings.materialLabel}: ${design.material}")
                SpecBadge(label = design.gauge)
            }

            // Unit-aware Quick Estimate Calculator
            Surface(
                color = MaterialTheme.colorScheme.background,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Calculate,
                            contentDescription = null,
                            tint = ForgeAmber,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = strings.rateCalculatorTitle,
                            style = MaterialTheme.typography.titleSmall,
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    if (unit == RateUnit.SQFT) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedTextField(
                                value = calcW,
                                onValueChange = { if (it.length <= 3) calcW = it.filter(Char::isDigit) },
                                label = { Text(strings.widthFt) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = calcH,
                                onValueChange = { if (it.length <= 3) calcH = it.filter(Char::isDigit) },
                                label = { Text(strings.heightFt) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f),
                            )
                        }
                    } else {
                        val fieldLabel = when (unit) {
                            RateUnit.RFT -> strings.lengthFt
                            RateUnit.KG -> strings.weightKg
                            RateUnit.PCS -> strings.quantity
                            RateUnit.SQFT -> ""
                        }
                        OutlinedTextField(
                            value = calcSingle,
                            onValueChange = { if (it.length <= 5) calcSingle = it.filter { ch -> ch.isDigit() || (unit == RateUnit.KG && ch == '.') } },
                            label = { Text(fieldLabel) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "$unitsCount ${unit.shortLabel}",
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            text = "${strings.approxEstimate}: ${formatInr(estCost)}",
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = ForgeAmber,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        val sizeNote = if (unit == RateUnit.SQFT) {
                            "${calcW}' × ${calcH}' ($unitsCount sq.ft.)"
                        } else {
                            "$unitsCount ${unit.shortLabel}"
                        }
                        val msg = ShopIntents.buildDesignWhatsAppMessage(design, language, sizeNote)
                        ShopIntents.openWhatsApp(context, msg)
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Chat,
                        contentDescription = null,
                        tint = WhatsAppGreen,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.whatsapp, color = WhatsAppGreen)
                }
                Button(
                    onClick = onOrder,
                    colors = ButtonDefaults.buttonColors(containerColor = ForgeAmber),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1.3f)
                        .height(50.dp)
                        .testTag("sheet_order_design_button"),
                ) {
                    Text(strings.orderThisDesign, maxLines = 1)
                }
            }
        }
    }
}
