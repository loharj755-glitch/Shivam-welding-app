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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Hardware
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.ViewCarousel
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.OrderStatus
import com.example.data.ShopInfo
import com.example.ui.owner.OwnerDashboardScreen
import com.example.ui.owner.OwnerDesignsScreen
import com.example.ui.owner.OwnerLedgerScreen
import com.example.ui.owner.OwnerRatesScreen
import com.example.ui.owner.OwnerStockScreen
import com.example.ui.owner.OwnerWorkersScreen
import com.example.ui.theme.ForgeAmber
import com.example.ui.theme.ForgeAmberContainer
import com.example.ui.theme.SteelSlate
import com.example.ui.theme.WhatsAppGreen

private const val TAB_ORDERS = "owner_orders"
private const val TAB_CATALOG = "owner_designs"
private const val TAB_KHATA = "owner_khata"
private const val TAB_STOCK = "owner_stock"
private const val TAB_WORKERS = "owner_workers"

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
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val adminCheckDone by viewModel.adminCheckDone.collectAsStateWithLifecycle()
    val ownerOrderFilter by viewModel.ownerOrderFilter.collectAsStateWithLifecycle()
    val selectedMonthKey by viewModel.selectedMonthKey.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()
    val designsState by viewModel.designsState.collectAsStateWithLifecycle()
    val ratesState by viewModel.ratesState.collectAsStateWithLifecycle()
    val ownerOrdersState by viewModel.ownerOrdersState.collectAsStateWithLifecycle()
    val ledgerState by viewModel.ledgerState.collectAsStateWithLifecycle()
    val stockState by viewModel.stockState.collectAsStateWithLifecycle()
    val workersState by viewModel.workersState.collectAsStateWithLifecycle()
    val workerEntriesState by viewModel.workerEntriesState.collectAsStateWithLifecycle()

    val strings = remember(language) { AppStrings(language) }

    var currentTab by remember { mutableStateOf(TAB_ORDERS) }
    var showRatesScreen by remember { mutableStateOf(false) }
    var showAccountDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Strict Owner-only lock: wait for admin check, block any non-owner Gmail completely!
    if (!adminCheckDone) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(SteelSlate),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(color = ForgeAmber)
        }
        return
    }

    if (!isAdmin) {
        AccessRestrictedScreen(
            strings = strings,
            signedInEmail = viewModel.userEmail,
            onToggleLanguage = viewModel::toggleLanguage,
            onSignOut = { performSignOut(credentialManager, scope, onSignedOut) },
        )
        return
    }

    val pendingOwnerCount = remember(ownerOrdersState) {
        (ownerOrdersState as? UiState.Success)?.data?.count { it.statusEnum == OrderStatus.PENDING } ?: 0
    }
    val lowStockCount = remember(stockState) {
        (stockState as? UiState.Success)?.data?.count { it.isLowStock } ?: 0
    }

    val ownerTabs = remember(strings, pendingOwnerCount, lowStockCount) {
        listOf(
            NavTabItem(TAB_ORDERS, strings.navDashboard, Icons.Filled.Dashboard, Icons.Outlined.Dashboard, pendingOwnerCount),
            NavTabItem(TAB_CATALOG, strings.navCatalog, Icons.Filled.ViewCarousel, Icons.Outlined.ViewCarousel),
            NavTabItem(TAB_KHATA, strings.navKhata, Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
            NavTabItem(TAB_STOCK, strings.navStock, Icons.Filled.Inventory2, Icons.Outlined.Inventory2, lowStockCount),
            NavTabItem(TAB_WORKERS, strings.navWorkers, Icons.Filled.Groups, Icons.Outlined.Groups),
        )
    }

    BackHandler(enabled = !showRatesScreen && currentTab != TAB_ORDERS) {
        currentTab = TAB_ORDERS
    }

    val ownerDesigns = remember(designsState) { viewModel.effectiveOwnerDesigns() }
    val hasLiveDesigns = remember(designsState) { viewModel.hasLiveDesigns() }
    val liveRates = remember(ratesState) { viewModel.effectiveRates() }
    val hasLiveRates = remember(ratesState) { viewModel.hasLiveRates() }
    val workersList = remember(workersState) { (workersState as? UiState.Success)?.data ?: emptyList() }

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
                                    text = strings.ownerAppTitle,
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
                            color = if (showRatesScreen) ForgeAmber else Color(0x33FFFFFF),
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, Color(0x55FFFFFF)),
                            modifier = Modifier
                                .padding(end = 4.dp)
                                .height(48.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable { showRatesScreen = !showRatesScreen }
                                .testTag("topbar_rates_button"),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp),
                            ) {
                                Icon(Icons.Default.CurrencyRupee, contentDescription = strings.navRates, tint = Color.White, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(2.dp))
                                Text(strings.navRates, color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                        Surface(
                            color = Color(0x28FFFFFF),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .padding(end = 2.dp)
                                .height(48.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable { viewModel.toggleLanguage() }
                                .testTag("topbar_language_toggle"),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                Text(strings.langToggleLabel, color = Color.White, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                        IconButton(onClick = { showAccountDialog = true }, modifier = Modifier.testTag("topbar_account_button")) {
                            Icon(Icons.Default.Person, contentDescription = strings.accountTitle, tint = Color.White)
                        }
                    },
                )
            },
            bottomBar = {
                if (!useRail && !showRatesScreen) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 4.dp) {
                        ownerTabs.forEach { tab ->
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
            Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                if (useRail && !showRatesScreen) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxHeight()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        ownerTabs.forEach { tab ->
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
                                        Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, contentDescription = tab.label)
                                    }
                                },
                                label = { Text(tab.label, maxLines = 1) },
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    if (showRatesScreen) {
                        OwnerRatesScreen(
                            rates = liveRates,
                            hasLiveRates = hasLiveRates,
                            language = language,
                            isSubmitting = isSubmitting,
                            onBack = { showRatesScreen = false },
                            onSeedStarterRates = viewModel::seedStarterRates,
                            onSaveRate = viewModel::saveRateItem,
                            onDeleteRate = viewModel::deleteRateItem,
                        )
                    } else {
                        when (currentTab) {
                            TAB_ORDERS -> OwnerDashboardScreen(
                                ordersState = ownerOrdersState,
                                workers = workersList,
                                filter = ownerOrderFilter,
                                language = language,
                                isSubmitting = isSubmitting,
                                onSelectFilter = viewModel::setOwnerOrderFilter,
                                onUpdateOrder = viewModel::updateOrderByOwner,
                                onCreateWalkInOrder = viewModel::submitWalkInOrderByOwner,
                                onDeleteOrder = viewModel::deleteOrder,
                            )
                            TAB_CATALOG -> OwnerDesignsScreen(
                                designs = ownerDesigns,
                                hasLiveDesigns = hasLiveDesigns,
                                language = language,
                                isSubmitting = isSubmitting,
                                onSeedStarterDesigns = viewModel::seedStarterDesigns,
                                onSaveDesign = viewModel::saveDesign,
                                onToggleStatus = viewModel::toggleDesignStatus,
                                onDeleteDesign = viewModel::deleteDesign,
                            )
                            TAB_KHATA -> OwnerLedgerScreen(
                                ledgerState = ledgerState,
                                ordersState = ownerOrdersState,
                                language = language,
                                isSubmitting = isSubmitting,
                                onSaveEntry = viewModel::saveLedgerEntry,
                                onDeleteEntry = viewModel::deleteLedgerEntry,
                            )
                            TAB_STOCK -> OwnerStockScreen(
                                stockState = stockState,
                                language = language,
                                isSubmitting = isSubmitting,
                                onSeedStarterStock = viewModel::seedStarterStock,
                                onAdjustStock = viewModel::adjustStock,
                                onSaveStock = viewModel::saveStockItem,
                                onDeleteStock = viewModel::deleteStockItem,
                            )
                            TAB_WORKERS -> OwnerWorkersScreen(
                                workersState = workersState,
                                entriesState = workerEntriesState,
                                ordersState = ownerOrdersState,
                                selectedMonthKey = selectedMonthKey,
                                language = language,
                                isSubmitting = isSubmitting,
                                onShiftMonth = viewModel::shiftWorkerMonth,
                                onSaveWorker = viewModel::saveWorker,
                                onDeleteWorker = viewModel::deleteWorker,
                                onMarkAttendance = viewModel::markAttendance,
                                onAddMoneyEntry = { worker, type, amt, note, onDone ->
                                    viewModel.addWorkerMoneyEntry(worker, type, amt, note, onSuccess = onDone)
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAccountDialog) {
        AlertDialog(
            onDismissRequest = { showAccountDialog = false },
            title = { Text(strings.accountTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(strings.shopName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("${strings.ownerName} • ${ShopInfo.OWNER_PHONE}", style = MaterialTheme.typography.bodyMedium)
                    if (!viewModel.userEmail.isNullOrBlank()) {
                        Text(viewModel.userEmail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    OutlinedButton(
                        onClick = {
                            showAccountDialog = false
                            showRatesScreen = true
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        Icon(Icons.Default.CurrencyRupee, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.rateCardTitle)
                    }
                    OutlinedButton(
                        onClick = {
                            showAccountDialog = false
                            performSignOut(credentialManager, scope, onSignedOut)
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sign_out_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.signOut, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAccountDialog = false }) { Text("OK") }
            },
        )
    }
}

@Composable
private fun AccessRestrictedScreen(
    strings: AppStrings,
    signedInEmail: String?,
    onToggleLanguage: () -> Unit,
    onSignOut: () -> Unit,
) {
    val context = LocalContext.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SteelSlate)
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth().widthIn(max = 460.dp),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(color = MaterialTheme.colorScheme.errorContainer, shape = CircleShape, modifier = Modifier.size(64.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(32.dp))
                    }
                }
                Text(strings.accessRestrictedTitle, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                Text(strings.accessRestrictedDesc, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                if (!signedInEmail.isNullOrBlank()) {
                    Text(signedInEmail, style = MaterialTheme.typography.labelMedium, color = ForgeAmber)
                }
                Button(
                    onClick = onSignOut,
                    colors = ButtonDefaults.buttonColors(containerColor = ForgeAmber),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("restricted_sign_out_button"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.signOut)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { ShopIntents.dialPhone(context, ShopInfo.OWNER_PHONE) },
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.callNow)
                    }
                    Button(
                        onClick = { ShopIntents.openWhatsApp(context, ShopInfo.OWNER_PHONE_WA, "नमस्ते ${ShopInfo.OWNER_NAME_HI}") },
                        colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen),
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.whatsapp)
                    }
                }
                TextButton(onClick = onToggleLanguage) { Text(strings.langToggleLabel) }
            }
        }
    }
}
