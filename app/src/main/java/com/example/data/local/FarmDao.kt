package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FarmDao {
    // --- Sheds ---
    @Query("SELECT * FROM sheds ORDER BY id ASC")
    fun observeSheds(): Flow<List<ShedEntity>>

    @Query("SELECT * FROM sheds WHERE id = :shedId LIMIT 1")
    suspend fun getShedById(shedId: Long): ShedEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertShed(shed: ShedEntity): Long

    @Update
    suspend fun updateShed(shed: ShedEntity)

    @Delete
    suspend fun deleteShed(shed: ShedEntity)

    // --- Daily Logs ---
    @Query("SELECT * FROM daily_logs ORDER BY dateEpochDay DESC, id DESC")
    fun observeDailyLogs(): Flow<List<DailyLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDailyLog(log: DailyLogEntity): Long

    @Query("SELECT * FROM daily_logs WHERE id = :logId LIMIT 1")
    suspend fun getDailyLogById(logId: Long): DailyLogEntity?

    @Query("DELETE FROM daily_logs WHERE id = :logId")
    suspend fun deleteDailyLogById(logId: Long)

    // --- Feed Godam Transactions ---
    @Query("SELECT * FROM feed_stock_tx ORDER BY dateEpochDay DESC, id DESC")
    fun observeFeedTransactions(): Flow<List<FeedStockTransactionEntity>>

    @Query("SELECT COALESCE(SUM(deltaKg), 0.0) FROM feed_stock_tx")
    fun observeTotalFeedKg(): Flow<Double>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFeedTransaction(tx: FeedStockTransactionEntity): Long

    @Query("DELETE FROM feed_stock_tx WHERE linkedLogId = :logId")
    suspend fun deleteFeedTxByLogId(logId: Long)

    @Query("DELETE FROM feed_stock_tx WHERE linkedExpenseId = :expenseId")
    suspend fun deleteFeedTxByExpenseId(expenseId: Long)

    @Query("DELETE FROM feed_stock_tx WHERE id = :txId")
    suspend fun deleteFeedTxById(txId: Long)

    // --- Egg Sales & Trader Udhaar ---
    @Query("SELECT * FROM egg_sales ORDER BY dateEpochDay DESC, id DESC")
    fun observeEggSales(): Flow<List<EggSaleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEggSale(sale: EggSaleEntity): Long

    @Update
    suspend fun updateEggSale(sale: EggSaleEntity)

    @Query("SELECT * FROM egg_sales WHERE traderName = :traderName AND totalBillInr > amountPaidInr ORDER BY dateEpochDay ASC, id ASC")
    suspend fun getOpenSalesForTrader(traderName: String): List<EggSaleEntity>

    @Query("DELETE FROM egg_sales WHERE id = :saleId")
    suspend fun deleteEggSaleById(saleId: Long)

    @Query("SELECT * FROM trader_payments ORDER BY dateEpochDay DESC, id DESC")
    fun observeTraderPayments(): Flow<List<TraderPaymentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTraderPayment(payment: TraderPaymentEntity): Long

    // --- Expenses ---
    @Query("SELECT * FROM expenses ORDER BY dateEpochDay DESC, id DESC")
    fun observeExpenses(): Flow<List<ExpenseEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(expense: ExpenseEntity): Long

    @Query("DELETE FROM expenses WHERE id = :expenseId")
    suspend fun deleteExpenseById(expenseId: Long)

    // --- Vaccinations ---
    @Query("SELECT * FROM vaccinations ORDER BY isCompleted ASC, dueDateEpochDay ASC")
    fun observeVaccinations(): Flow<List<VaccinationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVaccination(vaccination: VaccinationEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVaccinations(vaccinations: List<VaccinationEntity>)

    @Update
    suspend fun updateVaccination(vaccination: VaccinationEntity)

    @Query("DELETE FROM vaccinations WHERE id = :id")
    suspend fun deleteVaccinationById(id: Long)

    @Query("DELETE FROM vaccinations WHERE shedId = :shedId")
    suspend fun deleteVaccinationsForShed(shedId: Long)

    @Query("DELETE FROM daily_logs WHERE shedId = :shedId")
    suspend fun deleteLogsForShed(shedId: Long)

    // --- Atomic Composite Operations ---

    @Transaction
    suspend fun recordDailyLogWithSideEffects(log: DailyLogEntity): Long {
        val logId = insertDailyLog(log)
        val shed = getShedById(log.shedId)
        if (shed != null && log.mortalityCount != 0) {
            val updatedBirds = (shed.currentLiveBirds - log.mortalityCount).coerceAtLeast(0)
            updateShed(shed.copy(currentLiveBirds = updatedBirds))
        }
        if (log.feedBagsConsumed > 0.0) {
            insertFeedTransaction(
                FeedStockTransactionEntity(
                    dateEpochDay = log.dateEpochDay,
                    feedType = "Layer Mash",
                    deltaKg = -(log.feedBagsConsumed * 50.0),
                    notes = "Daily feed: ${shed?.name ?: "Shed"}",
                    linkedLogId = logId
                )
            )
        }
        return logId
    }

    @Transaction
    suspend fun deleteDailyLogWithRevert(logId: Long) {
        val existing = getDailyLogById(logId) ?: return
        val shed = getShedById(existing.shedId)
        if (shed != null && existing.mortalityCount != 0) {
            val restored = (shed.currentLiveBirds + existing.mortalityCount).coerceAtMost(shed.initialBirds)
            updateShed(shed.copy(currentLiveBirds = restored))
        }
        deleteFeedTxByLogId(logId)
        deleteDailyLogById(logId)
    }

    @Transaction
    suspend fun recordExpenseWithFeedAutoAdd(expense: ExpenseEntity): Long {
        val expenseId = insertExpense(expense)
        if (expense.category == ExpenseCategory.FEED.name && expense.feedBagsPurchased > 0.0) {
            insertFeedTransaction(
                FeedStockTransactionEntity(
                    dateEpochDay = expense.dateEpochDay,
                    feedType = expense.feedType.ifBlank { "Layer Mash" },
                    deltaKg = expense.feedBagsPurchased * 50.0,
                    costInr = expense.amountInr,
                    notes = expense.description.ifBlank { "Feed Purchase (${expense.feedBagsPurchased} bags)" },
                    linkedExpenseId = expenseId
                )
            )
        }
        return expenseId
    }

    @Transaction
    suspend fun deleteExpenseWithFeedRevert(expenseId: Long) {
        deleteFeedTxByExpenseId(expenseId)
        deleteExpenseById(expenseId)
    }

    @Transaction
    suspend fun recordTraderPaymentAndSettle(
        traderName: String,
        amountInr: Double,
        dateEpochDay: Long,
        notes: String
    ) {
        if (amountInr <= 0.0) return
        insertTraderPayment(
            TraderPaymentEntity(
                traderName = traderName,
                dateEpochDay = dateEpochDay,
                amountInr = amountInr,
                notes = notes
            )
        )
        var remaining = amountInr
        val openSales = getOpenSalesForTrader(traderName)
        for (sale in openSales) {
            if (remaining <= 0.0) break
            val due = (sale.totalBillInr - sale.amountPaidInr).coerceAtLeast(0.0)
            val apply = minOf(due, remaining)
            if (apply > 0.0) {
                updateEggSale(sale.copy(amountPaidInr = sale.amountPaidInr + apply))
                remaining -= apply
            }
        }
    }

    @Transaction
    suspend fun deleteShedCascade(shed: ShedEntity) {
        deleteVaccinationsForShed(shed.id)
        deleteLogsForShed(shed.id)
        deleteShed(shed)
    }

    @Query("SELECT * FROM sheds")
    suspend fun getAllSheds(): List<ShedEntity>

    @Query("SELECT * FROM daily_logs")
    suspend fun getAllDailyLogs(): List<DailyLogEntity>

    @Query("SELECT * FROM feed_stock_tx")
    suspend fun getAllFeedTransactions(): List<FeedStockTransactionEntity>

    @Query("SELECT * FROM egg_sales")
    suspend fun getAllEggSales(): List<EggSaleEntity>

    @Query("SELECT * FROM trader_payments")
    suspend fun getAllTraderPayments(): List<TraderPaymentEntity>

    @Query("SELECT * FROM expenses")
    suspend fun getAllExpenses(): List<ExpenseEntity>

    @Query("SELECT * FROM vaccinations")
    suspend fun getAllVaccinations(): List<VaccinationEntity>

    @Query("SELECT * FROM feed_stock_tx WHERE linkedLogId = :logId LIMIT 1")
    suspend fun getFeedTxByLogId(logId: Long): FeedStockTransactionEntity?

    @Query("SELECT * FROM feed_stock_tx WHERE linkedExpenseId = :expenseId LIMIT 1")
    suspend fun getFeedTxByExpenseId(expenseId: Long): FeedStockTransactionEntity?

    @Query("SELECT * FROM trader_payments ORDER BY id DESC LIMIT 1")
    suspend fun getLatestTraderPayment(): TraderPaymentEntity?
}
