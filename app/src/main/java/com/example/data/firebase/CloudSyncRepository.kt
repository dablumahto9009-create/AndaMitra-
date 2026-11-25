package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.local.DailyLogEntity
import com.example.data.local.EggSaleEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.FeedStockTransactionEntity
import com.example.data.local.ShedEntity
import com.example.data.local.TraderPaymentEntity
import com.example.data.local.VaccinationEntity
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

@IgnoreExtraProperties
data class CloudShed(
    @DocumentId val id: String = "",
    val userId: String = "",
    val localId: Long = 0L,
    val name: String = "",
    val breed: String = "",
    val hatchDateEpochDay: Long = 0L,
    val initialBirds: Long = 0L,
    val currentLiveBirds: Long = 0L,
    val birdPurchaseCostInr: Double = 0.0,
    val isActive: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class CloudDailyLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val localId: Long = 0L,
    val shedId: Long = 0L,
    val dateEpochDay: Long = 0L,
    val goodEggsTotal: Long = 0L,
    val crackedEggs: Long = 0L,
    val smallEggs: Long = 0L,
    val feedBagsConsumed: Double = 0.0,
    val mortalityCount: Long = 0L,
    val waterLiters: Double = 0.0,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class CloudFeedTx(
    @DocumentId val id: String = "",
    val userId: String = "",
    val localId: Long = 0L,
    val dateEpochDay: Long = 0L,
    val feedType: String = "",
    val deltaKg: Double = 0.0,
    val costInr: Double = 0.0,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class CloudEggSale(
    @DocumentId val id: String = "",
    val userId: String = "",
    val localId: Long = 0L,
    val dateEpochDay: Long = 0L,
    val traderName: String = "",
    val traderPhone: String = "",
    val eggGrade: String = "",
    val petiCount: Long = 0L,
    val trayCount: Long = 0L,
    val looseCount: Long = 0L,
    val totalEggs: Long = 0L,
    val rateType: String = "",
    val rateInr: Double = 0.0,
    val totalBillInr: Double = 0.0,
    val amountPaidInr: Double = 0.0,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class CloudTraderPayment(
    @DocumentId val id: String = "",
    val userId: String = "",
    val localId: Long = 0L,
    val traderName: String = "",
    val dateEpochDay: Long = 0L,
    val amountInr: Double = 0.0,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class CloudExpense(
    @DocumentId val id: String = "",
    val userId: String = "",
    val localId: Long = 0L,
    val dateEpochDay: Long = 0L,
    val category: String = "",
    val amountInr: Double = 0.0,
    val feedBagsPurchased: Double = 0.0,
    val feedType: String = "",
    val description: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class CloudVaccination(
    @DocumentId val id: String = "",
    val userId: String = "",
    val localId: Long = 0L,
    val shedId: Long = 0L,
    val title: String = "",
    val vaccineDetails: String = "",
    val dueDateEpochDay: Long = 0L,
    val targetWeek: Long = 0L,
    val isCompleted: Boolean = false,
    val isCustom: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

/**
 * Auth-gated Cloud Firestore sync repository using the provisioned named database ID.
 * Local Room remains the instant offline source of truth; when signed in with Google,
 * records silently sync to /users/{uid}/... in the background.
 */
class CloudSyncRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        auth = Firebase.auth
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    suspend fun upsertFarmProfile(farmName: String, ownerName: String, language: String) {
        val uid = requireUserId()
        val docRef = db.collection("users").document(uid)
        try {
            val existing = docRef.get().await()
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "farmName" to farmName.ifBlank { "My Layer Farm" }.take(100),
                "ownerName" to ownerName.take(100),
                "language" to language.take(16),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existing.exists() && existing.getTimestamp("createdAt") != null) {
                docRef.update(payload).await()
            } else {
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path, auth)
            throw e
        }
    }

    fun observeSheds(): Flow<List<CloudShed>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/sheds"
        emitAll(
            db.collection("users").document(uid).collection("sheds")
                .snapshots()
                .map { snapshot -> snapshot.toObjects(CloudShed::class.java) }
                .catch { error ->
                    handleFirestoreError(error, OperationType.LIST, path, auth)
                    throw error
                }
        )
    }

    suspend fun upsertShed(shed: ShedEntity) {
        val uid = requireUserId()
        val docId = "shed_${shed.id}"
        val docRef = db.collection("users").document(uid).collection("sheds").document(docId)
        try {
            val existing = docRef.get().await()
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "localId" to shed.id,
                "name" to shed.name.take(100),
                "breed" to shed.breed.take(40),
                "hatchDateEpochDay" to shed.hatchDateEpochDay,
                "initialBirds" to shed.initialBirds.toLong(),
                "currentLiveBirds" to shed.currentLiveBirds.toLong(),
                "birdPurchaseCostInr" to shed.birdPurchaseCostInr,
                "isActive" to shed.isActive,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existing.exists() && existing.getTimestamp("createdAt") != null) {
                docRef.update(payload).await()
            } else {
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path, auth)
            throw e
        }
    }

    suspend fun deleteShed(localId: Long) {
        val uid = requireUserId()
        val docRef = db.collection("users").document(uid).collection("sheds").document("shed_$localId")
        try {
            docRef.delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path, auth)
            throw e
        }
    }

    suspend fun fetchSheds(): List<CloudShed> {
        val uid = requireUserId()
        val col = db.collection("users").document(uid).collection("sheds")
        return try {
            col.get().await().toObjects(CloudShed::class.java)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, col.path, auth)
            throw e
        }
    }

    suspend fun upsertDailyLog(log: DailyLogEntity) {
        val uid = requireUserId()
        val docRef = db.collection("users").document(uid).collection("daily_logs").document("log_${log.id}")
        try {
            val existing = docRef.get().await()
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "localId" to log.id,
                "shedId" to log.shedId,
                "dateEpochDay" to log.dateEpochDay,
                "goodEggsTotal" to log.goodEggsTotal.toLong(),
                "crackedEggs" to log.crackedEggs.toLong(),
                "smallEggs" to log.smallEggs.toLong(),
                "feedBagsConsumed" to log.feedBagsConsumed,
                "mortalityCount" to log.mortalityCount.toLong(),
                "waterLiters" to log.waterLiters,
                "notes" to log.notes.take(500),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existing.exists() && existing.getTimestamp("createdAt") != null) {
                docRef.update(payload).await()
            } else {
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path, auth)
            throw e
        }
    }

    suspend fun deleteDailyLog(localId: Long) {
        val uid = requireUserId()
        val docRef = db.collection("users").document(uid).collection("daily_logs").document("log_$localId")
        try {
            docRef.delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path, auth)
            throw e
        }
    }

    suspend fun fetchDailyLogs(): List<CloudDailyLog> {
        val uid = requireUserId()
        val col = db.collection("users").document(uid).collection("daily_logs")
        return try {
            col.get().await().toObjects(CloudDailyLog::class.java)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, col.path, auth)
            throw e
        }
    }

    suspend fun upsertFeedTx(tx: FeedStockTransactionEntity) {
        val uid = requireUserId()
        val docRef = db.collection("users").document(uid).collection("feed_tx").document("ftx_${tx.id}")
        try {
            val existing = docRef.get().await()
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "localId" to tx.id,
                "dateEpochDay" to tx.dateEpochDay,
                "feedType" to tx.feedType.ifBlank { "Layer Mash" }.take(80),
                "deltaKg" to tx.deltaKg,
                "costInr" to tx.costInr,
                "notes" to tx.notes.take(500),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existing.exists() && existing.getTimestamp("createdAt") != null) {
                docRef.update(payload).await()
            } else {
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path, auth)
            throw e
        }
    }

    suspend fun fetchFeedTx(): List<CloudFeedTx> {
        val uid = requireUserId()
        val col = db.collection("users").document(uid).collection("feed_tx")
        return try {
            col.get().await().toObjects(CloudFeedTx::class.java)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, col.path, auth)
            throw e
        }
    }

    suspend fun upsertEggSale(sale: EggSaleEntity) {
        val uid = requireUserId()
        val docRef = db.collection("users").document(uid).collection("egg_sales").document("sale_${sale.id}")
        try {
            val existing = docRef.get().await()
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "localId" to sale.id,
                "dateEpochDay" to sale.dateEpochDay,
                "traderName" to sale.traderName.ifBlank { "Cash Sale" }.take(100),
                "traderPhone" to sale.traderPhone.take(30),
                "eggGrade" to sale.eggGrade.take(30),
                "petiCount" to sale.petiCount.toLong(),
                "trayCount" to sale.trayCount.toLong(),
                "looseCount" to sale.looseCount.toLong(),
                "totalEggs" to sale.totalEggs.toLong(),
                "rateType" to sale.rateType.take(30),
                "rateInr" to sale.rateInr,
                "totalBillInr" to sale.totalBillInr,
                "amountPaidInr" to sale.amountPaidInr,
                "notes" to sale.notes.take(500),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existing.exists() && existing.getTimestamp("createdAt") != null) {
                docRef.update(payload).await()
            } else {
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path, auth)
            throw e
        }
    }

    suspend fun deleteEggSale(localId: Long) {
        val uid = requireUserId()
        val docRef = db.collection("users").document(uid).collection("egg_sales").document("sale_$localId")
        try {
            docRef.delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path, auth)
            throw e
        }
    }

    suspend fun fetchEggSales(): List<CloudEggSale> {
        val uid = requireUserId()
        val col = db.collection("users").document(uid).collection("egg_sales")
        return try {
            col.get().await().toObjects(CloudEggSale::class.java)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, col.path, auth)
            throw e
        }
    }

    suspend fun upsertTraderPayment(payment: TraderPaymentEntity) {
        val uid = requireUserId()
        val docRef = db.collection("users").document(uid).collection("trader_payments").document("pay_${payment.id}")
        try {
            val existing = docRef.get().await()
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "localId" to payment.id,
                "traderName" to payment.traderName.ifBlank { "Trader" }.take(100),
                "dateEpochDay" to payment.dateEpochDay,
                "amountInr" to payment.amountInr,
                "notes" to payment.notes.take(500),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existing.exists() && existing.getTimestamp("createdAt") != null) {
                docRef.update(payload).await()
            } else {
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path, auth)
            throw e
        }
    }

    suspend fun fetchTraderPayments(): List<CloudTraderPayment> {
        val uid = requireUserId()
        val col = db.collection("users").document(uid).collection("trader_payments")
        return try {
            col.get().await().toObjects(CloudTraderPayment::class.java)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, col.path, auth)
            throw e
        }
    }

    suspend fun upsertExpense(expense: ExpenseEntity) {
        val uid = requireUserId()
        val docRef = db.collection("users").document(uid).collection("expenses").document("exp_${expense.id}")
        try {
            val existing = docRef.get().await()
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "localId" to expense.id,
                "dateEpochDay" to expense.dateEpochDay,
                "category" to expense.category.take(40),
                "amountInr" to expense.amountInr,
                "feedBagsPurchased" to expense.feedBagsPurchased,
                "feedType" to expense.feedType.take(80),
                "description" to expense.description.take(500),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existing.exists() && existing.getTimestamp("createdAt") != null) {
                docRef.update(payload).await()
            } else {
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path, auth)
            throw e
        }
    }

    suspend fun deleteExpense(localId: Long) {
        val uid = requireUserId()
        val docRef = db.collection("users").document(uid).collection("expenses").document("exp_$localId")
        try {
            docRef.delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path, auth)
            throw e
        }
    }

    suspend fun fetchExpenses(): List<CloudExpense> {
        val uid = requireUserId()
        val col = db.collection("users").document(uid).collection("expenses")
        return try {
            col.get().await().toObjects(CloudExpense::class.java)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, col.path, auth)
            throw e
        }
    }

    suspend fun upsertVaccination(vac: VaccinationEntity) {
        val uid = requireUserId()
        val docRef = db.collection("users").document(uid).collection("vaccinations").document("vac_${vac.id}")
        try {
            val existing = docRef.get().await()
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "localId" to vac.id,
                "shedId" to vac.shedId,
                "title" to vac.title.ifBlank { "Vaccine" }.take(150),
                "vaccineDetails" to vac.vaccineDetails.take(500),
                "dueDateEpochDay" to vac.dueDateEpochDay,
                "targetWeek" to vac.targetWeek.toLong(),
                "isCompleted" to vac.isCompleted,
                "isCustom" to vac.isCustom,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existing.exists() && existing.getTimestamp("createdAt") != null) {
                docRef.update(payload).await()
            } else {
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path, auth)
            throw e
        }
    }

    suspend fun fetchVaccinations(): List<CloudVaccination> {
        val uid = requireUserId()
        val col = db.collection("users").document(uid).collection("vaccinations")
        return try {
            col.get().await().toObjects(CloudVaccination::class.java)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, col.path, auth)
            throw e
        }
    }

    suspend fun deleteFeedTx(localId: Long) {
        val uid = requireUserId()
        val docRef = db.collection("users").document(uid).collection("feed_tx").document("ftx_$localId")
        try {
            docRef.delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path, auth)
            throw e
        }
    }

    suspend fun deleteVaccination(localId: Long) {
        val uid = requireUserId()
        val docRef = db.collection("users").document(uid).collection("vaccinations").document("vac_$localId")
        try {
            docRef.delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path, auth)
            throw e
        }
    }

    suspend fun fetchFarmProfile(): Pair<String, String>? {
        val uid = requireUserId()
        val docRef = db.collection("users").document(uid)
        return try {
            val snap = docRef.get().await()
            if (snap.exists()) {
                val farm = snap.getString("farmName") ?: ""
                val owner = snap.getString("ownerName") ?: ""
                farm to owner
            } else null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docRef.path, auth)
            throw e
        }
    }
}
