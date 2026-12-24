package com.example.ui

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppLanguage
import com.example.data.DesignItem
import com.example.data.MaterialGroup
import com.example.data.PagedResult
import com.example.data.PreferencesRepository
import com.example.data.RateUnit
import com.example.data.ShopRateItem
import com.example.data.UserProfile
import com.example.data.WeldingCategory
import com.example.data.WeldingOrder
import com.example.data.WeldingRepository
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface ProfileState {
    data object Loading : ProfileState
    data class Loaded(val profile: UserProfile?) : ProfileState
}

data class PreselectedOrderDesign(
    val designId: String = "",
    val title: String = "",
    val category: WeldingCategory = WeldingCategory.SHUTTER,
    val material: String = "Galvanized Iron (GI)",
    val gauge: String = "18 Gauge (Standard)",
    val ratePerUnit: Long = 175L,
    val rateUnit: RateUnit = RateUnit.SQFT,
    val imageKey: String = "rolling_shutter",
    val photoBase64: String = "",
)

data class SubmittedOrderEvent(
    val orderId: String,
    val designTitle: String,
    val sizeSummary: String,
    val material: String,
    val gauge: String,
    val customerName: String,
    val customerPhone: String,
    val address: String,
    val notes: String,
    val photoUri: Uri?,
)

