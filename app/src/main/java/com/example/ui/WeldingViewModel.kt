package com.example.ui

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppLanguage
import com.example.data.DesignItem
import com.example.data.DesignStatus
import com.example.data.OrderStatus
import com.example.data.PreferencesRepository
import com.example.data.ShopInfo
import com.example.data.StarterCatalog
import com.example.data.UserProfile
import com.example.data.WeldingCategory
import com.example.data.WeldingOrder
import com.example.data.WeldingRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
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

enum class AppMode {
    CUSTOMER,
    OWNER,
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

    private val _appMode = MutableStateFlow(if (isVerifiedOwnerEmail) AppMode.OWNER else AppMode.CUSTOMER)
    val appMode: StateFlow<AppMode> = _appMode.asStateFlow()

    val language: StateFlow<AppLanguage> = prefsRepository.languageFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = AppLanguage.HI,
        )

    private val _selectedCategory = MutableStateFlow<WeldingCategory?>(null)
    val selectedCategory: StateFlow<WeldingCategory?> = _selectedCategory.asStateFlow()

    private val _ownerOrderFilter = MutableStateFlow(OwnerOrderFilter.PENDING)
    val ownerOrderFilter: StateFlow<OwnerOrderFilter> = _ownerOrderFilter.asStateFlow()

    private val _preselectedDesign = MutableStateFlow<PreselectedOrderDesign?>(null)
    val preselectedDesign: StateFlow<PreselectedOrderDesign?> = _preselectedDesign.asStateFlow()

    private val _editingOrder = MutableStateFlow<WeldingOrder?>(null)
    val editingOrder: StateFlow<WeldingOrder?> = _editingOrder.asStateFlow()

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    private val _orderPhotoUris = MutableStateFlow<Map<String, Uri>>(emptyMap())
    val orderPhotoUris: StateFlow<Map<String, Uri>> = _orderPhotoUris.asStateFlow()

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

    val designsState: StateFlow<UiState<List<DesignItem>>> = _isAdmin
        .flatMapLatest { admin ->
            val source = if (admin) {
                repository.observeAllDesigns(currentUserId)
            } else {
                repository.observePublishedDesigns(currentUserId)
            }
            source.map<List<DesignItem>, UiState<List<DesignItem>>> { list ->
                UiState.Success(list)
            }.catch { error ->
                val fsErr = unwrapFirestoreError(error)
                if (fsErr == null && error is CancellationException) throw error
                val root = fsErr ?: error
                Log.w(TAG, "Error observing designs", root)
                emit(UiState.Error(root.message ?: "Failed to load designs"))
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading,
        )

    val customerOrdersState: StateFlow<UiState<List<WeldingOrder>>> = repository
        .observeCustomerOrders(currentUserId)
        .map<List<WeldingOrder>, UiState<List<WeldingOrder>>> { UiState.Success(it) }
        .catch { error ->
            val fsErr = unwrapFirestoreError(error)
            if (fsErr == null && error is CancellationException) throw error
            val root = fsErr ?: error
            Log.w(TAG, "Error observing customer orders", root)
            emit(UiState.Error(root.message ?: "Failed to load orders"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading,
        )

    val ownerOrdersState: StateFlow<UiState<List<WeldingOrder>>> = _isAdmin
        .flatMapLatest { admin ->
            if (!admin) {
                flowOf<UiState<List<WeldingOrder>>>(UiState.Success(emptyList()))
            } else {
                repository.observeAllOrders(currentUserId)
                    .map<List<WeldingOrder>, UiState<List<WeldingOrder>>> { UiState.Success(it) }
                    .catch { error ->
                        val fsErr = unwrapFirestoreError(error)
                        if (fsErr == null && error is CancellationException) throw error
                        val root = fsErr ?: error
                        Log.w(TAG, "Error observing owner orders", root)
                        emit(UiState.Error(root.message ?: "Failed to load shop orders"))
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
            if (admin && !isVerifiedOwnerEmail) {
                _appMode.value = AppMode.OWNER
            }
        }
    }

    fun hasLiveDesigns(): Boolean {
        val st = designsState.value
        return st is UiState.Success && st.data.isNotEmpty()
    }

    fun effectiveCustomerDesigns(): List<DesignItem> {
        val st = designsState.value
        return if (st is UiState.Success && st.data.isNotEmpty()) {
            st.data.filter { it.statusEnum == DesignStatus.PUBLISHED }
        } else {
            StarterCatalog.designs
        }
    }

    fun effectiveOwnerDesigns(): List<DesignItem> {
        val st = designsState.value
        return if (st is UiState.Success && st.data.isNotEmpty()) {
            st.data
        } else {
            StarterCatalog.designs
        }
    }

    fun setAppMode(mode: AppMode) {
        if (mode == AppMode.OWNER && !_isAdmin.value) return
        _appMode.value = mode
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

    fun selectCategory(category: WeldingCategory?) {
        _selectedCategory.value = category
    }

    fun setOwnerOrderFilter(filter: OwnerOrderFilter) {
        _ownerOrderFilter.value = filter
    }

    fun prepareOrderFromDesign(design: DesignItem) {
        _editingOrder.value = null
        _preselectedDesign.value = PreselectedOrderDesign(
            designId = if (design.id.startsWith("starter_")) "" else design.id,
            title = design.displayTitle(language.value),
            category = design.categoryEnum,
            material = design.material,
            gauge = design.gauge,
            ratePerSqFt = design.ratePerSqFt,
            imageKey = design.imageKey,
        )
    }

    fun clearPreselectedDesign() {
        _preselectedDesign.value = null
    }

    fun startEditingOrder(order: WeldingOrder) {
        _editingOrder.value = order
        _preselectedDesign.value = null
    }

    fun clearEditingOrder() {
        _editingOrder.value = null
    }

    fun submitCustomerOrder(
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
        photoUri: Uri?,
        onSuccess: (orderId: String) -> Unit,
    ) {
        val strings = AppStrings(language.value)
        viewModelScope.launch {
            _isSubmitting.value = true
            val editing = _editingOrder.value
            if (editing != null) {
                val res = repository.updateOrderMeasurementsByCustomer(
                    orderId = editing.id,
                    widthFt = widthFt,
                    widthIn = widthIn,
                    heightFt = heightFt,
                    heightIn = heightIn,
                    quantity = quantity,
                    material = material,
                    gauge = gauge,
                    customerNotes = notes,
                    address = address,
                )
                _isSubmitting.value = false
                res.onSuccess {
                    if (photoUri != null) {
                        _orderPhotoUris.value = _orderPhotoUris.value + (editing.id to photoUri)
                    }
                    _editingOrder.value = null
                    _snackbarEvents.tryEmit(strings.orderUpdatedSuccess)
                    onSuccess(editing.id)
                }.onFailure { err ->
                    _snackbarEvents.tryEmit(err.localizedMessage ?: "Failed to update order")
                }
            } else {
                val res = repository.createOrder(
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
                )
                _isSubmitting.value = false
                res.onSuccess { orderId ->
                    if (photoUri != null) {
                        _orderPhotoUris.value = _orderPhotoUris.value + (orderId to photoUri)
                    }
                    repository.upsertUserProfile(
                        displayName = customerName,
                        phone = customerPhone,
                        address = address,
                        language = language.value,
                    )
                    _preselectedDesign.value = null
                    _snackbarEvents.tryEmit(strings.orderSubmittedSuccess)
                    onSuccess(orderId)
                }.onFailure { err ->
                    _snackbarEvents.tryEmit(err.localizedMessage ?: "Failed to submit order")
                }
            }
        }
    }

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

    fun cancelOrder(orderId: String) {
        val strings = AppStrings(language.value)
        viewModelScope.launch {
            val res = repository.cancelOrderByCustomer(orderId)
            res.onSuccess {
                _snackbarEvents.tryEmit(strings.orderUpdatedSuccess)
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Failed to cancel order")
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
                _snackbarEvents.tryEmit("Deleted")
                onDone()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Failed to delete order")
            }
        }
    }

    fun saveDesign(
        designId: String?,
        title: String,
        titleHi: String,
        category: WeldingCategory,
        description: String,
        material: String,
        gauge: String,
        ratePerSqFt: Long,
        imageKey: String,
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
                imageKey = imageKey,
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
            val res = repository.toggleDesignStatus(design)
            res.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Failed to update visibility")
            }
        }
    }

    fun deleteDesign(designId: String) {
        viewModelScope.launch {
            val res = repository.deleteDesign(designId)
            res.onFailure { err ->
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

    fun isVerifiedOwnerEmailMatch(): Boolean =
        userEmail.equals(ShopInfo.OWNER_ADMIN_EMAIL, ignoreCase = true)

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
