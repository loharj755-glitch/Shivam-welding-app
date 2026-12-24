package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.AddBox
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Hardware
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.ViewCarousel
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.ui.customer.ShopInfoScreen
import com.example.ui.owner.OwnerDashboardScreen
import com.example.ui.owner.OwnerDesignsScreen
import com.example.ui.theme.ForgeAmber
import com.example.ui.theme.ForgeAmberContainer
import com.example.ui.theme.SteelSlate

private const val TAB_CUST_DESIGNS = "cust_designs"
private const val TAB_CUST_ORDER = "cust_order"
private const val TAB_CUST_MY_ORDERS = "cust_my_orders"
private const val TAB_CUST_SHOP = "cust_shop"

private const val TAB_OWNER_ORDERS = "owner_orders"
private const val TAB_OWNER_DESIGNS = "owner_designs"
private const val TAB_OWNER_SHOP = "owner_shop"

private data class NavTabItem(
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
    val appMode by viewModel.appMode.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val ownerOrderFilter by viewModel.ownerOrderFilter.collectAsStateWithLifecycle()
    val preselectedDesign by viewModel.preselectedDesign.collectAsStateWithLifecycle()
    val editingOrder by viewModel.editingOrder.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()
    val photoUris by viewModel.orderPhotoUris.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val designsState by viewModel.designsState.collectAsStateWithLifecycle()
    val customerOrdersState by viewModel.customerOrdersState.collectAsStateWithLifecycle()
    val ownerOrdersState by viewModel.ownerOrdersState.collectAsStateWithLifecycle()

    val strings = remember(language) { AppStrings(language) }

    var customerTab by remember { mutableStateOf(TAB_CUST_DESIGNS) }
    var ownerTab by remember { mutableStateOf(TAB_OWNER_ORDERS) }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val pendingOwnerCount = remember(ownerOrdersState) {
        when (val st = ownerOrdersState) {
            is UiState.Success -> st.data.count { it.statusEnum == OrderStatus.PENDING }
            else -> 0
        }
    }

    val customerTabs = remember(strings) {
        listOf(
            NavTabItem(TAB_CUST_DESIGNS, strings.navDesigns, Icons.Filled.ViewCarousel, Icons.Outlined.ViewCarousel),
            NavTabItem(TAB_CUST_ORDER, strings.navOrder, Icons.Filled.AddBox, Icons.Outlined.AddBox),
            NavTabItem(TAB_CUST_MY_ORDERS, strings.navMyOrders, Icons.AutoMirrored.Filled.ReceiptLong, Icons.AutoMirrored.Outlined.ReceiptLong),
            NavTabItem(TAB_CUST_SHOP, strings.navShop, Icons.Filled.Storefront, Icons.Outlined.Storefront),
        )
    }

    val ownerTabs = remember(strings, pendingOwnerCount) {
        listOf(
            NavTabItem(TAB_OWNER_ORDERS, strings.navDashboard, Icons.Filled.Dashboard, Icons.Outlined.Dashboard, pendingOwnerCount),
            NavTabItem(TAB_OWNER_DESIGNS, strings.navCatalog, Icons.Filled.Inventory2, Icons.Outlined.Inventory2),
            NavTabItem(TAB_OWNER_SHOP, strings.navShop, Icons.Filled.Storefront, Icons.Outlined.Storefront),
        )
    }

    val activeTabs = if (appMode == AppMode.OWNER && isAdmin) ownerTabs else customerTabs
    val activeRoute = if (appMode == AppMode.OWNER && isAdmin) ownerTab else customerTab
    val homeRoute = if (appMode == AppMode.OWNER && isAdmin) TAB_OWNER_ORDERS else TAB_CUST_DESIGNS

    BackHandler(enabled = activeRoute != homeRoute) {
        if (appMode == AppMode.OWNER && isAdmin) {
            ownerTab = TAB_OWNER_ORDERS
        } else {
            customerTab = TAB_CUST_DESIGNS
        }
    }

    val customerDesigns = remember(designsState) { viewModel.effectiveCustomerDesigns() }
    val ownerDesigns = remember(designsState) { viewModel.effectiveOwnerDesigns() }
    val hasLiveDesigns = remember(designsState) { viewModel.hasLiveDesigns() }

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
                            Surface(
                                color = ForgeAmber,
                                shape = CircleShape,
                                modifier = Modifier.size(34.dp),
                            ) {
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
                                    text = strings.shopName,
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
                        if (isAdmin) {
                            Surface(
                                color = if (appMode == AppMode.OWNER) ForgeAmber else Color(0x33FFFFFF),
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, Color(0x55FFFFFF)),
                                modifier = Modifier
                                    .padding(end = 6.dp)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(50))
                                    .clickable {
                                        viewModel.setAppMode(
                                            if (appMode == AppMode.OWNER) AppMode.CUSTOMER else AppMode.OWNER
                                        )
                                    }
                                    .testTag("role_switch_button"),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                ) {
                                    Text(
                                        text = if (appMode == AppMode.OWNER) strings.modeOwner else strings.modeCustomer,
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                        Surface(
                            color = Color(0x28FFFFFF),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .padding(end = 8.dp)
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
                    },
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 4.dp,
                    ) {
                        activeTabs.forEach { tab ->
                            val selected = activeRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    if (appMode == AppMode.OWNER && isAdmin) ownerTab = tab.route
                                    else customerTab = tab.route
                                },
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
                                label = {
                                    Text(
                                        text = tab.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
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
                        activeTabs.forEach { tab ->
                            val selected = activeRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    if (appMode == AppMode.OWNER && isAdmin) ownerTab = tab.route
                                    else customerTab = tab.route
                                },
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
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    if (appMode == AppMode.OWNER && isAdmin) {
                        when (ownerTab) {
                            TAB_OWNER_ORDERS -> OwnerDashboardScreen(
                                ordersState = ownerOrdersState,
                                filter = ownerOrderFilter,
                                language = language,
                                isSubmitting = isSubmitting,
                                onSelectFilter = viewModel::setOwnerOrderFilter,
                                onUpdateOrder = viewModel::updateOrderByOwner,
                                onCreateWalkInOrder = viewModel::submitWalkInOrderByOwner,
                                onDeleteOrder = viewModel::deleteOrder,
                            )
                            TAB_OWNER_DESIGNS -> OwnerDesignsScreen(
                                designs = ownerDesigns,
                                hasLiveDesigns = hasLiveDesigns,
                                language = language,
                                isSubmitting = isSubmitting,
                                onSeedStarterDesigns = viewModel::seedStarterDesigns,
                                onSaveDesign = viewModel::saveDesign,
                                onToggleStatus = viewModel::toggleDesignStatus,
                                onDeleteDesign = viewModel::deleteDesign,
                            )
                            else -> ShopInfoScreen(
                                language = language,
                                userDisplayName = viewModel.userDisplayName,
                                userEmail = viewModel.userEmail,
                                isAdmin = isAdmin,
                                onToggleLanguage = viewModel::toggleLanguage,
                                onOpenOwnerMode = { viewModel.setAppMode(AppMode.OWNER) },
                                onSignOut = {
                                    performSignOut(credentialManager, scope, onSignedOut)
                                },
                            )
                        }
                    } else {
                        when (customerTab) {
                            TAB_CUST_DESIGNS -> CustomerHomeScreen(
                                designs = customerDesigns,
                                selectedCategory = selectedCategory,
                                language = language,
                                onSelectCategory = viewModel::selectCategory,
                                onOrderDesign = { design ->
                                    viewModel.prepareOrderFromDesign(design)
                                    customerTab = TAB_CUST_ORDER
                                },
                                onStartCustomOrder = {
                                    viewModel.clearPreselectedDesign()
                                    viewModel.clearEditingOrder()
                                    customerTab = TAB_CUST_ORDER
                                },
                            )
                            TAB_CUST_ORDER -> NewOrderScreen(
                                language = language,
                                userProfile = userProfile,
                                defaultUserName = viewModel.userDisplayName,
                                preselectedDesign = preselectedDesign,
                                editingOrder = editingOrder,
                                isSubmitting = isSubmitting,
                                onCancelEdit = {
                                    viewModel.clearEditingOrder()
                                    customerTab = TAB_CUST_MY_ORDERS
                                },
                                onSubmitOrder = { name, phone, addr, cat, dId, dTitle, imgKey, wFt, wIn, hFt, hIn, qty, mat, gauge, notes, uri ->
                                    viewModel.submitCustomerOrder(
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
                                        photoUri = uri,
                                        onSuccess = {
                                            customerTab = TAB_CUST_MY_ORDERS
                                        },
                                    )
                                },
                            )
                            TAB_CUST_MY_ORDERS -> CustomerOrdersScreen(
                                ordersState = customerOrdersState,
                                photoUris = photoUris,
                                language = language,
                                onCreateOrderClick = {
                                    viewModel.clearEditingOrder()
                                    customerTab = TAB_CUST_ORDER
                                },
                                onEditOrder = { ord ->
                                    viewModel.startEditingOrder(ord)
                                    customerTab = TAB_CUST_ORDER
                                },
                                onCancelOrder = viewModel::cancelOrder,
                            )
                            else -> ShopInfoScreen(
                                language = language,
                                userDisplayName = viewModel.userDisplayName,
                                userEmail = viewModel.userEmail,
                                isAdmin = isAdmin,
                                onToggleLanguage = viewModel::toggleLanguage,
                                onOpenOwnerMode = {
                                    viewModel.setAppMode(AppMode.OWNER)
                                    ownerTab = TAB_OWNER_ORDERS
                                },
                                onSignOut = {
                                    performSignOut(credentialManager, scope, onSignedOut)
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}
