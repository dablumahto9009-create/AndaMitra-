package com.example.data.repository

import com.example.data.local.DailyLogEntity
import com.example.data.local.EggSaleEntity
import com.example.data.local.ExpenseCategory
import com.example.data.local.ExpenseEntity
import com.example.data.local.FarmDao
import com.example.data.local.FeedStockTransactionEntity
import com.example.data.local.LayerBreed
import com.example.data.local.ShedEntity
import com.example.data.local.TraderPaymentEntity
import com.example.data.local.VaccinationEntity
import com.example.domain.EggMath
import kotlinx.coroutines.flow.Flow

class FarmRepository(private val dao: FarmDao) {
    val sheds: Flow<List<ShedEntity>> = dao.observeSheds()
    val dailyLogs: Flow<List<DailyLogEntity>> = dao.observeDailyLogs()
    val feedTransactions: Flow<List<FeedStockTransactionEntity>> = dao.observeFeedTransactions()
    val totalFeedKg: Flow<Double> = dao.observeTotalFeedKg()
    val eggSales: Flow<List<EggSaleEntity>> = dao.observeEggSales()
    val traderPayments: Flow<List<TraderPaymentEntity>> = dao.observeTraderPayments()
    val expenses: Flow<List<ExpenseEntity>> = dao.observeExpenses()
    val vaccinations: Flow<List<VaccinationEntity>> = dao.observeVaccinations()

    suspend fun createShedWithVaccines(
        name: String,
        breed: LayerBreed,
        hatchDateEpochDay: Long,
        initialBirds: Int,
        birdCostInr: Double
    ): Long {
        val shedId = dao.insertShed(
            ShedEntity(
                name = name.trim(),
                breed = breed.name,
                hatchDateEpochDay = hatchDateEpochDay,
                initialBirds = initialBirds,
                currentLiveBirds = initialBirds,
                birdPurchaseCostInr = birdCostInr
            )
        )
        val vaccines = EggMath.generateStandardVaccines(shedId, hatchDateEpochDay)
        dao.insertVaccinations(vaccines)
        return shedId
    }

    suspend fun deleteShed(shed: ShedEntity) = dao.deleteShedCascade(shed)

    suspend fun recordDailyLog(log: DailyLogEntity): Long = dao.recordDailyLogWithSideEffects(log)

    suspend fun deleteDailyLog(logId: Long) = dao.deleteDailyLogWithRevert(logId)

    suspend fun addFeedStock(dateEpochDay: Long, feedType: String, bags: Double, notes: String) {
        if (bags <= 0.0) return
        dao.insertFeedTransaction(
            FeedStockTransactionEntity(
                dateEpochDay = dateEpochDay,
                feedType = feedType.ifBlank { "Layer Mash" },
                deltaKg = bags * EggMath.KG_PER_BAG,
                notes = notes.ifBlank { "Manual Stock Added ($bags bags)" }
            )
        )
    }

    suspend fun recordSale(sale: EggSaleEntity): Long = dao.insertEggSale(sale)

    suspend fun deleteSale(saleId: Long) = dao.deleteEggSaleById(saleId)

    suspend fun recordTraderPayment(
        traderName: String,
        amountInr: Double,
        dateEpochDay: Long,
        notes: String
    ) = dao.recordTraderPaymentAndSettle(traderName, amountInr, dateEpochDay, notes)

    suspend fun recordExpense(expense: ExpenseEntity): Long = dao.recordExpenseWithFeedAutoAdd(expense)

    suspend fun deleteExpense(expenseId: Long) = dao.deleteExpenseWithFeedRevert(expenseId)

    suspend fun addCustomVaccination(
        shedId: Long,
        title: String,
        details: String,
        dueDateEpochDay: Long
    ) {
        val shed = dao.getShedById(shedId)
        val week = if (shed != null) {
            EggMath.ageWeeksAndDays(shed.hatchDateEpochDay, dueDateEpochDay).first
        } else 0
        dao.insertVaccination(
            VaccinationEntity(
                shedId = shedId,
                title = title.trim(),
                vaccineDetails = details.trim(),
                dueDateEpochDay = dueDateEpochDay,
                targetWeek = week,
                isCompleted = false,
                isCustom = true
            )
        )
    }

    suspend fun toggleVaccinationDone(v: VaccinationEntity) {
        val newDone = !v.isCompleted
        dao.updateVaccination(
            v.copy(
                isCompleted = newDone,
                completedDateEpochDay = if (newDone) EggMath.todayEpochDay() else null
            )
        )
    }

    suspend fun deleteVaccination(id: Long) = dao.deleteVaccinationById(id)

