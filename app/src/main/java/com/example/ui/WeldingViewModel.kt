package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppLanguage
import com.example.data.DesignItem
import com.example.data.DesignStatus
import com.example.data.LedgerEntry
import com.example.data.LedgerEntryType
import com.example.data.LedgerPartyType
import com.example.data.MaterialGroup
import com.example.data.OrderStatus
import com.example.data.PreferencesRepository
import com.example.data.RateUnit
import com.example.data.ShopInfo
import com.example.data.ShopRateItem
import com.example.data.StarterCatalog
import com.example.data.StockCategory
import com.example.data.StockItem
import com.example.data.StockUnit
import com.example.data.UserProfile
import com.example.data.WeldingCategory
import com.example.data.WeldingOrder
import com.example.data.WeldingRepository
import com.example.data.WorkerEntry
import com.example.data.WorkerEntryType
import com.example.data.WorkerProfile
import com.example.data.WorkerRole
import com.example.data.dateIsoToday
import com.example.data.monthKeyToday
import com.example.data.shiftMonthKey
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class OwnerOrderFilter {
    PENDING,
    ACTIVE,
    READY,
    ALL,
}

data class PreselectedOrderDesign(
    val designId: String = "",
    val title: String = "",
    val category: WeldingCategory = WeldingCategory.SHUTTER,
    val material: String = "Galvanized Iron (GI)",
    val gauge: String = "18 Gauge (Standard)",
    val ratePerSqFt: Long = 165L,
    val imageKey: String = "rolling_shutter",
)

