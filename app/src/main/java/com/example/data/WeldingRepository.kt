package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Strict Customer-only repository.
 * Accesses ONLY:
 *  - /users/{uid} (own profile)
 *  - /designs (READ ONLY where status == "PUBLISHED", filtered & paginated server-side)
 *  - /rates (READ ONLY live rate card, sorted & bounded server-side)
 *  - /orders (own orders only where customerId == uid, paginated; create batched with profile sync, update-pending, cancel)
 *
 * Owner-only collections (ledger_entries, stock_items, workers, worker_entries, admins) are NEVER accessed.
 */
class WeldingRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google first.")

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    private fun isMissingIndexError(error: Throwable): Boolean {
        val fsError = unwrapFirestoreError(error) ?: return false
        return fsError.code == FirebaseFirestoreException.Code.FAILED_PRECONDITION &&
            fsError.message?.contains("index", ignoreCase = true) == true
    }

    private fun <T> Flow<T>.logFirestoreErrors(
        expectedUid: String,
        operation: OperationType,
        path: String,
    ): Flow<T> = catch { error ->
        val firestoreError = unwrapFirestoreError(error)
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, operation, path)
        }
        throw error
    }

    // --- USER PROFILE (/users/{uid}) ---

    fun observeUserProfile(uid: String): Flow<UserProfile?> = flow {
        require(uid.isNotBlank()) { "User ID required" }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .logFirestoreErrors(uid, OperationType.GET, path)
        )
    }

    /**
     * Updates only preferredLanguage on an existing profile without an extra GET read.
     */
    suspend fun updateUserLanguage(
        language: AppLanguage,
        knownProfile: UserProfile,
    ): Result<Unit> {
        if (knownProfile.preferredLanguage == language.name) return Result.success(Unit)
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            db.collection("users").document(uid).update(
                mapOf(
                    "preferredLanguage" to language.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Creates or updates /users/{uid}.
     * When [isProfileLoaded] is true, skips the redundant GET read and skips the write if unchanged.
     */
    suspend fun upsertUserProfile(
        displayName: String,
        phone: String,
        address: String,
        language: AppLanguage,
        knownProfile: UserProfile? = null,
        isProfileLoaded: Boolean = false,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val safeName = displayName.trim().ifBlank { "Customer" }.take(100)
            val safePhone = phone.trim().filter { it.isDigit() || it == '+' }.take(20)
            val safeAddress = address.trim().take(300)

            if (isProfileLoaded && knownProfile != null &&
                knownProfile.displayName == safeName &&
                knownProfile.phone == safePhone &&
                knownProfile.address == safeAddress &&
                knownProfile.preferredLanguage == language.name
            ) {
                return Result.success(Unit)
            }

            val docRef = db.collection("users").document(uid)
            val exists = if (isProfileLoaded) {
                knownProfile != null
            } else {
                docRef.get().await().exists()
            }
            if (exists) {
                docRef.update(buildProfileUpdateMap(safeName, safePhone, safeAddress, language)).await()
            } else {
                docRef.set(buildProfileCreateMap(uid, safeName, safePhone, safeAddress, language)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- DESIGNS CATALOG (READ ONLY: status == PUBLISHED, server-side filter + pagination) ---

    fun observePublishedDesigns(
        uid: String,
        materialGroup: MaterialGroup? = null,
        category: WeldingCategory? = null,
        limit: Long = DESIGNS_PAGE_SIZE,
    ): Flow<PagedResult<DesignItem>> = flow {
        require(uid.isNotBlank()) { "User ID required" }
        val safeLimit = limit.coerceIn(1L, MAX_PAGE_LIMIT)
        val path = "designs"

        var baseQuery: Query = db.collection("designs")
            .whereEqualTo("status", "PUBLISHED")
        if (materialGroup != null) {
            baseQuery = baseQuery.whereEqualTo("materialGroup", materialGroup.name)
        }
        if (category != null) {
            baseQuery = baseQuery.whereEqualTo("category", category.name)
        }

        val indexedFlow = baseQuery
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .limit(safeLimit + 1L)
            .snapshots()
            .map { snap ->
                val allItems = snap.toObjects(
                    DesignItem::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                )
                val hasMore = allItems.size > safeLimit
                PagedResult(
                    items = if (hasMore) allItems.take(safeLimit.toInt()) else allItems,
                    hasMore = hasMore,
                )
            }
            .catch { error ->
                if (isMissingIndexError(error)) {
                    Log.w(TAG, "Missing composite index for /designs query; falling back to client-sorted equality query. Deploy firestore.indexes.json to enable server-side pagination.")
                    handleFirestoreError(error, OperationType.LIST, path)
                    // Equality-only fallback uses single-field index merging (no composite index required).
                    emitAll(
                        baseQuery
                            .snapshots()
                            .map { snap ->
                                val sorted = snap.toObjects(
                                    DesignItem::class.java,
                                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                                ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                                val hasMore = sorted.size > safeLimit
                                PagedResult(
                                    items = if (hasMore) sorted.take(safeLimit.toInt()) else sorted,
                                    hasMore = hasMore,
                                )
                            }
                            .logFirestoreErrors(uid, OperationType.LIST, path)
                    )
                } else {
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
            }

        emitAll(indexedFlow)
    }

    // --- LIVE RATE CARD (READ ONLY, server-sorted & bounded via single-field index) ---

    fun observeRates(
        uid: String,
        limit: Long = RATES_MAX_LIMIT,
    ): Flow<List<ShopRateItem>> = flow {
        require(uid.isNotBlank()) { "User ID required" }
        val path = "rates"
        emitAll(
            db.collection("rates")
                .orderBy("sortOrder", Query.Direction.ASCENDING)
                .limit(limit.coerceIn(1L, MAX_PAGE_LIMIT))
                .snapshots()
                .map { snap ->
                    snap.toObjects(ShopRateItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy<ShopRateItem> { it.sortOrder }.thenBy { it.nameEn })
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    // --- CUSTOMER ORDERS (/orders where customerId == uid, server-side pagination) ---

    fun observeCustomerOrders(
        uid: String,
        limit: Long = ORDERS_PAGE_SIZE,
    ): Flow<PagedResult<WeldingOrder>> = flow {
        require(uid.isNotBlank()) { "User ID required" }
        val safeLimit = limit.coerceIn(1L, MAX_PAGE_LIMIT)
        val path = "orders"
        val baseQuery = db.collection("orders")
            .whereEqualTo("customerId", uid)

        val indexedFlow = baseQuery
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(safeLimit + 1L)
            .snapshots()
            .map { snap ->
                val allItems = snap.toObjects(
                    WeldingOrder::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                )
                val hasMore = allItems.size > safeLimit
                PagedResult(
                    items = if (hasMore) allItems.take(safeLimit.toInt()) else allItems,
                    hasMore = hasMore,
                )
            }
            .catch { error ->
                if (isMissingIndexError(error)) {
                    Log.w(TAG, "Missing composite index for /orders query; falling back to client-sorted query. Deploy firestore.indexes.json to enable server-side pagination.")
                    handleFirestoreError(error, OperationType.LIST, path)
                    emitAll(
                        baseQuery
                            .snapshots()
                            .map { snap ->
                                val sorted = snap.toObjects(
                                    WeldingOrder::class.java,
                                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                                ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                                val hasMore = sorted.size > safeLimit
                                PagedResult(
                                    items = if (hasMore) sorted.take(safeLimit.toInt()) else sorted,
                                    hasMore = hasMore,
                                )
                            }
                            .logFirestoreErrors(uid, OperationType.LIST, path)
                    )
                } else {
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
            }

        emitAll(indexedFlow)
    }

    /**
     * Atomically creates a customer order AND syncs contact details on /users/{uid}
     * in a single WriteBatch (one network round-trip; skips profile write when unchanged;
     * zero extra GET read when [isProfileLoaded] is true).
     *
     * Uses ONLY the exact keys allowed by live firestore.rules.
     * NEVER writes "id" or owner-only fields (materialCost, laborCost, deliveryDate, assignedWorkerId, assignedWorkerName).
     */
    suspend fun createOrderAndSyncProfile(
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
        customerNotes: String,
        hasReferencePhoto: Boolean,
        rateUnit: RateUnit = category.defaultUnit,
        language: AppLanguage,
        knownProfile: UserProfile?,
        isProfileLoaded: Boolean,
    ): Result<String> {
        var docPath = "orders/new"
        return try {
            val uid = requireUserId()
            val safeName = customerName.trim().take(100)
            require(safeName.isNotEmpty()) { "Customer name is required" }
            val safePhone = customerPhone.trim().filter { it.isDigit() || it == '+' }.take(20)
            require(safePhone.length in 8..20) { "Valid mobile number (8-20 digits) is required" }
            val safeAddr = address.trim().take(300)
            val safeTitle = designTitle.trim().ifBlank { category.labelEn }.take(140)
            val safeImg = imageKey.trim().ifBlank { category.defaultImageKey }.take(60)
            val safeWFt = widthFt.coerceIn(0L, 500L)
            val safeWIn = widthIn.coerceIn(0L, 11L)
            val safeHFt = heightFt.coerceIn(0L, 500L)
            val safeHIn = heightIn.coerceIn(0L, 11L)
            val safeQty = quantity.coerceIn(1L, 500L)
            val area = calculateAreaSqFt(safeWFt, safeWIn, safeHFt, safeHIn, safeQty)

            val orderRef = db.collection("orders").document()
            docPath = orderRef.path
            val userRef = db.collection("users").document(uid)

            val orderPayload = mutableMapOf<String, Any>(
                "customerId" to uid,
                "customerName" to safeName,
                "customerPhone" to safePhone,
                "address" to safeAddr,
                "category" to category.name,
                "designTitle" to safeTitle,
                "imageKey" to safeImg,
                "widthFt" to safeWFt,
                "widthIn" to safeWIn,
                "heightFt" to safeHFt,
                "heightIn" to safeHIn,
                "quantity" to safeQty,
                "areaSqFt" to area,
                "material" to material.trim().ifBlank { "Galvanized Iron (GI)" }.take(80),
                "gauge" to gauge.trim().ifBlank { "18 Gauge (Standard)" }.take(60),
                "customerNotes" to customerNotes.trim().take(1000),
                "ownerNote" to "",
                "quotedPrice" to 0L,
                "advancePaid" to 0L,
                "estimatedDays" to 0L,
                "rateUnit" to rateUnit.name,
                "status" to OrderStatus.PENDING.name,
                "hasReferencePhoto" to hasReferencePhoto,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (designId.isNotBlank()) {
                orderPayload["designId"] = designId.take(128)
            }

            val profileChanged = knownProfile == null ||
                knownProfile.displayName != safeName ||
                knownProfile.phone != safePhone ||
                knownProfile.address != safeAddr ||
                knownProfile.preferredLanguage != language.name

            val batch = db.batch()
            batch.set(orderRef, orderPayload)

            if (!isProfileLoaded) {
                val exists = userRef.get().await().exists()
                if (exists) {
                    batch.update(userRef, buildProfileUpdateMap(safeName, safePhone, safeAddr, language))
                } else {
                    batch.set(userRef, buildProfileCreateMap(uid, safeName, safePhone, safeAddr, language))
                }
            } else if (knownProfile == null) {
                batch.set(userRef, buildProfileCreateMap(uid, safeName, safePhone, safeAddr, language))
            } else if (profileChanged) {
                batch.update(userRef, buildProfileUpdateMap(safeName, safePhone, safeAddr, language))
            }

            batch.commit().await()
            Result.success(orderRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Updates an existing PENDING order using ONLY the exact keys allowed by live firestore.rules:
     * customerName, customerPhone, address, widthFt, widthIn, heightFt, heightIn, quantity,
     * areaSqFt, material, gauge, customerNotes, hasReferencePhoto, updatedAt.
     */
    suspend fun updateOrderMeasurementsByCustomer(
        orderId: String,
        customerName: String,
        customerPhone: String,
        address: String,
        widthFt: Long,
        widthIn: Long,
        heightFt: Long,
        heightIn: Long,
        quantity: Long,
        material: String,
        gauge: String,
        customerNotes: String,
        hasReferencePhoto: Boolean,
    ): Result<Unit> {
        val docPath = "orders/$orderId"
        return try {
            requireUserId()
            require(orderId.isNotBlank()) { "Order ID is required" }
            val safeName = customerName.trim().take(100)
            require(safeName.isNotEmpty()) { "Customer name is required" }
            val safePhone = customerPhone.trim().filter { it.isDigit() || it == '+' }.take(20)
            require(safePhone.length in 8..20) { "Valid mobile number (8-20 digits) is required" }
            val safeWFt = widthFt.coerceIn(0L, 500L)
            val safeWIn = widthIn.coerceIn(0L, 11L)
            val safeHFt = heightFt.coerceIn(0L, 500L)
            val safeHIn = heightIn.coerceIn(0L, 11L)
            val safeQty = quantity.coerceIn(1L, 500L)
            val area = calculateAreaSqFt(safeWFt, safeWIn, safeHFt, safeHIn, safeQty)

            db.collection("orders").document(orderId).update(
                mapOf(
                    "customerName" to safeName,
                    "customerPhone" to safePhone,
                    "address" to address.trim().take(300),
                    "widthFt" to safeWFt,
                    "widthIn" to safeWIn,
                    "heightFt" to safeHFt,
                    "heightIn" to safeHIn,
                    "quantity" to safeQty,
                    "areaSqFt" to area,
                    "material" to material.trim().ifBlank { "Galvanized Iron (GI)" }.take(80),
                    "gauge" to gauge.trim().ifBlank { "18 Gauge (Standard)" }.take(60),
                    "customerNotes" to customerNotes.trim().take(1000),
                    "hasReferencePhoto" to hasReferencePhoto,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Cancels a PENDING or QUOTED order using ONLY the exact keys allowed by live firestore.rules.
     */
    suspend fun cancelOrderByCustomer(orderId: String): Result<Unit> {
        val docPath = "orders/$orderId"
        return try {
            requireUserId()
            require(orderId.isNotBlank()) { "Order ID is required" }
            db.collection("orders").document(orderId).update(
                mapOf(
                    "status" to OrderStatus.CANCELLED.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    private fun buildProfileCreateMap(
        uid: String,
        safeName: String,
        safePhone: String,
        safeAddress: String,
        language: AppLanguage,
    ): Map<String, Any> {
        val payload = mutableMapOf<String, Any>(
            "userId" to uid,
            "displayName" to safeName,
            "preferredLanguage" to language.name,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (safePhone.isNotEmpty()) payload["phone"] = safePhone
        if (safeAddress.isNotEmpty()) payload["address"] = safeAddress
        return payload
    }

    private fun buildProfileUpdateMap(
        safeName: String,
        safePhone: String,
        safeAddress: String,
        language: AppLanguage,
    ): Map<String, Any> = mapOf(
        "displayName" to safeName,
        "phone" to safePhone,
        "address" to safeAddress,
        "preferredLanguage" to language.name,
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    companion object {
        private const val TAG = "WeldingRepository"
        const val DESIGNS_PAGE_SIZE = 10L
        const val ORDERS_PAGE_SIZE = 15L
        const val RATES_MAX_LIMIT = 100L
        private const val MAX_PAGE_LIMIT = 200L
    }
}
