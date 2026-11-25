package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.AiAdvisoryResponse
import com.example.data.ai.AiRepository
import com.example.data.ai.OfflineFarmBrain
import com.example.data.ai.ParsedQuickLog
import com.example.data.firebase.CloudSyncRepository
import com.example.data.firebase.authStateFlow
import com.example.data.local.DailyLogEntity
import com.example.data.local.EggGrade
import com.example.data.local.EggSaleEntity
import com.example.data.local.ExpenseCategory
import com.example.data.local.ExpenseEntity
import com.example.data.local.FeedStockTransactionEntity
import com.example.data.local.LayerBreed
import com.example.data.local.PreferencesManager
import com.example.data.local.RateType
import com.example.data.local.ShedEntity
import com.example.data.local.TraderPaymentEntity
import com.example.data.local.UserPrefs
import com.example.data.local.VaccinationEntity
import com.example.data.repository.FarmRepository
import com.example.domain.BackupExporter
import com.example.domain.EggMath
import com.example.i18n.AppLanguage
import com.example.i18n.AppStrings
import com.example.i18n.stringsFor
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AiChatMessage(
    val id: Long = System.nanoTime(),
    val isUser: Boolean,
    val text: String,
    val parsedLog: ParsedQuickLog? = null,
    val logSaved: Boolean = false,
    val advisoryResponse: AiAdvisoryResponse? = null
)

data class TraderSummary(
    val traderName: String,
    val phone: String,
    val totalBilledInr: Double,
    val totalPaidInr: Double,
    val pendingUdhaarInr: Double,
    val salesCount: Int
)

data class FarmUiState(
    val prefs: UserPrefs = UserPrefs(),
    val prefsLoaded: Boolean = false,
    val isLocked: Boolean = false,
    val isGoogleSignedIn: Boolean = false,
    val firebaseUserEmail: String? = null,
    val firebaseUserName: String? = null,
    val isSyncingCloud: Boolean = false,
    val lastSyncMessage: String? = null,
    val sheds: List<ShedEntity> = emptyList(),
    val selectedShedId: Long? = null, // null = All Sheds Combined
    val dailyLogs: List<DailyLogEntity> = emptyList(),
    val feedTransactions: List<FeedStockTransactionEntity> = emptyList(),
    val totalFeedKg: Double = 0.0,
    val eggSales: List<EggSaleEntity> = emptyList(),
    val traderPayments: List<TraderPaymentEntity> = emptyList(),
    val expenses: List<ExpenseEntity> = emptyList(),
    val vaccinations: List<VaccinationEntity> = emptyList(),
    val kpis: EggMath.DashboardKpis = EggMath.computeDashboardKpis(
        emptyList(), emptyList(), emptyList(), emptyList(), null
    ),
    val traderSummaries: List<TraderSummary> = emptyList(),
    val aiMessages: List<AiChatMessage> = emptyList(),
    val isAiLoading: Boolean = false
) {
    val strings: AppStrings get() = stringsFor(prefs.language)
    val totalFeedBags: Double get() = totalFeedKg / EggMath.KG_PER_BAG
    val isLowFeedStock: Boolean get() = sheds.isNotEmpty() && totalFeedBags < EggMath.LOW_FEED_ALERT_BAGS
    val totalMarketUdhaar: Double get() = traderSummaries.sumOf { it.pendingUdhaarInr }
}

private data class LocalRuntimeState(
    val prefsLoaded: Boolean = false,
    val isLocked: Boolean = false,
    val lockInitialized: Boolean = false,
    val selectedShedId: Long? = null,
    val aiMessages: List<AiChatMessage> = emptyList(),
    val isAiLoading: Boolean = false,
    val isSyncingCloud: Boolean = false,
    val lastSyncMessage: String? = null
)