@OptIn(ExperimentalCoroutinesApi::class)
class WeldingViewModel(
    private val repository: WeldingRepository,
    private val prefsRepository: PreferencesRepository,
    val currentUserId: String,
    val userEmail: String?,
    val userDisplayName: String?,
    isVerifiedOwnerEmail: Boolean,
) : ViewModel() {

    private val _isAdmin = MutableStateFlow(isVerifiedOwnerEmail)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _adminCheckDone = MutableStateFlow(isVerifiedOwnerEmail)
    val adminCheckDone: StateFlow<Boolean> = _adminCheckDone.asStateFlow()

    val language: StateFlow<AppLanguage> = prefsRepository.languageFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = AppLanguage.HI,
        )

    private val _ownerOrderFilter = MutableStateFlow(OwnerOrderFilter.PENDING)
    val ownerOrderFilter: StateFlow<OwnerOrderFilter> = _ownerOrderFilter.asStateFlow()

    private val _selectedMonthKey = MutableStateFlow(monthKeyToday())
    val selectedMonthKey: StateFlow<String> = _selectedMonthKey.asStateFlow()

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    val userProfile: StateFlow<UserProfile?> = repository.observeUserProfile(currentUserId)
        .catch { error ->
            if (isPureCancellation(error)) throw error
            Log.w(TAG, "Profile observe failed", unwrapFirestoreError(error) ?: error)
            emit(null)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = null,
        )

    private fun <T> adminGatedListFlow(
        tag: String,
        source: () -> Flow<List<T>>,
    ): StateFlow<UiState<List<T>>> = _isAdmin
        .flatMapLatest { admin ->
            if (!admin) {
                flowOf<UiState<List<T>>>(UiState.Success(emptyList()))
            } else {
                source()
                    .map<List<T>, UiState<List<T>>> { UiState.Success(it) }
                    .catch { error ->
                        val fsErr = unwrapFirestoreError(error)
                        if (fsErr == null && error is CancellationException) throw error
                        val root = fsErr ?: error
                        Log.w(TAG, "Error observing $tag", root)
                        emit(UiState.Error(root.message ?: "Failed to load $tag"))
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading,
        )

    val designsState: StateFlow<UiState<List<DesignItem>>> =
        adminGatedListFlow("designs") { repository.observeAllDesigns(currentUserId) }

    val ratesState: StateFlow<UiState<List<ShopRateItem>>> =
        adminGatedListFlow("rates") { repository.observeRates(currentUserId) }

    val ownerOrdersState: StateFlow<UiState<List<WeldingOrder>>> =
        adminGatedListFlow("orders") { repository.observeAllOrders(currentUserId) }

    val ledgerState: StateFlow<UiState<List<LedgerEntry>>> =
        adminGatedListFlow("ledger") { repository.observeLedgerEntries(currentUserId) }

    val stockState: StateFlow<UiState<List<StockItem>>> =
        adminGatedListFlow("stock") { repository.observeStockItems(currentUserId) }

    val workersState: StateFlow<UiState<List<WorkerProfile>>> =
        adminGatedListFlow("workers") { repository.observeWorkers(currentUserId) }

    val workerEntriesState: StateFlow<UiState<List<WorkerEntry>>> =
        combine(_isAdmin, _selectedMonthKey) { admin, month -> admin to month }
            .flatMapLatest { (admin, month) ->
                if (!admin) {
                    flowOf<UiState<List<WorkerEntry>>>(UiState.Success(emptyList()))
                } else {
                    repository.observeWorkerEntries(currentUserId, month)
                        .map<List<WorkerEntry>, UiState<List<WorkerEntry>>> { UiState.Success(it) }
                        .catch { error ->
                            val fsErr = unwrapFirestoreError(error)
                            if (fsErr == null && error is CancellationException) throw error
                            val root = fsErr ?: error
                            Log.w(TAG, "Error observing worker entries", root)
                            emit(UiState.Error(root.message ?: "Failed to load attendance"))
                        }
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading,
            )

    init {
        viewModelScope.launch {
            val admin = repository.isUserAdmin(currentUserId)
            _isAdmin.value = admin
            _adminCheckDone.value = true
        }
    }

    fun hasLiveDesigns(): Boolean = (designsState.value as? UiState.Success)?.data?.isNotEmpty() == true
    fun hasLiveRates(): Boolean = (ratesState.value as? UiState.Success)?.data?.isNotEmpty() == true
    fun hasLiveStock(): Boolean = (stockState.value as? UiState.Success)?.data?.isNotEmpty() == true

    fun effectiveOwnerDesigns(): List<DesignItem> {
        val st = designsState.value
        return if (st is UiState.Success && st.data.isNotEmpty()) st.data else StarterCatalog.designs
    }

    fun effectiveRates(): List<ShopRateItem> {
        val st = ratesState.value
        return if (st is UiState.Success && st.data.isNotEmpty()) st.data else StarterCatalog.rates
    }

    fun toggleLanguage() {
        viewModelScope.launch {
            val next = if (language.value == AppLanguage.HI) AppLanguage.EN else AppLanguage.HI
            prefsRepository.setLanguage(next)
            val profile = userProfile.value
            if (profile != null) {
                repository.upsertUserProfile(
                    displayName = profile.displayName,
                    phone = profile.phone,
                    address = profile.address,
                    language = next,
                )
            }
        }
    }

    fun setOwnerOrderFilter(filter: OwnerOrderFilter) {
        _ownerOrderFilter.value = filter
    }

    fun shiftWorkerMonth(delta: Int) {
        _selectedMonthKey.value = shiftMonthKey(_selectedMonthKey.value, delta)
    }

    // --- ORDERS ---

    fun submitWalkInOrderByOwner(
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
        materialCost: Long = 0L,
        laborCost: Long = 0L,
        deliveryDate: String = "",
        assignedWorkerId: String = "",
        assignedWorkerName: String = "",
        onSuccess: () -> Unit,
    ) {
        val strings = AppStrings(language.value)
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = repository.createOrder(
                customerName = customerName,
                customerPhone = customerPhone,
                address = address,
                category = category,
                designId = "",
                designTitle = designTitle.ifBlank { category.label(language.value) },
                imageKey = category.defaultImageKey,
                widthFt = widthFt,
                widthIn = widthIn,
                heightFt = heightFt,
                heightIn = heightIn,
                quantity = quantity,
                material = material,
                gauge = gauge,
                customerNotes = notes,
                hasReferencePhoto = false,
                quotedPriceByOwner = quotedPrice,
                advancePaidByOwner = advancePaid,
                estimatedDaysByOwner = estimatedDays,
                initialStatus = status,
                materialCost = materialCost,
                laborCost = laborCost,
                deliveryDate = deliveryDate,
                assignedWorkerId = assignedWorkerId,
                assignedWorkerName = assignedWorkerName,
            )
            _isSubmitting.value = false
            res.onSuccess {
                _snackbarEvents.tryEmit(strings.orderSubmittedSuccess)
                onSuccess()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Failed to create order")
            }
        }
    }

    fun updateOrderByOwner(
        orderId: String,
        status: OrderStatus,
        quotedPrice: Long,
        advancePaid: Long,
        estimatedDays: Long,
        ownerNote: String,
        materialCost: Long = 0L,
        laborCost: Long = 0L,
        deliveryDate: String = "",
        assignedWorkerId: String = "",
        assignedWorkerName: String = "",
        onSuccess: () -> Unit,
    ) {
        val strings = AppStrings(language.value)
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = repository.updateOrderByOwner(
                orderId = orderId,
                status = status,
                quotedPrice = quotedPrice,
                advancePaid = advancePaid,
                estimatedDays = estimatedDays,
                ownerNote = ownerNote,
                materialCost = materialCost,
                laborCost = laborCost,
                deliveryDate = deliveryDate,
                assignedWorkerId = assignedWorkerId,
                assignedWorkerName = assignedWorkerName,
            )
            _isSubmitting.value = false
            res.onSuccess {
                _snackbarEvents.tryEmit(strings.orderUpdatedSuccess)
                onSuccess()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Failed to update order")
            }
        }
    }

    fun deleteOrder(orderId: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val res = repository.deleteOrder(orderId)
            res.onSuccess {
                _snackbarEvents.tryEmit(if (language.value == AppLanguage.HI) "ऑर्डर हटाया गया" else "Order deleted")
                onDone()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Failed to delete order")
            }
        }
    }

    // --- DESIGNS ---

    fun saveDesign(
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
        onSuccess: () -> Unit,
    ) {
        val strings = AppStrings(language.value)
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = repository.saveDesign(
                designId = designId,
                title = title,
                titleHi = titleHi,
                category = category,
                description = description,
                material = material,
                gauge = gauge,
                ratePerSqFt = ratePerSqFt,
                rateUnit = rateUnit,
                materialGroup = materialGroup,
                imageKey = imageKey,
                photoBase64 = photoBase64,
                status = status,
            )
            _isSubmitting.value = false
            res.onSuccess {
                _snackbarEvents.tryEmit(strings.designSavedSuccess)
                onSuccess()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Failed to save design")
            }
        }
    }

    fun toggleDesignStatus(design: DesignItem) {
        viewModelScope.launch {
            repository.toggleDesignStatus(design).onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Failed to update visibility")
            }
        }
    }

    fun deleteDesign(designId: String) {
        viewModelScope.launch {
            repository.deleteDesign(designId).onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Failed to delete design")
            }
        }
    }

    fun seedStarterDesigns() {
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = repository.seedStarterDesigns()
            _isSubmitting.value = false
            res.onSuccess { count ->
                val msg = if (count > 0) {
                    if (language.value == AppLanguage.HI) "$count डिज़ाइन कैटलॉग में सेव हुए" else "Saved $count starter designs"
                } else {
                    if (language.value == AppLanguage.HI) "कैटलॉग पहले से तैयार है" else "Catalog already populated"
                }
                _snackbarEvents.tryEmit(msg)
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Failed to load starter designs")
            }
        }
    }

    // --- RATES ---

    fun saveRateItem(
        rateId: String?,
        nameEn: String,
        nameHi: String,
        category: WeldingCategory,
        materialGroup: MaterialGroup,
        spec: String,
        unit: RateUnit,
        rate: Long,
        sortOrder: Long,
        onSuccess: () -> Unit,
    ) {
        val strings = AppStrings(language.value)
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = repository.saveRateItem(rateId, nameEn, nameHi, category, materialGroup, spec, unit, rate, sortOrder)
            _isSubmitting.value = false
            res.onSuccess {
                _snackbarEvents.tryEmit(strings.rateSavedSuccess)
                onSuccess()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Failed to save rate")
            }
        }
    }

    fun deleteRateItem(rateId: String) {
        viewModelScope.launch {
            repository.deleteRateItem(rateId).onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Failed to delete rate")
            }
        }
    }

    fun seedStarterRates() {
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = repository.seedStarterRates()
            _isSubmitting.value = false
            res.onSuccess { count ->
                val msg = if (count > 0) {
                    if (language.value == AppLanguage.HI) "$count भाव रेट कार्ड में सेव हुए" else "Saved $count starter rates"
                } else {
                    if (language.value == AppLanguage.HI) "रेट कार्ड पहले से तैयार है" else "Rate card already populated"
                }
                _snackbarEvents.tryEmit(msg)
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Failed to load starter rates")
            }
        }
    }

    // --- KHATA-BAHI / LEDGER ---

    fun saveLedgerEntry(
        entryId: String?,
        partyName: String,
        partyPhone: String,
        partyType: LedgerPartyType,
        entryType: LedgerEntryType,
        amount: Long,
        note: String,
        linkedOrderId: String = "",
        dateIso: String = dateIsoToday(),
        onSuccess: () -> Unit,
    ) {
        val strings = AppStrings(language.value)
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = repository.saveLedgerEntry(entryId, partyName, partyPhone, partyType, entryType, amount, note, linkedOrderId, dateIso)
            _isSubmitting.value = false
            res.onSuccess {
                _snackbarEvents.tryEmit(strings.ledgerSavedSuccess)
                onSuccess()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Failed to save entry")
            }
        }
    }

    fun deleteLedgerEntry(entryId: String) {
        viewModelScope.launch {
            repository.deleteLedgerEntry(entryId).onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Failed to delete entry")
            }
        }
    }

    // --- STOCK INVENTORY ---

    fun saveStockItem(
        itemId: String?,
        nameEn: String,
        nameHi: String,
        category: StockCategory,
        unit: StockUnit,
        quantity: Long,
        minQuantity: Long,
        lastRate: Long,
        supplierNote: String,
        onSuccess: () -> Unit,
    ) {
        val strings = AppStrings(language.value)
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = repository.saveStockItem(itemId, nameEn, nameHi, category, unit, quantity, minQuantity, lastRate, supplierNote)
            _isSubmitting.value = false
            res.onSuccess {
                _snackbarEvents.tryEmit(strings.stockSavedSuccess)
                onSuccess()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Failed to save stock item")
            }
        }
    }

    fun adjustStock(item: StockItem, delta: Long) {
        viewModelScope.launch {
            val next = (item.quantity + delta).coerceAtLeast(0L)
            repository.adjustStockQuantity(item.id, next).onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Failed to update stock")
            }
        }
    }

    fun deleteStockItem(itemId: String) {
        viewModelScope.launch {
            repository.deleteStockItem(itemId).onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Failed to delete stock item")
            }
        }
    }

    fun seedStarterStock() {
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = repository.seedStarterStock()
            _isSubmitting.value = false
            res.onSuccess { count ->
                val msg = if (count > 0) {
                    if (language.value == AppLanguage.HI) "$count स्टॉक आइटम सेव हुए" else "Saved $count starter stock items"
                } else {
                    if (language.value == AppLanguage.HI) "स्टॉक लिस्ट पहले से तैयार है" else "Stock already populated"
                }
                _snackbarEvents.tryEmit(msg)
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Failed to load starter stock")
            }
        }
    }

    // --- WORKERS ---

    fun saveWorker(
        workerId: String?,
        name: String,
        phone: String,
        role: WorkerRole,
        dailyWage: Long,
        email: String,
        active: Boolean,
        onSuccess: () -> Unit,
    ) {
        val strings = AppStrings(language.value)
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = repository.saveWorker(workerId, name, phone, role, dailyWage, email, active)
            _isSubmitting.value = false
            res.onSuccess {
                _snackbarEvents.tryEmit(strings.workerSavedSuccess)
                onSuccess()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Failed to save worker")
            }
        }
    }

    fun deleteWorker(workerId: String) {
        viewModelScope.launch {
            repository.deleteWorker(workerId).onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Failed to delete worker")
            }
        }
    }

    fun markAttendance(worker: WorkerProfile, dateIso: String, entryType: WorkerEntryType) {
        viewModelScope.launch {
            repository.markWorkerAttendance(worker, dateIso, entryType).onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Failed to mark attendance")
            }
        }
    }

    fun addWorkerMoneyEntry(
        worker: WorkerProfile,
        entryType: WorkerEntryType,
        amount: Long,
        note: String,
        dateIso: String = dateIsoToday(),
        onSuccess: () -> Unit,
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = repository.addWorkerMoneyEntry(worker, entryType, amount, note, dateIso)
            _isSubmitting.value = false
            res.onSuccess {
                _snackbarEvents.tryEmit(if (language.value == AppLanguage.HI) "एंट्री सेव हो गई" else "Entry saved")
                onSuccess()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Failed to save entry")
            }
        }
    }

    fun deleteWorkerEntry(entryId: String) {
        viewModelScope.launch {
            repository.deleteWorkerEntry(entryId).onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Failed to delete entry")
            }
        }
    }

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    private fun isPureCancellation(error: Throwable): Boolean =
        unwrapFirestoreError(error) == null && error is CancellationException

    private companion object {
        const val TAG = "WeldingVM"
    }
}
