package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.Hardware
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material.icons.outlined.CurrencyRupee
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material.icons.outlined.ViewCarousel
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.OrderStatus
import com.example.data.ShopInfo
import com.example.ui.customer.CustomerHomeScreen
import com.example.ui.customer.CustomerOrdersScreen
import com.example.ui.customer.NewOrderScreen
import com.example.ui.customer.RatesScreen
import com.example.ui.theme.ForgeAmber
import com.example.ui.theme.ForgeAmberContainer
import com.example.ui.theme.SteelSlate
import com.example.ui.theme.WhatsAppGreen

private const val TAB_DESIGNS = "customer_designs"
private const val TAB_RATES = "customer_rates"
private const val TAB_ORDER = "customer_order"
private const val TAB_MY_ORDERS = "customer_my_orders"

private data class CustomerNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val badgeCount: Int = 0,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppScaffold(
    viewModel: WeldingViewModel,
    onSignedOut: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val language by viewModel.language.collectAsStateWithLifecycle()
    val selectedMaterialGroup by viewModel.selectedMaterialGroup.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val preselectedDesign by viewModel.preselectedDesign.collectAsStateWithLifecycle()
    val editingOrder by viewModel.editingOrder.collectAsStateWithLifecycle()
    val orderPhotoUris by viewModel.orderPhotoUris.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()
    val ordersState by viewModel.ordersState.collectAsStateWithLifecycle()
    val isLoadingMoreOrders by viewModel.isLoadingMoreOrders.collectAsStateWithLifecycle()
    val lastSubmittedOrder by viewModel.lastSubmittedOrder.collectAsStateWithLifecycle()

    val strings = remember(language) { AppStrings(language) }
    var currentTab by remember { mutableStateOf(TAB_DESIGNS) }
    var showAccountDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val activeOrdersCount = remember(ordersState) {
        (ordersState as? UiState.Success)?.data?.items?.count {
            it.statusEnum == OrderStatus.PENDING ||
                it.statusEnum == OrderStatus.QUOTED ||
                it.statusEnum == OrderStatus.IN_PROGRESS ||
                it.statusEnum == OrderStatus.READY
        } ?: 0
    }

    val tabs = remember(strings, activeOrdersCount) {
        listOf(
            CustomerNavTab(TAB_DESIGNS, strings.navDesigns, Icons.Filled.ViewCarousel, Icons.Outlined.ViewCarousel),
            CustomerNavTab(TAB_RATES, strings.navRates, Icons.Filled.CurrencyRupee, Icons.Outlined.CurrencyRupee),
            CustomerNavTab(TAB_ORDER, strings.navOrder, Icons.Filled.Straighten, Icons.Outlined.Straighten),
            CustomerNavTab(TAB_MY_ORDERS, strings.navMyOrders, Icons.AutoMirrored.Filled.ReceiptLong, Icons.AutoMirrored.Outlined.ReceiptLong, activeOrdersCount),
        )
    }

    BackHandler(enabled = currentTab != TAB_DESIGNS) {
        if (currentTab == TAB_ORDER && editingOrder != null) {
            viewModel.cancelEditingOrder()
            currentTab = TAB_MY_ORDERS
        } else {
            currentTab = TAB_DESIGNS
        }
    }


    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = SteelSlate,
                        titleContentColor = Color.White,
                    ),
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(color = ForgeAmber, shape = CircleShape, modifier = Modifier.size(34.dp)) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Hardware,
                                        contentDescription = stringResource(R.string.cd_app_logo),
                                        tint = Color.White,
                                        modifier = Modifier.size(19.dp),
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = strings.appTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = ShopInfo.OWNER_PHONE,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFFFCBA3),
                                    maxLines = 1,
                                )
                            }
                        }
                    },
                    actions = {
                        Surface(
                            color = Color(0x28FFFFFF),
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, Color(0x44FFFFFF)),
                            modifier = Modifier
                                .padding(end = 2.dp)
                                .height(48.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable { viewModel.toggleLanguage() }
                                .testTag("topbar_language_toggle"),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 14.dp),
                            ) {
                                Text(
                                    text = strings.langToggleLabel,
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                        IconButton(
                            onClick = { showAccountDialog = true },
                            modifier = Modifier.testTag("topbar_account_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = strings.accountTitle,
                                tint = Color.White,
                            )
                        }
                    },
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 4.dp) {
                        tabs.forEach { tab ->
                            val selected = currentTab == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab.route },
                                icon = {
                                    BadgedBox(
                                        badge = {
                                            if (tab.badgeCount > 0) {
                                                Badge(containerColor = ForgeAmber, contentColor = Color.White) {
                                                    Text(tab.badgeCount.toString())
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label,
                                        )
                                    }
                                },
                                label = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ForgeAmber,
                                    selectedTextColor = ForgeAmber,
                                    indicatorColor = ForgeAmberContainer,
                                ),
                                modifier = Modifier.testTag("nav_${tab.route}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        tabs.forEach { tab ->
                            val selected = currentTab == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab.route },
                                icon = {
                                    BadgedBox(
                                        badge = {
                                            if (tab.badgeCount > 0) {
                                                Badge(containerColor = ForgeAmber, contentColor = Color.White) {
                                                    Text(tab.badgeCount.toString())
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label,
                                        )
                                    }
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag("rail_${tab.route}"),
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                ) {
                    when (currentTab) {
                        TAB_DESIGNS -> {
                            val designsState by viewModel.designsState.collectAsStateWithLifecycle()
                            val isLoadingMoreDesigns by viewModel.isLoadingMoreDesigns.collectAsStateWithLifecycle()
                            CustomerHomeScreen(
                                designsState = designsState,
                                isLoadingMore = isLoadingMoreDesigns,
                                selectedMaterialGroup = selectedMaterialGroup,
                                selectedCategory = selectedCategory,
                                language = language,
                                onSelectMaterialGroup = viewModel::selectMaterialGroup,
                                onSelectCategory = viewModel::selectCategory,
                                onLoadMore = viewModel::loadMoreDesigns,
                                onOrderDesign = { design ->
                                    viewModel.preselectDesignForOrder(design)
                                    currentTab = TAB_ORDER
                                },
                                onStartCustomOrder = {
                                    viewModel.cancelEditingOrder()
                                    viewModel.clearPreselectedDesign()
                                    currentTab = TAB_ORDER
                                },
                            )
                        }
                        TAB_RATES -> {
                            val ratesState by viewModel.ratesState.collectAsStateWithLifecycle()
                            RatesScreen(
                                ratesState = ratesState,
                                language = language,
                                onOrderFromRate = { rateItem ->
                                    viewModel.preselectRateForOrder(rateItem)
                                    currentTab = TAB_ORDER
                                },
                            )
                        }
                        TAB_ORDER -> {
                            val ratesState by viewModel.ratesState.collectAsStateWithLifecycle()
                            val liveRatesList = remember(ratesState) {
                                (ratesState as? UiState.Success)?.data ?: emptyList()
                            }
                            NewOrderScreen(
                                language = language,
                                userProfile = userProfile,
                                defaultUserName = viewModel.userDisplayName,
                                liveRates = liveRatesList,
                                preselectedDesign = preselectedDesign,
                                editingOrder = editingOrder,
                                isSubmitting = isSubmitting,
                                onCancelEdit = {
                                    viewModel.cancelEditingOrder()
                                    currentTab = TAB_MY_ORDERS
                                },
                                onSubmitOrder = { name, phone, addr, cat, dId, dTitle, imgKey, wFt, wIn, hFt, hIn, qty, mat, gauge, notes, rUnit, photoUri ->
                                    viewModel.submitOrUpdateOrder(
                                        customerName = name,
                                        customerPhone = phone,
                                        address = addr,
                                        category = cat,
                                        designId = dId,
                                        designTitle = dTitle,
                                        imageKey = imgKey,
                                        widthFt = wFt,
                                        widthIn = wIn,
                                        heightFt = hFt,
                                        heightIn = hIn,
                                        quantity = qty,
                                        material = mat,
                                        gauge = gauge,
                                        notes = notes,
                                        rateUnit = rUnit,
                                        photoUri = photoUri,
                                        onNavigateToOrders = { currentTab = TAB_MY_ORDERS },
                                    )
                                },
                            )
                        }
                        TAB_MY_ORDERS -> CustomerOrdersScreen(
                            ordersState = ordersState,
                            isLoadingMore = isLoadingMoreOrders,
                            photoUris = orderPhotoUris,
                            language = language,
                            onLoadMore = viewModel::loadMoreOrders,
                            onCreateOrderClick = {
                                viewModel.cancelEditingOrder()
                                viewModel.clearPreselectedDesign()
                                currentTab = TAB_ORDER
                            },
                            onEditOrder = { order ->
                                viewModel.startEditingOrder(order)
                                currentTab = TAB_ORDER
                            },
                            onCancelOrder = viewModel::cancelOrder,
                        )
                    }
                }
            }
        }
    }

    // Post-submit dialog offering 1-tap WhatsApp share (with optional reference photo!)
    lastSubmittedOrder?.let { submitted ->
        AlertDialog(
            onDismissRequest = { viewModel.dismissSubmittedOrderDialog() },
            icon = {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = WhatsAppGreen,
                    modifier = Modifier.size(36.dp),
                )
            },
            title = { Text(strings.orderSubmittedDialogTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(strings.orderSubmittedDialogDesc, style = MaterialTheme.typography.bodyMedium)
                    Surface(
                        color = MaterialTheme.colorScheme.background,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(submitted.designTitle, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                            Text(submitted.sizeSummary, style = MaterialTheme.typography.bodySmall)
                            Text("${submitted.material} • ${submitted.gauge}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val msg = "नमस्ते ${ShopInfo.OWNER_NAME_HI} (${ShopInfo.SHOP_NAME_HI}),\n" +
                            "मैंने अभी ऐप से नया ऑर्डर भेजा है:\n" +
                            "काम: ${submitted.designTitle}\n" +
                            "नाप: ${submitted.sizeSummary}\n" +
                            "मटेरियल: ${submitted.material} | ${submitted.gauge}\n" +
                            "नाम: ${submitted.customerName} (${submitted.customerPhone})\n" +
                            (if (submitted.address.isNotBlank()) "पता: ${submitted.address}\n" else "") +
                            (if (submitted.notes.isNotBlank()) "नोट: ${submitted.notes}" else "")
                        if (submitted.photoUri != null) {
                            ShopIntents.sharePhotoWithText(context, submitted.photoUri, msg)
                        } else {
                            ShopIntents.openWhatsApp(context, msg)
                        }
                        viewModel.dismissSubmittedOrderDialog()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen),
                    modifier = Modifier.testTag("post_submit_whatsapp_button"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.sendOnWhatsApp)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissSubmittedOrderDialog() }) {
                    Text(strings.close)
                }
            },
        )
    }

    // Account & Shop Info Dialog (strictly Customer-only: NO Owner toggle!)
    if (showAccountDialog) {
        var editPhone by remember(userProfile) { mutableStateOf(userProfile?.phone ?: "") }
        var editAddress by remember(userProfile) { mutableStateOf(userProfile?.address ?: "") }

        AlertDialog(
            onDismissRequest = { showAccountDialog = false },
            title = { Text(strings.accountTitle) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Shop info card
                    Surface(
                        color = SteelSlate,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = strings.shopName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                            )
                            Text(
                                text = "${strings.ownerName} • ${ShopInfo.OWNER_PHONE}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFFFCBA3),
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Schedule,
                                    contentDescription = null,
                                    tint = Color(0xFFD9E3EE),
                                    modifier = Modifier.size(15.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "${strings.hoursTitle}: ${strings.hoursValue}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFD9E3EE),
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = { ShopIntents.dialPhone(context) },
                                    border = BorderStroke(1.dp, Color(0x66FFFFFF)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("dialog_call_owner"),
                                ) {
                                    Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(strings.callNow, maxLines = 1)
                                }
                                Button(
                                    onClick = {
                                        ShopIntents.openWhatsApp(
                                            context,
                                            "नमस्ते ${ShopInfo.OWNER_NAME_HI}, मुझे शिवम वेल्डिंग वर्क्स से संपर्क करना है।",
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen),
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("dialog_whatsapp_owner"),
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(strings.whatsapp, maxLines = 1)
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Signed-in Customer Profile
                    Text(
                        text = strings.profileDetailsTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    if (!viewModel.userDisplayName.isNullOrBlank()) {
                        Text(viewModel.userDisplayName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    }
                    if (!viewModel.userEmail.isNullOrBlank()) {
                        Text(viewModel.userEmail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    OutlinedTextField(
                        value = editPhone,
                        onValueChange = { editPhone = it.filter(Char::isDigit).take(15) },
                        label = { Text(strings.customerPhone) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("profile_phone_input"),
                    )
                    OutlinedTextField(
                        value = editAddress,
                        onValueChange = { editAddress = it.take(300) },
                        label = { Text(strings.siteAddress) },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth().testTag("profile_address_input"),
                    )
                    Button(
                        onClick = {
                            viewModel.saveUserProfile(
                                displayName = userProfile?.displayName ?: viewModel.userDisplayName ?: "Customer",
                                phone = editPhone,
                                address = editAddress,
                                onDone = { showAccountDialog = false },
                            )
                        },
                        enabled = !isSubmitting,
                        colors = ButtonDefaults.buttonColors(containerColor = ForgeAmber),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("profile_save_button"),
                    ) {
                        Text(strings.save)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { viewModel.toggleLanguage() },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("dialog_language_toggle"),
                        ) {
                            Icon(Icons.Default.Language, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.langToggleLabel)
                        }
                        OutlinedButton(
                            onClick = {
                                showAccountDialog = false
                                performSignOut(credentialManager, scope, onSignedOut)
                            },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("sign_out_button"),
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.Logout,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.signOut, color = MaterialTheme.colorScheme.error, maxLines = 1)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAccountDialog = false }) {
                    Text(strings.close)
                }
            },
        )
    }
}
