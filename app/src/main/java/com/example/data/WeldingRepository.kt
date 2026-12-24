package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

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

    private fun <T> Flow<T>.logFirestoreErrors(
        expectedUid: String,
        operation: OperationType,
        path: String,
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, operation, path)
        }
        throw error
    }

    // --- ADMIN CHECK ---

    suspend fun isUserAdmin(uid: String): Boolean {
        val currentUser = auth.currentUser ?: return false
        if (currentUser.email.equals(ShopInfo.OWNER_ADMIN_EMAIL, ignoreCase = true) && currentUser.isEmailVerified) {
            return true
        }
        return try {
            val snap = db.collection("admins").document(uid).get().await()
            snap.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    // --- USER PROFILE ---

    fun observeUserProfile(uid: String): Flow<UserProfile?> = flow {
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

    suspend fun upsertUserProfile(
        displayName: String,
        phone: String,
        address: String,
        language: AppLanguage,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val safeName = displayName.trim().ifBlank { "Owner" }.take(100)
            val safePhone = phone.trim().take(20)
            val safeAddress = address.trim().take(300)
            val docRef = db.collection("users").document(uid)
            val exists = docRef.get().await().exists()
            if (exists) {
                docRef.update(
                    mapOf(
                        "displayName" to safeName,
                        "phone" to safePhone,
                        "address" to safeAddress,
                        "preferredLanguage" to language.name,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "displayName" to safeName,
                    "preferredLanguage" to language.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (safePhone.isNotEmpty()) payload["phone"] = safePhone
                if (safeAddress.isNotEmpty()) payload["address"] = safeAddress
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- DESIGNS CATALOG (Shared with Shivam Customer) ---

    fun observePublishedDesigns(uid: String): Flow<List<DesignItem>> = flow {
        val path = "designs"
        emitAll(
            db.collection("designs")
                .whereEqualTo("status", DesignStatus.PUBLISHED.name)
                .snapshots()
                .map { snap ->
                    snap.toObjects(DesignItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeAllDesigns(uid: String): Flow<List<DesignItem>> = flow {
        val path = "designs"
        emitAll(
            db.collection("designs")
                .snapshots()
                .map { snap ->
                    snap.toObjects(DesignItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun saveDesign(
        designId: String?,
        title: String,
        titleHi: String,
        category: WeldingCategory,
        description: String,
        material: String,
        gauge: String,
        ratePerSqFt: Long,
        rateUnit: RateUnit = category.defaultUnit,
        materialGroup: MaterialGroup = category.materialGroup,
        imageKey: String,
        photoBase64: String = "",
        status: DesignStatus,
    ): Result<Unit> {
        var docPath = "designs/${designId ?: "new"}"
        return try {
            val uid = requireUserId()
            val safeTitle = title.trim().take(120)
            require(safeTitle.isNotEmpty()) { "Design title is required" }
            val safeTitleHi = titleHi.trim().ifBlank { safeTitle }.take(120)
            val safeDesc = description.trim().take(800)
            val safeMat = material.trim().ifBlank { "Mild Steel (MS)" }.take(80)
            val safeGauge = gauge.trim().ifBlank { "18 Gauge (Standard)" }.take(60)
            val safeRate = ratePerSqFt.coerceIn(0L, 100000L)
            val safeImg = imageKey.trim().ifBlank { category.defaultImageKey }.take(60)
            val safePhoto = if (photoBase64.length <= 350000) photoBase64 else ""

            val isExisting = !designId.isNullOrBlank() && !designId.startsWith("starter_")
            val docRef = if (isExisting) {
                db.collection("designs").document(designId)
            } else {
                db.collection("designs").document()
            }
            docPath = docRef.path

            if (isExisting) {
                docRef.update(
                    mapOf(
                        "title" to safeTitle,
                        "titleHi" to safeTitleHi,
                        "category" to category.name,
                        "description" to safeDesc,
                        "material" to safeMat,
                        "gauge" to safeGauge,
                        "ratePerSqFt" to safeRate,
                        "rateUnit" to rateUnit.name,
                        "materialGroup" to materialGroup.name,
                        "imageKey" to safeImg,
                        "photoBase64" to safePhoto,
                        "status" to status.name,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "ownerId" to uid,
                        "title" to safeTitle,
                        "titleHi" to safeTitleHi,
                        "category" to category.name,
                        "description" to safeDesc,
                        "material" to safeMat,
                        "gauge" to safeGauge,
                        "ratePerSqFt" to safeRate,
                        "rateUnit" to rateUnit.name,
                        "materialGroup" to materialGroup.name,
                        "imageKey" to safeImg,
                        "photoBase64" to safePhoto,
                        "status" to status.name,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleDesignStatus(design: DesignItem): Result<Unit> {
        if (design.id.startsWith("starter_")) {
            return saveDesign(
                designId = null,
                title = design.title,
                titleHi = design.titleHi,
                category = design.categoryEnum,
                description = design.description,
                material = design.material,
                gauge = design.gauge,
                ratePerSqFt = design.ratePerSqFt,
                rateUnit = design.rateUnitEnum,
                materialGroup = design.materialGroupEnum,
                imageKey = design.imageKey,
                photoBase64 = design.photoBase64,
                status = if (design.statusEnum == DesignStatus.PUBLISHED) DesignStatus.HIDDEN else DesignStatus.PUBLISHED,
            )
        }
        val docPath = "designs/${design.id}"
        return try {
            requireUserId()
            val newStatus = if (design.statusEnum == DesignStatus.PUBLISHED) {
                DesignStatus.HIDDEN
            } else {
                DesignStatus.PUBLISHED
            }
            db.collection("designs").document(design.id).update(
                mapOf(
                    "status" to newStatus.name,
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

    suspend fun deleteDesign(designId: String): Result<Unit> {
        if (designId.startsWith("starter_")) return Result.success(Unit)
        val docPath = "designs/$designId"
        return try {
            requireUserId()
            db.collection("designs").document(designId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun seedStarterDesigns(): Result<Int> {
        return try {
            val uid = requireUserId()
            val existing = db.collection("designs").get().await()
            if (!existing.isEmpty) return Result.success(0)
            val batch = db.batch()
            StarterCatalog.designs.forEach { d ->
                val ref = db.collection("designs").document(d.id)
                batch.set(
                    ref,
                    mapOf(
                        "ownerId" to uid,
                        "title" to d.title,
                        "titleHi" to d.titleHi,
                        "category" to d.category,
                        "description" to d.description,
                        "material" to d.material,
                        "gauge" to d.gauge,
                        "ratePerSqFt" to d.ratePerSqFt,
                        "rateUnit" to d.rateUnit,
                        "materialGroup" to d.materialGroup,
                        "imageKey" to d.imageKey,
                        "photoBase64" to "",
                        "status" to DesignStatus.PUBLISHED.name,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            batch.commit().await()
            Result.success(StarterCatalog.designs.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "designs")
            Result.failure(e)
        }
    }

    // --- LIVE RATE CARD (Shared with Shivam Customer) ---

    fun observeRates(uid: String): Flow<List<ShopRateItem>> = flow {
        val path = "rates"
        emitAll(
            db.collection("rates")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ShopRateItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy<ShopRateItem> { it.sortOrder }.thenBy { it.nameEn })
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun saveRateItem(
        rateId: String?,
        nameEn: String,
        nameHi: String,
        category: WeldingCategory,
        materialGroup: MaterialGroup,
        spec: String,
        unit: RateUnit,
        rate: Long,
        sortOrder: Long = 100L,
    ): Result<Unit> {
        var docPath = "rates/${rateId ?: "new"}"
        return try {
            val uid = requireUserId()
            val safeEn = nameEn.trim().ifBlank { nameHi.trim() }.take(120)
            require(safeEn.isNotEmpty()) { "Rate name is required" }
            val safeHi = nameHi.trim().ifBlank { safeEn }.take(120)
            val safeSpec = spec.trim().take(80)
            val safeRate = rate.coerceIn(0L, 500000L)
            val safeSort = sortOrder.coerceIn(0L, 1000L)

            val isExisting = !rateId.isNullOrBlank() && !rateId.startsWith("rate_")
            val docRef = if (isExisting) db.collection("rates").document(rateId)
            else if (!rateId.isNullOrBlank() && rateId.startsWith("rate_")) db.collection("rates").document(rateId)
            else db.collection("rates").document()
            docPath = docRef.path

            val exists = if (!rateId.isNullOrBlank()) docRef.get().await().exists() else false
            if (exists) {
                docRef.update(
                    mapOf(
                        "nameEn" to safeEn,
                        "nameHi" to safeHi,
                        "category" to category.name,
                        "materialGroup" to materialGroup.name,
                        "spec" to safeSpec,
                        "unit" to unit.name,
                        "rate" to safeRate,
                        "sortOrder" to safeSort,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "ownerId" to uid,
                        "nameEn" to safeEn,
                        "nameHi" to safeHi,
                        "category" to category.name,
                        "materialGroup" to materialGroup.name,
                        "spec" to safeSpec,
                        "unit" to unit.name,
                        "rate" to safeRate,
                        "sortOrder" to safeSort,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteRateItem(rateId: String): Result<Unit> {
        val docPath = "rates/$rateId"
        return try {
            requireUserId()
            db.collection("rates").document(rateId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun seedStarterRates(): Result<Int> {
        return try {
            val uid = requireUserId()
            val existing = db.collection("rates").get().await()
            if (!existing.isEmpty) return Result.success(0)
            val batch = db.batch()
            StarterCatalog.rates.forEach { r ->
                val ref = db.collection("rates").document(r.id)
                batch.set(
                    ref,
                    mapOf(
                        "ownerId" to uid,
                        "nameEn" to r.nameEn,
                        "nameHi" to r.nameHi,
                        "category" to r.category,
                        "materialGroup" to r.materialGroup,
                        "spec" to r.spec,
                        "unit" to r.unit,
                        "rate" to r.rate,
                        "sortOrder" to r.sortOrder,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            batch.commit().await()
            Result.success(StarterCatalog.rates.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "rates")
            Result.failure(e)
        }
    }

    // --- ORDERS ---

    fun observeCustomerOrders(uid: String): Flow<List<WeldingOrder>> = flow {
        val path = "orders"
        emitAll(
            db.collection("orders")
                .whereEqualTo("customerId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(WeldingOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeAllOrders(uid: String): Flow<List<WeldingOrder>> = flow {
        val path = "orders"
        emitAll(
            db.collection("orders")
                .snapshots()
                .map { snap ->
                    snap.toObjects(WeldingOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun createOrder(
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
        quotedPriceByOwner: Long = 0L,
        advancePaidByOwner: Long = 0L,
        estimatedDaysByOwner: Long = 0L,
        ownerNote: String = "",
        initialStatus: OrderStatus = OrderStatus.PENDING,
        materialCost: Long = 0L,
        laborCost: Long = 0L,
        deliveryDate: String = "",
        assignedWorkerId: String = "",
        assignedWorkerName: String = "",
        rateUnit: RateUnit = category.defaultUnit,
    ): Result<String> {
        var docPath = "orders/new"
        return try {
            val uid = requireUserId()
            val safeName = customerName.trim().take(100)
            require(safeName.isNotEmpty()) { "Customer name is required" }
            val safePhone = customerPhone.trim().filter { it.isDigit() || it == '+' }.take(20)
            require(safePhone.length >= 8) { "Valid mobile number is required" }
            val safeAddr = address.trim().take(300)
            val safeTitle = designTitle.trim().ifBlank { category.labelEn }.take(140)
            val safeImg = imageKey.trim().ifBlank { category.defaultImageKey }.take(60)
            val safeWFt = widthFt.coerceIn(0L, 500L)
            val safeWIn = widthIn.coerceIn(0L, 11L)
            val safeHFt = heightFt.coerceIn(0L, 500L)
            val safeHIn = heightIn.coerceIn(0L, 11L)
            val safeQty = quantity.coerceIn(1L, 500L)
            val area = calculateAreaSqFt(safeWFt, safeWIn, safeHFt, safeHIn, safeQty)

            val docRef = db.collection("orders").document()
            docPath = docRef.path

            val payload = mutableMapOf<String, Any>(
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
                "ownerNote" to ownerNote.trim().take(1000),
                "quotedPrice" to quotedPriceByOwner.coerceIn(0L, 50000000L),
                "advancePaid" to advancePaidByOwner.coerceIn(0L, 50000000L),
                "estimatedDays" to estimatedDaysByOwner.coerceIn(0L, 365L),
                "materialCost" to materialCost.coerceIn(0L, 50000000L),
                "laborCost" to laborCost.coerceIn(0L, 50000000L),
                "deliveryDate" to deliveryDate.trim().take(20),
                "assignedWorkerId" to assignedWorkerId.trim().take(128),
                "assignedWorkerName" to assignedWorkerName.trim().take(100),
                "rateUnit" to rateUnit.name,
                "status" to initialStatus.name,
                "hasReferencePhoto" to hasReferencePhoto,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (designId.isNotBlank()) {
                payload["designId"] = designId.take(128)
            }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateOrderMeasurementsByCustomer(
        orderId: String,
        widthFt: Long,
        widthIn: Long,
        heightFt: Long,
        heightIn: Long,
        quantity: Long,
        material: String,
        gauge: String,
        customerNotes: String,
        address: String,
    ): Result<Unit> {
        val docPath = "orders/$orderId"
        return try {
            requireUserId()
            require(orderId.isNotBlank()) { "Order ID is required" }
            val safeWFt = widthFt.coerceIn(0L, 500L)
            val safeWIn = widthIn.coerceIn(0L, 11L)
            val safeHFt = heightFt.coerceIn(0L, 500L)
            val safeHIn = heightIn.coerceIn(0L, 11L)
            val safeQty = quantity.coerceIn(1L, 500L)
            val area = calculateAreaSqFt(safeWFt, safeWIn, safeHFt, safeHIn, safeQty)

            db.collection("orders").document(orderId).update(
                mapOf(
                    "widthFt" to safeWFt,
                    "widthIn" to safeWIn,
                    "heightFt" to safeHFt,
                    "heightIn" to safeHIn,
                    "quantity" to safeQty,
                    "areaSqFt" to area,
                    "material" to material.trim().ifBlank { "Galvanized Iron (GI)" }.take(80),
                    "gauge" to gauge.trim().ifBlank { "18 Gauge (Standard)" }.take(60),
                    "customerNotes" to customerNotes.trim().take(1000),
                    "address" to address.trim().take(300),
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

    suspend fun cancelOrderByCustomer(orderId: String): Result<Unit> {
        val docPath = "orders/$orderId"
        return try {
            requireUserId()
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

    suspend fun updateOrderByOwner(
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
    ): Result<Unit> {
        val docPath = "orders/$orderId"
        return try {
            requireUserId()
            db.collection("orders").document(orderId).update(
                mapOf(
                    "status" to status.name,
                    "quotedPrice" to quotedPrice.coerceIn(0L, 50000000L),
                    "advancePaid" to advancePaid.coerceIn(0L, 50000000L),
                    "estimatedDays" to estimatedDays.coerceIn(0L, 365L),
                    "ownerNote" to ownerNote.trim().take(1000),
                    "materialCost" to materialCost.coerceIn(0L, 50000000L),
                    "laborCost" to laborCost.coerceIn(0L, 50000000L),
                    "deliveryDate" to deliveryDate.trim().take(20),
                    "assignedWorkerId" to assignedWorkerId.trim().take(128),
                    "assignedWorkerName" to assignedWorkerName.trim().take(100),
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

    suspend fun deleteOrder(orderId: String): Result<Unit> {
        val docPath = "orders/$orderId"
        return try {
            requireUserId()
            db.collection("orders").document(orderId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- KHATA-BAHI / LEDGER (Owner-only) ---

    fun observeLedgerEntries(uid: String): Flow<List<LedgerEntry>> = flow {
        val path = "ledger_entries"
        emitAll(
            db.collection("ledger_entries")
                .snapshots()
                .map { snap ->
                    snap.toObjects(LedgerEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareByDescending<LedgerEntry> { it.dateIso }.thenByDescending { it.createdAt ?: Timestamp(0, 0) })
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun saveLedgerEntry(
        entryId: String?,
        partyName: String,
        partyPhone: String,
        partyType: LedgerPartyType,
        entryType: LedgerEntryType,
        amount: Long,
        note: String,
        linkedOrderId: String = "",
        dateIso: String = dateIsoToday(),
    ): Result<Unit> {
        var docPath = "ledger_entries/${entryId ?: "new"}"
        return try {
            val uid = requireUserId()
            val safeParty = partyName.trim().take(120)
            require(safeParty.isNotEmpty()) { "Party name is required" }
            require(amount > 0L) { "Amount must be greater than 0" }
            val safeDate = dateIso.trim().ifBlank { dateIsoToday() }.take(20)
            val safePhone = partyPhone.trim().filter { it.isDigit() || it == '+' }.take(20)
            val isExisting = !entryId.isNullOrBlank()
            val docRef = if (isExisting) db.collection("ledger_entries").document(entryId)
            else db.collection("ledger_entries").document()
            docPath = docRef.path

            if (isExisting) {
                docRef.update(
                    mapOf(
                        "partyName" to safeParty,
                        "partyPhone" to safePhone,
                        "partyType" to partyType.name,
                        "entryType" to entryType.name,
                        "amount" to amount.coerceIn(1L, 50000000L),
                        "note" to note.trim().take(500),
                        "linkedOrderId" to linkedOrderId.trim().take(128),
                        "dateIso" to safeDate,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "ownerId" to uid,
                        "partyName" to safeParty,
                        "partyPhone" to safePhone,
                        "partyType" to partyType.name,
                        "entryType" to entryType.name,
                        "amount" to amount.coerceIn(1L, 50000000L),
                        "note" to note.trim().take(500),
                        "linkedOrderId" to linkedOrderId.trim().take(128),
                        "dateIso" to safeDate,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteLedgerEntry(entryId: String): Result<Unit> {
        val docPath = "ledger_entries/$entryId"
        return try {
            requireUserId()
            db.collection("ledger_entries").document(entryId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- STOCK INVENTORY (Owner-only) ---

    fun observeStockItems(uid: String): Flow<List<StockItem>> = flow {
        val path = "stock_items"
        emitAll(
            db.collection("stock_items")
                .snapshots()
                .map { snap ->
                    snap.toObjects(StockItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareByDescending<StockItem> { it.isLowStock }.thenBy { it.category }.thenBy { it.nameEn })
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun saveStockItem(
        itemId: String?,
        nameEn: String,
        nameHi: String,
        category: StockCategory,
        unit: StockUnit,
        quantity: Long,
        minQuantity: Long,
        lastRate: Long,
        supplierNote: String,
    ): Result<Unit> {
        var docPath = "stock_items/${itemId ?: "new"}"
        return try {
            val uid = requireUserId()
            val safeEn = nameEn.trim().ifBlank { nameHi.trim() }.take(120)
            require(safeEn.isNotEmpty()) { "Item name is required" }
            val safeHi = nameHi.trim().ifBlank { safeEn }.take(120)
            val isExisting = !itemId.isNullOrBlank()
            val docRef = if (isExisting) db.collection("stock_items").document(itemId)
            else db.collection("stock_items").document()
            docPath = docRef.path

            val exists = if (isExisting) docRef.get().await().exists() else false
            if (exists) {
                docRef.update(
                    mapOf(
                        "nameEn" to safeEn,
                        "nameHi" to safeHi,
                        "category" to category.name,
                        "unit" to unit.name,
                        "quantity" to quantity.coerceIn(0L, 1000000L),
                        "minQuantity" to minQuantity.coerceIn(0L, 1000000L),
                        "lastRate" to lastRate.coerceIn(0L, 1000000L),
                        "supplierNote" to supplierNote.trim().take(200),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "ownerId" to uid,
                        "nameEn" to safeEn,
                        "nameHi" to safeHi,
                        "category" to category.name,
                        "unit" to unit.name,
                        "quantity" to quantity.coerceIn(0L, 1000000L),
                        "minQuantity" to minQuantity.coerceIn(0L, 1000000L),
                        "lastRate" to lastRate.coerceIn(0L, 1000000L),
                        "supplierNote" to supplierNote.trim().take(200),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun adjustStockQuantity(itemId: String, newQuantity: Long): Result<Unit> {
        val docPath = "stock_items/$itemId"
        return try {
            requireUserId()
            db.collection("stock_items").document(itemId).update(
                mapOf(
                    "quantity" to newQuantity.coerceIn(0L, 1000000L),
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

    suspend fun deleteStockItem(itemId: String): Result<Unit> {
        val docPath = "stock_items/$itemId"
        return try {
            requireUserId()
            db.collection("stock_items").document(itemId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun seedStarterStock(): Result<Int> {
        return try {
            val uid = requireUserId()
            val existing = db.collection("stock_items").get().await()
            if (!existing.isEmpty) return Result.success(0)
            val batch = db.batch()
            StarterCatalog.stockItems.forEach { s ->
                val ref = db.collection("stock_items").document(s.id)
                batch.set(
                    ref,
                    mapOf(
                        "ownerId" to uid,
                        "nameEn" to s.nameEn,
                        "nameHi" to s.nameHi,
                        "category" to s.category,
                        "unit" to s.unit,
                        "quantity" to s.quantity,
                        "minQuantity" to s.minQuantity,
                        "lastRate" to s.lastRate,
                        "supplierNote" to s.supplierNote,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            batch.commit().await()
            Result.success(StarterCatalog.stockItems.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "stock_items")
            Result.failure(e)
        }
    }

    // --- WORKERS & ATTENDANCE / SALARY (Owner-only; ready for Shivam Worker app) ---

    fun observeWorkers(uid: String): Flow<List<WorkerProfile>> = flow {
        val path = "workers"
        emitAll(
            db.collection("workers")
                .snapshots()
                .map { snap ->
                    snap.toObjects(WorkerProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareByDescending<WorkerProfile> { it.active }.thenBy { it.name })
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun saveWorker(
        workerId: String?,
        name: String,
        phone: String,
        role: WorkerRole,
        dailyWage: Long,
        email: String,
        active: Boolean = true,
    ): Result<Unit> {
        var docPath = "workers/${workerId ?: "new"}"
        return try {
            val uid = requireUserId()
            val safeName = name.trim().take(100)
            require(safeName.isNotEmpty()) { "Worker name is required" }
            val safePhone = phone.trim().filter { it.isDigit() || it == '+' }.take(20)
            val safeEmail = email.trim().lowercase().take(120)
            val isExisting = !workerId.isNullOrBlank()
            val docRef = if (isExisting) db.collection("workers").document(workerId)
            else db.collection("workers").document()
            docPath = docRef.path

            val payload = mutableMapOf<String, Any>(
                "name" to safeName,
                "phone" to safePhone,
                "role" to role.name,
                "dailyWage" to dailyWage.coerceIn(0L, 100000L),
                "active" to active,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (safeEmail.isNotEmpty()) payload["email"] = safeEmail

            if (isExisting) {
                docRef.update(payload).await()
            } else {
                payload["ownerId"] = uid
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteWorker(workerId: String): Result<Unit> {
        val docPath = "workers/$workerId"
        return try {
            requireUserId()
            db.collection("workers").document(workerId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeWorkerEntries(uid: String, monthKey: String): Flow<List<WorkerEntry>> = flow {
        val path = "worker_entries"
        emitAll(
            db.collection("worker_entries")
                .whereEqualTo("monthKey", monthKey)
                .snapshots()
                .map { snap ->
                    snap.toObjects(WorkerEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareByDescending<WorkerEntry> { it.dateIso }.thenByDescending { it.createdAt ?: Timestamp(0, 0) })
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun markWorkerAttendance(
        worker: WorkerProfile,
        dateIso: String,
        entryType: WorkerEntryType,
    ): Result<Unit> {
        val safeDate = dateIso.trim().ifBlank { dateIsoToday() }.take(20)
        val monthKey = safeDate.take(7)
        val docId = "att_${worker.id}_$safeDate"
        val docPath = "worker_entries/$docId"
        return try {
            val uid = requireUserId()
            val wage = when (entryType) {
                WorkerEntryType.PRESENT -> worker.dailyWage
                WorkerEntryType.HALF_DAY -> worker.dailyWage / 2L
                else -> 0L
            }
            val docRef = db.collection("worker_entries").document(docId)
            val exists = docRef.get().await().exists()
            if (exists) {
                docRef.update(
                    mapOf(
                        "workerName" to worker.name.take(100),
                        "monthKey" to monthKey,
                        "dateIso" to safeDate,
                        "entryType" to entryType.name,
                        "amount" to wage.coerceIn(0L, 5000000L),
                        "note" to "",
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "ownerId" to uid,
                        "workerId" to worker.id,
                        "workerName" to worker.name.take(100),
                        "monthKey" to monthKey,
                        "dateIso" to safeDate,
                        "entryType" to entryType.name,
                        "amount" to wage.coerceIn(0L, 5000000L),
                        "note" to "",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addWorkerMoneyEntry(
        worker: WorkerProfile,
        entryType: WorkerEntryType,
        amount: Long,
        note: String,
        dateIso: String = dateIsoToday(),
    ): Result<Unit> {
        val docRef = db.collection("worker_entries").document()
        return try {
            val uid = requireUserId()
            require(amount > 0L) { "Amount must be greater than 0" }
            val safeDate = dateIso.trim().ifBlank { dateIsoToday() }.take(20)
            val monthKey = safeDate.take(7)
            docRef.set(
                mapOf(
                    "ownerId" to uid,
                    "workerId" to worker.id,
                    "workerName" to worker.name.take(100),
                    "monthKey" to monthKey,
                    "dateIso" to safeDate,
                    "entryType" to entryType.name,
                    "amount" to amount.coerceIn(1L, 5000000L),
                    "note" to note.trim().take(300),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteWorkerEntry(entryId: String): Result<Unit> {
        val docPath = "worker_entries/$entryId"
        return try {
            requireUserId()
            db.collection("worker_entries").document(entryId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
