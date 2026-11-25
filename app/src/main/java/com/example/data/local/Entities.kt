package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class LayerBreed(val displayName: String, val peakLayPct: Double) {
    BV300("BV-300", 94.5),
    LOHMANN_BROWN("Lohmann Brown", 93.5),
    HYLINE("Hy-Line W-36 / Brown", 95.0),
    OTHER("Other Layer", 92.0)
}

enum class EggGrade(val labelEn: String, val labelHi: String, val labelHinglish: String) {
    STANDARD("Standard", "सामान्य (स्टैंडर्ड)", "Standard"),
    SMALL("Small / Pullet", "छोटा (पुलेट)", "Small / Pullet"),
    CRACKED("Cracked", "टूटा (क्रैक)", "Cracked")
}

enum class RateType(val labelEn: String) {
    PER_TRAY("Per Tray (30)"),
    PER_PETI("Per Peti (210)")
}

enum class ExpenseCategory(
    val labelEn: String,
    val labelHi: String,
    val labelHinglish: String
) {
    FEED("Feed", "दाना (Feed)", "Feed (Dana)"),
    CHICKS("Chicks / Pullets", "चूजे / पुलेट", "Chicks / Pullets"),
    MEDICINE("Medicine / Vaccines", "दवा व टीके", "Medicine / Vaccines"),
    ELECTRICITY("Electricity", "बिजली", "Bijli (Electricity)"),
    LABOR("Labor", "मज़दूरी", "Labor (Majdoori)"),
    TRANSPORT("Transport", "परिवहन / भाड़ा", "Transport / Bhada"),
    OTHER("Other", "अन्य खर्च", "Other Kharch")
}

@Entity(tableName = "sheds")
data class ShedEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val breed: String = LayerBreed.BV300.name,
    val hatchDateEpochDay: Long,
    val initialBirds: Int,
    val currentLiveBirds: Int,
    val birdPurchaseCostInr: Double = 0.0,
    val isActive: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    val breedEnum: LayerBreed
        get() = runCatching { LayerBreed.valueOf(breed) }.getOrDefault(LayerBreed.BV300)
}

@Entity(tableName = "daily_logs")
data class DailyLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val shedId: Long,
    val dateEpochDay: Long,
    val goodEggsTotal: Int,
    val crackedEggs: Int = 0,
    val smallEggs: Int = 0,
    val feedBagsConsumed: Double = 0.0,
    val mortalityCount: Int = 0,
    val waterLiters: Double = 0.0,
    val notes: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    val totalAllEggs: Int
        get() = goodEggsTotal + crackedEggs + smallEggs
}

@Entity(tableName = "feed_stock_tx")
data class FeedStockTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateEpochDay: Long,
    val feedType: String = "Layer Mash",
    val deltaKg: Double,
    val costInr: Double = 0.0,
    val notes: String = "",
    val linkedExpenseId: Long? = null,
    val linkedLogId: Long? = null,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "egg_sales")
data class EggSaleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateEpochDay: Long,
    val traderName: String,
    val traderPhone: String = "",
    val eggGrade: String = EggGrade.STANDARD.name,
    val petiCount: Int = 0,
    val trayCount: Int = 0,
    val looseCount: Int = 0,
    val totalEggs: Int,
    val rateType: String = RateType.PER_TRAY.name,
    val rateInr: Double,
    val totalBillInr: Double,
    val amountPaidInr: Double = 0.0,
    val notes: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    val pendingUdhaarInr: Double
        get() = (totalBillInr - amountPaidInr).coerceAtLeast(0.0)
}

@Entity(tableName = "trader_payments")
data class TraderPaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val saleId: Long? = null,
    val traderName: String,
    val dateEpochDay: Long,
    val amountInr: Double,
    val notes: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "expenses")
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateEpochDay: Long,
    val shedId: Long? = null,
    val category: String = ExpenseCategory.OTHER.name,
    val amountInr: Double,
    val feedBagsPurchased: Double = 0.0,
    val feedType: String = "Layer Mash",
    val description: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    val categoryEnum: ExpenseCategory
        get() = runCatching { ExpenseCategory.valueOf(category) }.getOrDefault(ExpenseCategory.OTHER)
}

@Entity(tableName = "vaccinations")
data class VaccinationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val shedId: Long,
    val title: String,
    val vaccineDetails: String = "",
    val dueDateEpochDay: Long,
    val targetWeek: Int = 0,
    val isCompleted: Boolean = false,
    val completedDateEpochDay: Long? = null,
    val isCustom: Boolean = false,
    val notes: String = ""
)
