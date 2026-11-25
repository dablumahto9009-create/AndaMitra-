package com.example.domain

import com.example.data.local.DailyLogEntity
import com.example.data.local.EggSaleEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.LayerBreed
import com.example.data.local.ShedEntity
import com.example.data.local.VaccinationEntity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

/**
 * Indian Layer Poultry domain constants & analytics math.
 * 1 Tray = 30 eggs
 * 1 Peti (Box/Carton) = 7 Trays = 210 eggs
 * 1 Feed Bag = 50 kg
 */
object EggMath {
    const val EGGS_PER_TRAY = 30
    const val TRAYS_PER_PETI = 7
    const val EGGS_PER_PETI = EGGS_PER_TRAY * TRAYS_PER_PETI // 210
    const val KG_PER_BAG = 50.0
    const val LOW_FEED_ALERT_BAGS = 10.0

    data class EggBreakdown(
        val peti: Int,
        val trays: Int,
        val loose: Int,
        val totalEggs: Int
    ) {
        fun formatShort(): String = "${peti}P • ${trays}T • ${loose}"
    }

    fun fromEggs(totalEggs: Int): EggBreakdown {
        val safe = totalEggs.coerceAtLeast(0)
        val peti = safe / EGGS_PER_PETI
        val remAfterPeti = safe % EGGS_PER_PETI
        val trays = remAfterPeti / EGGS_PER_TRAY
        val loose = remAfterPeti % EGGS_PER_TRAY
        return EggBreakdown(peti = peti, trays = trays, loose = loose, totalEggs = safe)
    }

    fun toEggs(peti: Int, trays: Int, loose: Int): Int {
        return (peti.coerceAtLeast(0) * EGGS_PER_PETI) +
            (trays.coerceAtLeast(0) * EGGS_PER_TRAY) +
            loose.coerceAtLeast(0)
    }

    private const val MILLIS_PER_DAY = 86_400_000L
    private val utcTimeZone: TimeZone = TimeZone.getTimeZone("UTC")