class FarmViewModel(
    private val prefsManager: PreferencesManager,
    private val repository: FarmRepository,
    private val cloudSync: CloudSyncRepository,
    private val aiRepository: AiRepository,
    private val auth: FirebaseAuth = Firebase.auth
) : ViewModel() {

    private val runtimeState = MutableStateFlow(LocalRuntimeState())

    private val coreDataFlow = combine(
        repository.sheds,
        repository.dailyLogs,
        repository.feedTransactions,
        repository.totalFeedKg,
        repository.eggSales
    ) { sheds, logs, feedTx, feedKg, sales ->
        CoreDataBundle(sheds, logs, feedTx, feedKg, sales)
    }

    private val opsDataFlow = combine(
        repository.traderPayments,
        repository.expenses,
        repository.vaccinations
    ) { payments, expenses, vaccines ->
        OpsDataBundle(payments, expenses, vaccines)
    }

    private val authFlow = auth.authStateFlow().onStart { emit(auth.currentUser) }

    val uiState: StateFlow<FarmUiState> = combine(
        prefsManager.prefsFlow,
        coreDataFlow,
        opsDataFlow,
        runtimeState,
        authFlow
    ) { prefs, core, ops, rt, user ->
        if (!rt.lockInitialized) {
            val shouldLockOnLaunch = prefs.onboardingCompleted && prefs.mpinEnabled && prefs.mpin.length == 4
            runtimeState.update {
                it.copy(
                    prefsLoaded = true,
                    lockInitialized = true,
                    isLocked = shouldLockOnLaunch
                )
            }
        }

        val validSelectedShed = if (rt.selectedShedId != null && core.sheds.none { it.id == rt.selectedShedId }) {
            null
        } else rt.selectedShedId

        val kpis = EggMath.computeDashboardKpis(
            sheds = core.sheds,
            logs = core.logs,
            sales = core.sales,
            expenses = ops.expenses,
            selectedShedId = validSelectedShed
        )

        val traderSummaries = core.sales
            .groupBy { it.traderName.trim().ifBlank { "Cash / Walk-in" } }
            .map { (name, list) ->
                val billed = list.sumOf { it.totalBillInr }
                val paid = list.sumOf { it.amountPaidInr }
                val phone = list.firstOrNull { it.traderPhone.isNotBlank() }?.traderPhone ?: ""
                TraderSummary(
                    traderName = name,
                    phone = phone,
                    totalBilledInr = billed,
                    totalPaidInr = paid,
                    pendingUdhaarInr = (billed - paid).coerceAtLeast(0.0),
                    salesCount = list.size
                )
            }
            .sortedByDescending { it.pendingUdhaarInr }

        FarmUiState(
            prefs = prefs,
            prefsLoaded = true,
            isLocked = if (!rt.lockInitialized) {
                prefs.onboardingCompleted && prefs.mpinEnabled && prefs.mpin.length == 4
            } else rt.isLocked,
            isGoogleSignedIn = user != null,
            firebaseUserEmail = user?.email,
            firebaseUserName = user?.displayName,
            isSyncingCloud = rt.isSyncingCloud,
            lastSyncMessage = rt.lastSyncMessage,
            sheds = core.sheds,
            selectedShedId = validSelectedShed,
            dailyLogs = core.logs,
            feedTransactions = core.feedTx,
            totalFeedKg = core.feedKg.coerceAtLeast(0.0),
            eggSales = core.sales,
            traderPayments = ops.payments,
            expenses = ops.expenses,
            vaccinations = ops.vaccinations,
            kpis = kpis,
            traderSummaries = traderSummaries,
            aiMessages = rt.aiMessages,
            isAiLoading = rt.isAiLoading
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = FarmUiState()
    )

    // --- Cloud Auto-Sync Helper (strictly gated on auth.currentUser != null) ---
    private fun launchCloudTask(block: suspend () -> Unit) {
        if (auth.currentUser == null) return
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Offline-first inside the shed: log cloud sync error without disrupting local work
                Log.w(TAG, "Background cloud sync deferred (likely offline): ${e.localizedMessage}")
            }
        }
    }

    fun onGoogleSignInCompleted(user: FirebaseUser?, farmNameHint: String? = null, ownerNameHint: String? = null) {
        viewModelScope.launch {
            prefsManager.setGoogleLinked(true)
            val currentPrefs = uiState.value.prefs
            val resolvedFarm = farmNameHint?.takeIf { it.isNotBlank() } ?: currentPrefs.farmName
            val resolvedOwner = ownerNameHint?.takeIf { it.isNotBlank() }
                ?: currentPrefs.ownerName.ifBlank { user?.displayName.orEmpty() }
            if (resolvedFarm != currentPrefs.farmName || resolvedOwner != currentPrefs.ownerName) {
                prefsManager.setFarmProfile(resolvedFarm, resolvedOwner)
            }
            syncBidirectionalInternal()
        }
    }

    fun onGoogleSignedOut() {
        viewModelScope.launch {
            prefsManager.setGoogleLinked(false)
            runtimeState.update { it.copy(isSyncingCloud = false, lastSyncMessage = null) }
        }
    }

    fun syncNow() {
        if (auth.currentUser == null) return
        viewModelScope.launch {
            syncBidirectionalInternal()
        }
    }

    private suspend fun syncBidirectionalInternal() {
        if (auth.currentUser == null) return
        runtimeState.update { it.copy(isSyncingCloud = true) }
        try {
            // 1. Pull cloud data if phone switched / local DB is missing cloud records
            val localShedIds = repository.getAllSheds().map { it.id }.toSet()
            val cloudSheds = cloudSync.fetchSheds()
            if (localShedIds.isEmpty() && cloudSheds.isNotEmpty()) {
                cloudSync.fetchFarmProfile()?.let { (cloudFarm, cloudOwner) ->
                    if (cloudFarm.isNotBlank()) {
                        prefsManager.setFarmProfile(cloudFarm, cloudOwner)
                    }
                }
            }
            cloudSheds.filter { it.localId > 0 && it.localId !in localShedIds }.forEach { cs ->
                repository.upsertShedDirect(
                    ShedEntity(
                        id = cs.localId,
                        name = cs.name,
                        breed = cs.breed,
                        hatchDateEpochDay = cs.hatchDateEpochDay,
                        initialBirds = cs.initialBirds.toInt(),
                        currentLiveBirds = cs.currentLiveBirds.toInt(),
                        birdPurchaseCostInr = cs.birdPurchaseCostInr,
                        isActive = cs.isActive
                    )
                )
            }

            val localLogIds = repository.getAllDailyLogs().map { it.id }.toSet()
            cloudSync.fetchDailyLogs().filter { it.localId > 0 && it.localId !in localLogIds }.forEach { cl ->
                repository.upsertDailyLogDirect(
                    DailyLogEntity(
                        id = cl.localId,
                        shedId = cl.shedId,
                        dateEpochDay = cl.dateEpochDay,
                        goodEggsTotal = cl.goodEggsTotal.toInt(),
                        crackedEggs = cl.crackedEggs.toInt(),
                        smallEggs = cl.smallEggs.toInt(),
                        feedBagsConsumed = cl.feedBagsConsumed,
                        mortalityCount = cl.mortalityCount.toInt(),
                        waterLiters = cl.waterLiters,
                        notes = cl.notes
                    )
                )
            }

            val localFeedIds = repository.getAllFeedTransactions().map { it.id }.toSet()
            cloudSync.fetchFeedTx().filter { it.localId > 0 && it.localId !in localFeedIds }.forEach { cf ->
                repository.upsertFeedTxDirect(
                    FeedStockTransactionEntity(
                        id = cf.localId,
                        dateEpochDay = cf.dateEpochDay,
                        feedType = cf.feedType,
                        deltaKg = cf.deltaKg,
                        costInr = cf.costInr,
                        notes = cf.notes
                    )
                )
            }

            val localSaleIds = repository.getAllEggSales().map { it.id }.toSet()
            cloudSync.fetchEggSales().filter { it.localId > 0 && it.localId !in localSaleIds }.forEach { cs ->
                repository.upsertEggSaleDirect(
                    EggSaleEntity(
                        id = cs.localId,
                        dateEpochDay = cs.dateEpochDay,
                        traderName = cs.traderName,
                        traderPhone = cs.traderPhone,
                        eggGrade = cs.eggGrade,
                        petiCount = cs.petiCount.toInt(),
                        trayCount = cs.trayCount.toInt(),
                        looseCount = cs.looseCount.toInt(),
                        totalEggs = cs.totalEggs.toInt(),
                        rateType = cs.rateType,
                        rateInr = cs.rateInr,
                        totalBillInr = cs.totalBillInr,
                        amountPaidInr = cs.amountPaidInr,
                        notes = cs.notes
                    )
                )
            }

            val localPayIds = repository.getAllTraderPayments().map { it.id }.toSet()
            cloudSync.fetchTraderPayments().filter { it.localId > 0 && it.localId !in localPayIds }.forEach { cp ->
                repository.upsertTraderPaymentDirect(
                    TraderPaymentEntity(
                        id = cp.localId,
                        traderName = cp.traderName,
                        dateEpochDay = cp.dateEpochDay,
                        amountInr = cp.amountInr,
                        notes = cp.notes
                    )
                )
            }

            val localExpIds = repository.getAllExpenses().map { it.id }.toSet()
            cloudSync.fetchExpenses().filter { it.localId > 0 && it.localId !in localExpIds }.forEach { ce ->
                repository.upsertExpenseDirect(
                    ExpenseEntity(
                        id = ce.localId,
                        dateEpochDay = ce.dateEpochDay,
                        category = ce.category,
                        amountInr = ce.amountInr,
                        feedBagsPurchased = ce.feedBagsPurchased,
                        feedType = ce.feedType,
                        description = ce.description
                    )
                )
            }

            val localVacIds = repository.getAllVaccinations().map { it.id }.toSet()
            cloudSync.fetchVaccinations().filter { it.localId > 0 && it.localId !in localVacIds }.forEach { cv ->
                repository.upsertVaccinationDirect(
                    VaccinationEntity(
                        id = cv.localId,
                        shedId = cv.shedId,
                        title = cv.title,
                        vaccineDetails = cv.vaccineDetails,
                        dueDateEpochDay = cv.dueDateEpochDay,
                        targetWeek = cv.targetWeek.toInt(),
                        isCompleted = cv.isCompleted,
                        isCustom = cv.isCustom
                    )
                )
            }

            // 2. Push local Room records to cloud
            val p = uiState.value.prefs
            cloudSync.upsertFarmProfile(p.farmName, p.ownerName, p.language.code)
            repository.getAllSheds().forEach { cloudSync.upsertShed(it) }
            repository.getAllDailyLogs().forEach { cloudSync.upsertDailyLog(it) }
            repository.getAllFeedTransactions().forEach { cloudSync.upsertFeedTx(it) }
            repository.getAllEggSales().forEach { cloudSync.upsertEggSale(it) }
            repository.getAllTraderPayments().forEach { cloudSync.upsertTraderPayment(it) }
            repository.getAllExpenses().forEach { cloudSync.upsertExpense(it) }
            repository.getAllVaccinations().forEach { cloudSync.upsertVaccination(it) }

            runtimeState.update {
                it.copy(
                    isSyncingCloud = false,
                    lastSyncMessage = uiState.value.strings.syncSuccessMsg
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Cloud sync failed: ${e.localizedMessage}", e)
            runtimeState.update {
                it.copy(
                    isSyncingCloud = false,
                    lastSyncMessage = e.localizedMessage ?: "Sync paused (offline)"
                )
            }
        }
    }

    // --- Onboarding, Language & MPIN ---
    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            prefsManager.setLanguage(language)
            val p = uiState.value.prefs
            launchCloudTask { cloudSync.upsertFarmProfile(p.farmName, p.ownerName, language.code) }
        }
    }

    fun setFarmProfile(farmName: String, ownerName: String) {
        viewModelScope.launch {
            prefsManager.setFarmProfile(farmName, ownerName)
            val lang = uiState.value.prefs.language.code
            launchCloudTask { cloudSync.upsertFarmProfile(farmName, ownerName, lang) }
        }
    }

    fun completeOnboardingWithMpin(mpin: String) {
        viewModelScope.launch {
            prefsManager.setMpinAndCompleteOnboarding(mpin)
            runtimeState.update { it.copy(isLocked = false, lockInitialized = true) }
        }
    }

    fun verifyMpin(entered: String): Boolean {
        val ok = entered == uiState.value.prefs.mpin
        if (ok) {
            runtimeState.update { it.copy(isLocked = false) }
        }
        return ok
    }

    fun lockAppNow() {
        if (uiState.value.prefs.mpinEnabled && uiState.value.prefs.mpin.length == 4) {
            runtimeState.update { it.copy(isLocked = true) }
        }
    }

    fun updateMpin(newMpin: String, enabled: Boolean) {
        viewModelScope.launch { prefsManager.updateMpin(newMpin, enabled) }
    }

    fun saveOptionalGeminiKeyNote(note: String) {
        viewModelScope.launch { prefsManager.setOptionalGeminiKeyNote(note) }
    }

    // --- Shed Selection & Management ---
    fun selectShedFilter(shedId: Long?) {
        runtimeState.update { it.copy(selectedShedId = shedId) }
    }

    fun addShed(
        name: String,
        breed: LayerBreed,
        hatchDateEpochDay: Long,
        initialBirds: Int,
        birdCostInr: Double
    ) {
        viewModelScope.launch {
            val newId = repository.createShedWithVaccines(
                name = name,
                breed = breed,
                hatchDateEpochDay = hatchDateEpochDay,
                initialBirds = initialBirds,
                birdCostInr = birdCostInr
            )
            if (uiState.value.sheds.isEmpty()) {
                runtimeState.update { it.copy(selectedShedId = newId) }
            }
            launchCloudTask {
                repository.getShedById(newId)?.let { cloudSync.upsertShed(it) }
                repository.getAllVaccinations().filter { it.shedId == newId }.forEach {
                    cloudSync.upsertVaccination(it)
                }
            }
        }
    }

    fun deleteShed(shed: ShedEntity) {
        viewModelScope.launch {
            val vacIds = repository.getAllVaccinations().filter { it.shedId == shed.id }.map { it.id }
            val logIds = repository.getAllDailyLogs().filter { it.shedId == shed.id }.map { it.id }
            repository.deleteShed(shed)
            launchCloudTask {
                cloudSync.deleteShed(shed.id)
                vacIds.forEach { cloudSync.deleteVaccination(it) }
                logIds.forEach { cloudSync.deleteDailyLog(it) }
            }
        }
    }

    fun loadDemoFarm() {
        viewModelScope.launch {
            repository.loadDemoFarmData()
            launchCloudTask { syncBidirectionalInternal() }
        }
    }

    // --- Daily Log ---
    fun saveDailyLog(
        shedId: Long,
        dateEpochDay: Long,
        goodEggsTotal: Int,
        crackedEggs: Int,
        smallEggs: Int,
        feedBagsConsumed: Double,
        mortalityCount: Int,
        waterLiters: Double,
        notes: String
    ) {
        viewModelScope.launch {
            val logId = repository.recordDailyLog(
                DailyLogEntity(
                    shedId = shedId,
                    dateEpochDay = dateEpochDay,
                    goodEggsTotal = goodEggsTotal,
                    crackedEggs = crackedEggs,
                    smallEggs = smallEggs,
                    feedBagsConsumed = feedBagsConsumed,
                    mortalityCount = mortalityCount,
                    waterLiters = waterLiters,
                    notes = notes.trim()
                )
            )
            launchCloudTask {
                repository.getDailyLogById(logId)?.let { cloudSync.upsertDailyLog(it) }
                repository.getShedById(shedId)?.let { cloudSync.upsertShed(it) }
                repository.getFeedTxByLogId(logId)?.let { cloudSync.upsertFeedTx(it) }
            }
        }
    }

    fun deleteDailyLog(logId: Long) {
        viewModelScope.launch {
            val existing = repository.getDailyLogById(logId)
            val feedTx = repository.getFeedTxByLogId(logId)
            repository.deleteDailyLog(logId)
            launchCloudTask {
                cloudSync.deleteDailyLog(logId)
                if (feedTx != null) cloudSync.deleteFeedTx(feedTx.id)
                if (existing != null) {
                    repository.getShedById(existing.shedId)?.let { cloudSync.upsertShed(it) }
                }
            }
        }
    }

    // --- Feed Godam & Expenses ---
    fun addFeedStockManually(dateEpochDay: Long, feedType: String, bags: Double, notes: String) {
        viewModelScope.launch {
            repository.addFeedStock(dateEpochDay, feedType, bags, notes)
            launchCloudTask {
                repository.getAllFeedTransactions().firstOrNull()?.let { cloudSync.upsertFeedTx(it) }
            }
        }
    }

    fun recordExpense(
        dateEpochDay: Long,
        shedId: Long?,
        category: ExpenseCategory,
        amountInr: Double,
        feedBagsPurchased: Double,
        feedType: String,
        description: String
    ) {
        viewModelScope.launch {
            val expense = ExpenseEntity(
                dateEpochDay = dateEpochDay,
                shedId = shedId,
                category = category.name,
                amountInr = amountInr,
                feedBagsPurchased = if (category == ExpenseCategory.FEED) feedBagsPurchased else 0.0,
                feedType = feedType,
                description = description.trim()
            )
            val expId = repository.recordExpense(expense)
            launchCloudTask {
                cloudSync.upsertExpense(expense.copy(id = expId))
                repository.getFeedTxByExpenseId(expId)?.let { cloudSync.upsertFeedTx(it) }
            }
        }
    }

    fun deleteExpense(expenseId: Long) {
        viewModelScope.launch {
            val feedTx = repository.getFeedTxByExpenseId(expenseId)
            repository.deleteExpense(expenseId)
            launchCloudTask {
                cloudSync.deleteExpense(expenseId)
                if (feedTx != null) cloudSync.deleteFeedTx(feedTx.id)
            }
        }
    }

    // --- Egg Sales & Udhaar Khata ---
    fun recordEggSale(
        dateEpochDay: Long,
        traderName: String,
        traderPhone: String,
        eggGrade: EggGrade,
        peti: Int,
        trays: Int,
        loose: Int,
        rateType: RateType,
        rateInr: Double,
        amountPaidInr: Double,
        notes: String
    ) {
        val totalEggs = EggMath.toEggs(peti, trays, loose)
        val totalBill = when (rateType) {
            RateType.PER_TRAY -> (totalEggs / EggMath.EGGS_PER_TRAY.toDouble()) * rateInr
            RateType.PER_PETI -> (totalEggs / EggMath.EGGS_PER_PETI.toDouble()) * rateInr
        }
        viewModelScope.launch {
            val sale = EggSaleEntity(
                dateEpochDay = dateEpochDay,
                traderName = traderName.trim().ifBlank { "Cash Sale" },
                traderPhone = traderPhone.trim(),
                eggGrade = eggGrade.name,
                petiCount = peti,
                trayCount = trays,
                looseCount = loose,
                totalEggs = totalEggs,
                rateType = rateType.name,
                rateInr = rateInr,
                totalBillInr = totalBill,
                amountPaidInr = amountPaidInr.coerceAtMost(totalBill),
                notes = notes.trim()
            )
            val saleId = repository.recordSale(sale)
            launchCloudTask { cloudSync.upsertEggSale(sale.copy(id = saleId)) }
        }
    }

    fun deleteSale(saleId: Long) {
        viewModelScope.launch {
            repository.deleteSale(saleId)
            launchCloudTask { cloudSync.deleteEggSale(saleId) }
        }
    }

    fun recordTraderPayment(traderName: String, amountInr: Double, notes: String) {
        viewModelScope.launch {
            repository.recordTraderPayment(
                traderName = traderName,
                amountInr = amountInr,
                dateEpochDay = EggMath.todayEpochDay(),
                notes = notes.ifBlank { "Payment Received" }
            )
            launchCloudTask {
                repository.getLatestTraderPayment()?.let { cloudSync.upsertTraderPayment(it) }
                repository.getAllEggSales().filter { it.traderName == traderName }.forEach {
                    cloudSync.upsertEggSale(it)
                }
            }
        }
    }

    // --- Vaccinations ---
    fun toggleVaccinationDone(v: VaccinationEntity) {
        viewModelScope.launch {
            repository.toggleVaccinationDone(v)
            val updated = v.copy(isCompleted = !v.isCompleted)
            launchCloudTask { cloudSync.upsertVaccination(updated) }
        }
    }

    fun addCustomVaccination(shedId: Long, title: String, details: String, dueDateEpochDay: Long) {
        viewModelScope.launch {
            repository.addCustomVaccination(shedId, title, details, dueDateEpochDay)
            launchCloudTask {
                repository.getAllVaccinations().maxByOrNull { it.id }?.let { cloudSync.upsertVaccination(it) }
            }
        }
    }

    fun deleteVaccination(id: Long) {
        viewModelScope.launch {
            repository.deleteVaccination(id)
            launchCloudTask { cloudSync.deleteVaccination(id) }
        }
    }

    // --- Backup Generation ---
    fun generateJsonBackup(): String {
        val s = uiState.value
        return BackupExporter.buildJsonBackup(
            farmName = s.prefs.farmName,
            sheds = s.sheds,
            logs = s.dailyLogs,
            feedTx = s.feedTransactions,
            sales = s.eggSales,
            payments = s.traderPayments,
            expenses = s.expenses,
            vaccinations = s.vaccinations
        )
    }

    fun generateCsvBackup(): String {
        val s = uiState.value
        return BackupExporter.buildExcelCsvBackup(
            farmName = s.prefs.farmName,
            sheds = s.sheds,
            logs = s.dailyLogs,
            sales = s.eggSales,
            expenses = s.expenses
        )
    }

    // --- Smart Farm AI Assistant ---
    fun sendLiveDataOrQuickLogQuery(text: String) {
        val state = uiState.value
        val userMsg = AiChatMessage(isUser = true, text = text)
        val reply = OfflineFarmBrain.processInput(
            input = text,
            language = state.prefs.language,
            sheds = state.sheds,
            logs = state.dailyLogs,
            totalFeedKg = state.totalFeedKg,
            sales = state.eggSales,
            expenses = state.expenses,
            vaccinations = state.vaccinations
        )
        val botMsg = AiChatMessage(
            isUser = false,
            text = reply.answerText,
            parsedLog = reply.parsedQuickLog
        )
        runtimeState.update {
            it.copy(aiMessages = it.aiMessages + userMsg + botMsg)
        }
    }

    fun confirmParsedQuickLog(messageId: Long, parsed: ParsedQuickLog) {
        viewModelScope.launch {
            val logId = repository.recordDailyLog(
                DailyLogEntity(
                    shedId = parsed.shedId,
                    dateEpochDay = EggMath.todayEpochDay(),
                    goodEggsTotal = parsed.totalGoodEggs,
                    crackedEggs = parsed.cracked,
                    smallEggs = 0,
                    feedBagsConsumed = parsed.feedBags,
                    mortalityCount = parsed.mortality,
                    notes = "Logged via Farm AI"
                )
            )
            runtimeState.update { rt ->
                rt.copy(
                    aiMessages = rt.aiMessages.map { msg ->
                        if (msg.id == messageId) msg.copy(logSaved = true) else msg
                    }
                )
            }
            launchCloudTask {
                repository.getDailyLogById(logId)?.let { cloudSync.upsertDailyLog(it) }
                repository.getShedById(parsed.shedId)?.let { cloudSync.upsertShed(it) }
                repository.getFeedTxByLogId(logId)?.let { cloudSync.upsertFeedTx(it) }
            }
        }
    }

    fun sendPoultryAdvisoryQuery(question: String) {
        val state = uiState.value
        val userMsg = AiChatMessage(isUser = true, text = question)
        runtimeState.update {
            it.copy(aiMessages = it.aiMessages + userMsg, isAiLoading = true)
        }
        viewModelScope.launch {
            val contextSummary = "${state.sheds.size} sheds, ${state.kpis.liveBirds} live birds, " +
                "${String.format("%.1f", state.kpis.todayLayPct)}% lay today, " +
                "${String.format("%.1f", state.totalFeedBags)} bags in godam" +
                if (state.prefs.optionalGeminiKeyNote.isNotBlank()) ". Farm note: ${state.prefs.optionalGeminiKeyNote}" else ""
            val botMsg = try {
                val advisory = aiRepository.getPoultryAdvisory(
                    question = question,
                    language = state.prefs.language,
                    flockContextSummary = contextSummary
                )
                AiChatMessage(
                    isUser = false,
                    text = advisory.body,
                    advisoryResponse = advisory
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini advisory failed", e)
                AiChatMessage(
                    isUser = false,
                    text = "Unable to reach Gemini AI right now (${e.localizedMessage ?: "Network/Attestation error"}). " +
                        "Live farm data & quick logging remain 100% available offline."
                )
            }
            runtimeState.update {
                it.copy(aiMessages = it.aiMessages + botMsg, isAiLoading = false)
            }
        }
    }

    fun clearAiChat() {
        runtimeState.update { it.copy(aiMessages = emptyList()) }
    }

    private data class CoreDataBundle(
        val sheds: List<ShedEntity>,
        val logs: List<DailyLogEntity>,
        val feedTx: List<FeedStockTransactionEntity>,
        val feedKg: Double,
        val sales: List<EggSaleEntity>
    )

    private data class OpsDataBundle(
        val payments: List<TraderPaymentEntity>,
        val expenses: List<ExpenseEntity>,
        val vaccinations: List<VaccinationEntity>
    )

    private companion object {
        const val TAG = "FarmViewModel"
    }
}
