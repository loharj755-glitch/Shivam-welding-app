package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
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
            val safeName = displayName.trim().ifBlank { "Customer" }.take(100)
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

    // --- DESIGNS CATALOG ---

    fun observePublishedDesigns(uid: String): Flow<List<DesignItem>> = flow {
        val path = "designs"
        emitAll(
            db.collection("designs")
                .whereEqualTo("status", DesignStatus.PUBLISHED.name)
                .snapshots()
                .map { snap ->
                    snap.toObjects(DesignItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: com.google.firebase.Timestamp(0, 0) }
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
                        .sortedByDescending { it.createdAt ?: com.google.firebase.Timestamp(0, 0) }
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
        imageKey: String,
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

            val docRef = if (designId.isNullOrBlank() || designId.startsWith("starter_")) {
                db.collection("designs").document()
            } else {
                db.collection("designs").document(designId)
            }
            docPath = docRef.path

            val isExisting = !designId.isNullOrBlank() && !designId.startsWith("starter_")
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
                        "imageKey" to safeImg,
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
                        "imageKey" to safeImg,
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
                imageKey = design.imageKey,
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
            if (!existing.isEmpty) {
                return Result.success(0)
            }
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
                        "imageKey" to d.imageKey,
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

    // --- ORDERS ---

    fun observeCustomerOrders(uid: String): Flow<List<WeldingOrder>> = flow {
        val path = "orders"
        emitAll(
            db.collection("orders")
                .whereEqualTo("customerId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(WeldingOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: com.google.firebase.Timestamp(0, 0) }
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
                        .sortedByDescending { it.createdAt ?: com.google.firebase.Timestamp(0, 0) }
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
}