    private fun epochDayOf(year: Int, monthZeroBased: Int, dayOfMonth: Int): Long {
        val utc = Calendar.getInstance(utcTimeZone).apply {
            clear()
            set(year, monthZeroBased, dayOfMonth, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return epochDayFromUtcMillis(utc.timeInMillis)
    }

    fun epochDayFromUtcMillis(utcMillis: Long): Long {
        var q = utcMillis / MILLIS_PER_DAY
        if ((utcMillis xor MILLIS_PER_DAY) < 0 && q * MILLIS_PER_DAY != utcMillis) {
            q -= 1L
        }
        return q
    }

    fun todayEpochDay(): Long {
        val local = Calendar.getInstance()
        return epochDayOf(
            year = local.get(Calendar.YEAR),
            monthZeroBased = local.get(Calendar.MONTH),
            dayOfMonth = local.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun monthStartEpochDay(): Long {
        val local = Calendar.getInstance()
        return epochDayOf(
            year = local.get(Calendar.YEAR),
            monthZeroBased = local.get(Calendar.MONTH),
            dayOfMonth = 1
        )
    }

    fun formatEpochDay(epochDay: Long): String {
        val fmt = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).apply {
            timeZone = utcTimeZone
        }
        return fmt.format(Date(epochDay * MILLIS_PER_DAY))
    }

    fun formatShortDay(epochDay: Long): String {
        val fmt = SimpleDateFormat("dd/MM", Locale.ENGLISH).apply {
            timeZone = utcTimeZone
        }
        return fmt.format(Date(epochDay * MILLIS_PER_DAY))
    }

    fun ageWeeksAndDays(hatchEpochDay: Long, onEpochDay: Long = todayEpochDay()): Pair<Int, Int> {
        val totalDays = (onEpochDay - hatchEpochDay).coerceAtLeast(0L).toInt()
        return (totalDays / 7) to (totalDays % 7)
    }

    /**
     * Standard layer Hen-Day Lay % benchmark curve by week of age.
     * Peak reaches ~92-95% between weeks 25-33 depending on breed.
     */
    fun standardBreedLayCurve(breed: LayerBreed, ageWeeks: Int): Double {
        val peak = breed.peakLayPct
        return when {
            ageWeeks < 18 -> 0.0
            ageWeeks == 18 -> 5.0
            ageWeeks == 19 -> 20.0
            ageWeeks == 20 -> 48.0
            ageWeeks == 21 -> 72.0
            ageWeeks == 22 -> 84.0
            ageWeeks == 23 -> 90.0
            ageWeeks in 24..34 -> peak
            ageWeeks in 35..44 -> (peak - (ageWeeks - 34) * 0.45)
            ageWeeks in 45..60 -> (peak - 4.5 - (ageWeeks - 44) * 0.55)
            ageWeeks in 61..80 -> (peak - 13.3 - (ageWeeks - 60) * 0.65).coerceAtLeast(60.0)
            else -> 65.0
        }
    }

    /**
     * Generates standard Indian Layer Vaccination & Deworming Schedule from hatch date.
     */
    fun generateStandardVaccines(
        shedId: Long,
        hatchEpochDay: Long
    ): List<VaccinationEntity> {
        data class Template(val week: Int, val dayOffset: Long, val title: String, val details: String)
        val templates = listOf(
            Template(0, 0L, "Marek's Disease (HVT)", "Subcutaneous injection at hatchery / Day 1"),
            Template(1, 5L, "Ranikhet / ND (Lasota / B1)", "Eye / Nasal drop (Day 5-7)"),
            Template(2, 14L, "IBD / Gumboro (Intermediate)", "Drinking water / Eye drop (Week 2)"),
            Template(3, 21L, "Lasota Booster + IB", "Drinking water (Week 3)"),
            Template(4, 28L, "IBD / Gumboro Booster", "Drinking water (Week 4)"),
            Template(6, 42L, "Fowl Pox Vaccine", "Wing web stab (Week 6)"),
            Template(8, 56L, "R2B / Mukteswar (ND)", "Intramuscular / Subcutaneous (Week 8)"),
            Template(10, 70L, "First Deworming (Albendazole / Piperazine)", "Morning drinking water (Week 10)"),
            Template(12, 84L, "Infectious Coryza", "Subcutaneous neck injection (Week 12)"),
            Template(16, 112L, "ND + IB + EDS Killed (Point of Lay)", "0.5 ml IM before laying starts (Week 16-18)"),
            Template(24, 168L, "Layer Lasota Booster", "Drinking water booster during peak lay (Week 24)"),
            Template(32, 224L, "Mid-Lay Deworming & Lasota", "Deworming + Lasota booster (Week 32)"),
            Template(42, 294L, "Routine Lasota Booster", "Every 8-10 weeks in drinking water (Week 42)"),
            Template(52, 364L, "1-Year Deworming + Lasota", "Annual lay health booster (Week 52)")
        )
        return templates.map { t ->
            VaccinationEntity(
                shedId = shedId,
                title = t.title,
                vaccineDetails = t.details,
                dueDateEpochDay = hatchEpochDay + t.dayOffset,
                targetWeek = t.week,
                isCompleted = false,
                isCustom = false
            )
        }
    }

    data class DashboardKpis(
        val todayGoodEggs: Int,
        val todayTotalEggs: Int,
        val todayBreakdown: EggBreakdown,
        val liveBirds: Int,
        val initialBirds: Int,
        val cumulativeMortalityCount: Int,
        val cumulativeMortalityPct: Double,
        val todayLayPct: Double,
        val feedPerBirdGrams: Double,
        val costPerEggInr: Double,
        val monthIncomeInr: Double,
        val monthExpenseInr: Double,
        val monthNetProfitInr: Double,
        val todayMortality: Int,
        val todayFeedBags: Double
    )

    fun computeDashboardKpis(
        sheds: List<ShedEntity>,
        logs: List<DailyLogEntity>,
        sales: List<EggSaleEntity>,
        expenses: List<ExpenseEntity>,
        selectedShedId: Long?
    ): DashboardKpis {
        val todayEpoch = todayEpochDay()
        val monthStartEpoch = monthStartEpochDay()

        val targetSheds = if (selectedShedId == null) sheds else sheds.filter { it.id == selectedShedId }
        val targetLogs = if (selectedShedId == null) logs else logs.filter { it.shedId == selectedShedId }

        val liveBirds = targetSheds.sumOf { it.currentLiveBirds }
        val initialBirds = targetSheds.sumOf { it.initialBirds }
        val totalMortality = (initialBirds - liveBirds).coerceAtLeast(0)
        val mortalityPct = if (initialBirds > 0) (totalMortality * 100.0 / initialBirds) else 0.0

        val todayLogs = targetLogs.filter { it.dateEpochDay == todayEpoch }
        // If no log entered strictly today yet, show latest logged day for lay% / feed/bird?
        // Actually keep today's eggs strictly today (0 if not entered), and also compute today's metrics accurately!
        val todayGoodEggs = todayLogs.sumOf { it.goodEggsTotal }
        val todayTotalEggs = todayLogs.sumOf { it.totalAllEggs }
        val todayFeedBags = todayLogs.sumOf { it.feedBagsConsumed }
        val todayMortality = todayLogs.sumOf { it.mortalityCount }

        val todayLayPct = if (liveBirds > 0 && todayTotalEggs > 0) {
            (todayTotalEggs * 100.0 / liveBirds)
        } else 0.0

        val feedPerBirdGrams = if (liveBirds > 0 && todayFeedBags > 0.0) {
            (todayFeedBags * KG_PER_BAG * 1000.0) / liveBirds
        } else 0.0

        val monthExpenses = expenses.filter {
            it.dateEpochDay >= monthStartEpoch && (selectedShedId == null || it.shedId == null || it.shedId == selectedShedId)
        }
        val monthExpenseTotal = monthExpenses.sumOf { it.amountInr }

        // Sales are farm-level; if a shed is filtered, scale sales proportionally by egg output share for estimate, or show farm sales
        val monthSalesTotal = if (selectedShedId == null) {
            sales.filter { it.dateEpochDay >= monthStartEpoch }.sumOf { it.totalBillInr }
        } else {
            val allMonthEggs = logs.filter { it.dateEpochDay >= monthStartEpoch }.sumOf { it.totalAllEggs }
            val shedMonthEggs = targetLogs.filter { it.dateEpochDay >= monthStartEpoch }.sumOf { it.totalAllEggs }
            val rawSales = sales.filter { it.dateEpochDay >= monthStartEpoch }.sumOf { it.totalBillInr }
            if (allMonthEggs > 0) rawSales * (shedMonthEggs.toDouble() / allMonthEggs.toDouble()) else 0.0
        }

        // Cost per egg over last 30 days (or month)
        val last30Start = todayEpoch - 30
        val recentEggs = targetLogs.filter { it.dateEpochDay >= last30Start }.sumOf { it.totalAllEggs }
        val recentDirectExpenses = expenses.filter {
            it.dateEpochDay >= last30Start && (selectedShedId == null || it.shedId == null || it.shedId == selectedShedId)
        }.sumOf { it.amountInr }

        // If feed expenses weren't logged recently, estimate feed cost from bags consumed @ ~₹1,650/bag as fallback?
        // Better: use actual logged expenses first; if expenses == 0 and feed bags > 0, show 0 or pure actuals.
        val costPerEgg = if (recentEggs > 0 && recentDirectExpenses > 0.0) {
            recentDirectExpenses / recentEggs
        } else 0.0

        return DashboardKpis(
            todayGoodEggs = todayGoodEggs,
            todayTotalEggs = todayTotalEggs,
            todayBreakdown = fromEggs(todayGoodEggs),
            liveBirds = liveBirds,
            initialBirds = initialBirds,
            cumulativeMortalityCount = totalMortality,
            cumulativeMortalityPct = mortalityPct,
            todayLayPct = todayLayPct,
            feedPerBirdGrams = feedPerBirdGrams,
            costPerEggInr = costPerEgg,
            monthIncomeInr = monthSalesTotal,
            monthExpenseInr = monthExpenseTotal,
            monthNetProfitInr = monthSalesTotal - monthExpenseTotal,
            todayMortality = todayMortality,
            todayFeedBags = todayFeedBags
        )
    }

    fun formatInr(amount: Double): String {
        val rounded = amount.roundToInt()
        val absVal = kotlin.math.abs(rounded)
        val formatted = formatIndianNumber(absVal)
        return if (rounded < 0) "-₹$formatted" else "₹$formatted"
    }

    fun formatIndianNumber(n: Int): String {
        val s = n.toString()
        if (s.length <= 3) return s
        val last3 = s.takeLast(3)
        var rest = s.dropLast(3)
        val parts = mutableListOf<String>()
        while (rest.length > 2) {
            parts.add(0, rest.takeLast(2))
            rest = rest.dropLast(2)
        }
        if (rest.isNotEmpty()) parts.add(0, rest)
        return parts.joinToString(",") + "," + last3
    }
}