@OptIn(ExperimentalCoroutinesApi::class)
class WeldingViewModel(
    private val repository: WeldingRepository,
    private val prefsRepository: PreferencesRepository,
    val currentUserId: String,
    val userEmail: String?,
    val userDisplayName: String?,
) : ViewModel() {

    val language: StateFlow<AppLanguage> = prefsRepository.languageFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = AppLanguage.HI,
        )

    private val _selectedMaterialGroup = MutableStateFlow<MaterialGroup?>(null)
    val selectedMaterialGroup: StateFlow<MaterialGroup?> = _selectedMaterialGroup.asStateFlow()

    private val _selectedCategory = MutableStateFlow<WeldingCategory?>(null)
    val selectedCategory: StateFlow<WeldingCategory?> = _selectedCategory.asStateFlow()

    private val _designsPageLimit = MutableStateFlow(WeldingRepository.DESIGNS_PAGE_SIZE)
    private val _isLoadingMoreDesigns = MutableStateFlow(false)
    val isLoadingMoreDesigns: StateFlow<Boolean> = _isLoadingMoreDesigns.asStateFlow()

    private val _ordersPageLimit = MutableStateFlow(WeldingRepository.ORDERS_PAGE_SIZE)
    private val _isLoadingMoreOrders = MutableStateFlow(false)
    val isLoadingMoreOrders: StateFlow<Boolean> = _isLoadingMoreOrders.asStateFlow()

    private val _preselectedDesign = MutableStateFlow<PreselectedOrderDesign?>(null)
    val preselectedDesign: StateFlow<PreselectedOrderDesign?> = _preselectedDesign.asStateFlow()

    private val _editingOrder = MutableStateFlow<WeldingOrder?>(null)
    val editingOrder: StateFlow<WeldingOrder?> = _editingOrder.asStateFlow()

    private val _orderPhotoUris = MutableStateFlow<Map<String, Uri>>(emptyMap())
    val orderPhotoUris: StateFlow<Map<String, Uri>> = _orderPhotoUris.asStateFlow()

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    private val _lastSubmittedOrder = MutableStateFlow<SubmittedOrderEvent?>(null)
    val lastSubmittedOrder: StateFlow<SubmittedOrderEvent?> = _lastSubmittedOrder.asStateFlow()

    val profileState: StateFlow<ProfileState> = repository.observeUserProfile(currentUserId)
        .map<UserProfile?, ProfileState> { ProfileState.Loaded(it) }
        .catch { error ->
            if (isPureCancellation(error)) throw error
            Log.w(TAG, "Profile observe failed", unwrapFirestoreError(error) ?: error)
            emit(ProfileState.Loading)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = ProfileState.Loading,
        )

    val userProfile: StateFlow<UserProfile?> = profileState
        .map { (it as? ProfileState.Loaded)?.profile }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = null,
        )

    private fun <T> observeState(
        tag: String,
        source: () -> Flow<T>,
        onEmission: () -> Unit = {},
    ): StateFlow<UiState<T>> = source()
        .onEach { onEmission() }
        .map<T, UiState<T>> { UiState.Success(it) }
        .catch { error ->
            onEmission()
            val fsErr = unwrapFirestoreError(error)
            if (fsErr == null && error is CancellationException) throw error
            val root = fsErr ?: error
            Log.w(TAG, "Error observing $tag", root)
            emit(UiState.Error(root.message ?: "Failed to load $tag"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading,
        )

    private data class DesignQueryKey(
        val materialGroup: MaterialGroup?,
        val category: WeldingCategory?,
        val limit: Long,
    )

    val designsState: StateFlow<UiState<PagedResult<DesignItem>>> = observeState(
        tag = "designs",
        source = {
            combine(
                _selectedMaterialGroup,
                _selectedCategory,
                _designsPageLimit,
            ) { group, category, limit ->
                DesignQueryKey(group, category, limit)
            }.flatMapLatest { key ->
                repository.observePublishedDesigns(
                    uid = currentUserId,
                    materialGroup = key.materialGroup,
                    category = key.category,
                    limit = key.limit,
                )
            }
        },
        onEmission = { _isLoadingMoreDesigns.value = false },
    )

    val ratesState: StateFlow<UiState<List<ShopRateItem>>> = observeState(
        tag = "rates",
        source = { repository.observeRates(currentUserId) },
    )

    val ordersState: StateFlow<UiState<PagedResult<WeldingOrder>>> = observeState(
        tag = "orders",
        source = {
            _ordersPageLimit.flatMapLatest { limit ->
                repository.observeCustomerOrders(currentUserId, limit = limit)
            }
        },
        onEmission = { _isLoadingMoreOrders.value = false },
    )

    fun loadMoreDesigns() {
        val currentPage = (designsState.value as? UiState.Success)?.data ?: return
        if (!currentPage.hasMore || _isLoadingMoreDesigns.value) return
        _isLoadingMoreDesigns.value = true
        _designsPageLimit.update { it + WeldingRepository.DESIGNS_PAGE_SIZE }
    }

    fun loadMoreOrders() {
        val currentPage = (ordersState.value as? UiState.Success)?.data ?: return
        if (!currentPage.hasMore || _isLoadingMoreOrders.value) return
        _isLoadingMoreOrders.value = true
        _ordersPageLimit.update { it + WeldingRepository.ORDERS_PAGE_SIZE }
    }

    fun toggleLanguage() {
        viewModelScope.launch {
            val next = if (language.value == AppLanguage.HI) AppLanguage.EN else AppLanguage.HI
            prefsRepository.setLanguage(next)
            val loaded = profileState.value as? ProfileState.Loaded
            val profile = loaded?.profile
            if (profile != null) {
                repository.updateUserLanguage(language = next, knownProfile = profile)
            }
        }
    }

    fun saveUserProfile(
        displayName: String,
        phone: String,
        address: String,
        onDone: () -> Unit = {},
    ) {
        val strings = AppStrings(language.value)
        viewModelScope.launch {
            _isSubmitting.value = true
            val currentProfileState = profileState.value
            val isLoaded = currentProfileState is ProfileState.Loaded
            val knownProfile = (currentProfileState as? ProfileState.Loaded)?.profile
            val res = repository.upsertUserProfile(
                displayName = displayName.ifBlank { userDisplayName ?: "Customer" },
                phone = phone,
                address = address,
                language = language.value,
                knownProfile = knownProfile,
                isProfileLoaded = isLoaded,
            )
            _isSubmitting.value = false
            res.onSuccess {
                _snackbarEvents.tryEmit(strings.profileSavedSuccess)
                onDone()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Failed to save profile")
            }
        }
    }

    fun selectMaterialGroup(group: MaterialGroup?) {
        if (_selectedMaterialGroup.value == group) return
        _designsPageLimit.value = WeldingRepository.DESIGNS_PAGE_SIZE
        _isLoadingMoreDesigns.value = false
        _selectedMaterialGroup.value = group
    }

    fun selectCategory(category: WeldingCategory?) {
        if (_selectedCategory.value == category) return
        _designsPageLimit.value = WeldingRepository.DESIGNS_PAGE_SIZE
        _isLoadingMoreDesigns.value = false
        _selectedCategory.value = category
    }

    fun preselectDesignForOrder(design: DesignItem) {
        _editingOrder.value = null
        _preselectedDesign.value = PreselectedOrderDesign(
            designId = design.id,
            title = design.displayTitle(language.value),
            category = design.categoryEnum,
            material = design.material,
            gauge = design.gauge,
            ratePerUnit = design.ratePerSqFt,
            rateUnit = design.rateUnitEnum,
            imageKey = design.imageKey,
            photoBase64 = design.photoBase64,
        )
    }

    fun preselectRateForOrder(rateItem: ShopRateItem) {
        _editingOrder.value = null
        _preselectedDesign.value = PreselectedOrderDesign(
            designId = "",
            title = rateItem.displayName(language.value),
            category = rateItem.categoryEnum,
            material = if (rateItem.materialGroupEnum == MaterialGroup.STEEL) {
                "Stainless Steel 304 (SS)"
            } else {
                "Mild Steel (MS)"
            },
            gauge = rateItem.spec.ifBlank { "18 Gauge (Standard)" },
            ratePerUnit = rateItem.rate,
            rateUnit = rateItem.unitEnum,
            imageKey = rateItem.categoryEnum.defaultImageKey,
        )
    }

    fun clearPreselectedDesign() {
        _preselectedDesign.value = null
    }

    fun startEditingOrder(order: WeldingOrder) {
        _preselectedDesign.value = null
        _editingOrder.value = order
    }

    fun cancelEditingOrder() {
        _editingOrder.value = null
    }

    fun dismissSubmittedOrderDialog() {
        _lastSubmittedOrder.value = null
    }

    fun submitOrUpdateOrder(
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
        onNavigateToOrders: () -> Unit,
    ) {
        val strings = AppStrings(language.value)
        val currentlyEditing = _editingOrder.value
        viewModelScope.launch {
            _isSubmitting.value = true
            if (currentlyEditing != null) {
                val keepPhotoFlag = photoUri != null || currentlyEditing.hasReferencePhoto
                val res = repository.updateOrderMeasurementsByCustomer(
                    orderId = currentlyEditing.id,
                    customerName = customerName,
                    customerPhone = customerPhone,
                    address = address,
                    widthFt = widthFt,
                    widthIn = widthIn,
                    heightFt = heightFt,
                    heightIn = heightIn,
                    quantity = quantity,
                    material = material,
                    gauge = gauge,
                    customerNotes = notes,
                    hasReferencePhoto = keepPhotoFlag,
                )
                _isSubmitting.value = false
                res.onSuccess {
                    if (photoUri != null) {
                        _orderPhotoUris.update { it + (currentlyEditing.id to photoUri) }
                    }
                    _editingOrder.value = null
                    _snackbarEvents.tryEmit(strings.orderUpdatedSuccess)
                    onNavigateToOrders()
                }.onFailure { err ->
                    _snackbarEvents.tryEmit(err.localizedMessage ?: "Failed to update order")
                }
            } else {
                val currentProfileState = profileState.value
                val isLoaded = currentProfileState is ProfileState.Loaded
                val knownProfile = (currentProfileState as? ProfileState.Loaded)?.profile
                val res = repository.createOrderAndSyncProfile(
                    customerName = customerName,
                    customerPhone = customerPhone,
                    address = address,
                    category = category,
                    designId = designId,
                    designTitle = designTitle,
                    imageKey = imageKey,
                    widthFt = widthFt,
                    widthIn = widthIn,
                    heightFt = heightFt,
                    heightIn = heightIn,
                    quantity = quantity,
                    material = material,
                    gauge = gauge,
                    customerNotes = notes,
                    hasReferencePhoto = photoUri != null,
                    rateUnit = rateUnit,
                    language = language.value,
                    knownProfile = knownProfile,
                    isProfileLoaded = isLoaded,
                )
                _isSubmitting.value = false
                res.onSuccess { newOrderId ->
                    if (photoUri != null) {
                        _orderPhotoUris.update { it + (newOrderId to photoUri) }
                    }
                    _preselectedDesign.value = null
                    _lastSubmittedOrder.value = SubmittedOrderEvent(
                        orderId = newOrderId,
                        designTitle = designTitle,
                        sizeSummary = "${widthFt}' ${widthIn}\" × ${heightFt}' ${heightIn}\" × $quantity pcs",
                        material = material,
                        gauge = gauge,
                        customerName = customerName,
                        customerPhone = customerPhone,
                        address = address,
                        notes = notes,
                        photoUri = photoUri,
                    )
                    _snackbarEvents.tryEmit(strings.orderSubmittedSuccess)
                    onNavigateToOrders()
                }.onFailure { err ->
                    _snackbarEvents.tryEmit(err.localizedMessage ?: "Failed to submit order")
                }
            }
        }
    }

    fun cancelOrder(orderId: String) {
        val strings = AppStrings(language.value)
        viewModelScope.launch {
            val res = repository.cancelOrderByCustomer(orderId)
            res.onSuccess {
                _snackbarEvents.tryEmit(strings.orderCancelledSuccess)
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Failed to cancel order")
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
        const val TAG = "CustomerWeldingVM"
    }
}