    /**
     * Populates realistic demo farm data ONLY when the user explicitly clicks "Explore with Demo Farm Data".
     */
    suspend fun loadDemoFarmData() {
        val today = EggMath.todayEpochDay()
        // Shed 1: 28 weeks old BV-300 (peak lay ~93%)
        val shed1Id = createShedWithVaccines(
            name = "Shed 1 (Peak BV-300)",
            breed = LayerBreed.BV300,
            hatchDateEpochDay = today - (28 * 7 + 3),
            initialBirds = 5000,
            birdCostInr = 1150000.0
        )
        // Shed 2: 21 weeks old Lohmann Brown (ramping up ~74%)
        val shed2Id = createShedWithVaccines(
            name = "Shed 2 (Young Lohmann)",
            breed = LayerBreed.LOHMANN_BROWN,
            hatchDateEpochDay = today - (21 * 7 + 1),
            initialBirds = 3000,
            birdCostInr = 720000.0
        )

        // Add Godam Opening Feed Purchase Expense (45 bags -> 2250 kg)
        recordExpense(
            ExpenseEntity(
                dateEpochDay = today - 14,
                shedId = null,
                category = ExpenseCategory.FEED.name,
                amountInr = 74250.0,
                feedBagsPurchased = 45.0,
                feedType = "Layer Mash Phase-1",
                description = "Godam Feed Lot #1 (45 bags)"
            )
        )
        recordExpense(
            ExpenseEntity(
                dateEpochDay = today - 5,
                shedId = null,
                category = ExpenseCategory.ELECTRICITY.name,
                amountInr = 6800.0,
                description = "Shed Cooling & Lighting Bill"
            )
        )
        recordExpense(
            ExpenseEntity(
                dateEpochDay = today - 3,
                shedId = null,
                category = ExpenseCategory.LABOR.name,
                amountInr = 18000.0,
                description = "Monthly Shed Staff Wages"
            )
        )
        recordExpense(
            ExpenseEntity(
                dateEpochDay = today - 2,
                shedId = shed1Id,
                category = ExpenseCategory.MEDICINE.name,
                amountInr = 3400.0,
                description = "Calcium Liquid + Electrolytes"
            )
        )

        // Generate 14 days of logs including today
        for (daysAgo in 13 downTo 0) {
            val d = today - daysAgo
            val s1Eggs = 4580 + ((13 - daysAgo) * 12) % 90
            recordDailyLog(
                DailyLogEntity(
                    shedId = shed1Id,
                    dateEpochDay = d,
                    goodEggsTotal = s1Eggs,
                    crackedEggs = 18,
                    smallEggs = 12,
                    feedBagsConsumed = 11.2,
                    mortalityCount = if (daysAgo % 4 == 0) 1 else 0,
                    waterLiters = 1150.0,
                    notes = if (daysAgo == 0) "Morning collection complete" else ""
                )
            )
            val s2Eggs = 1950 + ((13 - daysAgo) * 35)
            recordDailyLog(
                DailyLogEntity(
                    shedId = shed2Id,
                    dateEpochDay = d,
                    goodEggsTotal = s2Eggs,
                    crackedEggs = 10,
                    smallEggs = 65,
                    feedBagsConsumed = 6.3,
                    mortalityCount = if (daysAgo % 6 == 0) 1 else 0,
                    waterLiters = 620.0,
                    notes = ""
                )
            )
        }

        // Egg sales with realistic Trader Udhaar Khata
        recordSale(
            EggSaleEntity(
                dateEpochDay = today - 2,
                traderName = "Sharma Egg Traders",
                traderPhone = "9876543210",
                eggGrade = "STANDARD",
                petiCount = 24,
                trayCount = 0,
                looseCount = 0,
                totalEggs = 24 * 210,
                rateType = "PER_TRAY",
                rateInr = 165.0,
                totalBillInr = 24 * 7 * 165.0,
                amountPaidInr = 18000.0,
                notes = "Mandi Morning Lot"
            )
        )
        recordSale(
            EggSaleEntity(
                dateEpochDay = today - 1,
                traderName = "Gupta Poultry Mandi",
                traderPhone = "9811223344",
                eggGrade = "STANDARD",
                petiCount = 18,
                trayCount = 3,
                looseCount = 0,
                totalEggs = (18 * 210) + (3 * 30),
                rateType = "PER_TRAY",
                rateInr = 168.0,
                totalBillInr = (18 * 7 + 3) * 168.0,
                amountPaidInr = 15000.0,
                notes = "Part payment via UPI"
            )
        )
    }

    suspend fun getShedById(id: Long): ShedEntity? = dao.getShedById(id)
    suspend fun getDailyLogById(id: Long): DailyLogEntity? = dao.getDailyLogById(id)
    suspend fun getFeedTxByLogId(logId: Long): FeedStockTransactionEntity? = dao.getFeedTxByLogId(logId)
    suspend fun getFeedTxByExpenseId(expenseId: Long): FeedStockTransactionEntity? = dao.getFeedTxByExpenseId(expenseId)
    suspend fun getLatestTraderPayment(): TraderPaymentEntity? = dao.getLatestTraderPayment()
    suspend fun getAllSheds(): List<ShedEntity> = dao.getAllSheds()
    suspend fun getAllDailyLogs(): List<DailyLogEntity> = dao.getAllDailyLogs()
    suspend fun getAllFeedTransactions(): List<FeedStockTransactionEntity> = dao.getAllFeedTransactions()
    suspend fun getAllEggSales(): List<EggSaleEntity> = dao.getAllEggSales()
    suspend fun getAllTraderPayments(): List<TraderPaymentEntity> = dao.getAllTraderPayments()
    suspend fun getAllExpenses(): List<ExpenseEntity> = dao.getAllExpenses()
    suspend fun getAllVaccinations(): List<VaccinationEntity> = dao.getAllVaccinations()

    suspend fun upsertShedDirect(shed: ShedEntity) { dao.insertShed(shed) }
    suspend fun upsertDailyLogDirect(log: DailyLogEntity) { dao.insertDailyLog(log) }
    suspend fun upsertFeedTxDirect(tx: FeedStockTransactionEntity) { dao.insertFeedTransaction(tx) }
    suspend fun upsertEggSaleDirect(sale: EggSaleEntity) { dao.insertEggSale(sale) }
    suspend fun upsertTraderPaymentDirect(payment: TraderPaymentEntity) { dao.insertTraderPayment(payment) }
    suspend fun upsertExpenseDirect(expense: ExpenseEntity) { dao.insertExpense(expense) }
    suspend fun upsertVaccinationDirect(vac: VaccinationEntity) { dao.insertVaccination(vac) }
}
