package com.example.domain

import com.example.data.local.DailyLogEntity
import com.example.data.local.EggSaleEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.FeedStockTransactionEntity
import com.example.data.local.ShedEntity
import com.example.data.local.TraderPaymentEntity
import com.example.data.local.VaccinationEntity
import org.json.JSONArray
import org.json.JSONObject

object BackupExporter {
    fun buildJsonBackup(
        farmName: String,
        sheds: List<ShedEntity>,
        logs: List<DailyLogEntity>,
        feedTx: List<FeedStockTransactionEntity>,
        sales: List<EggSaleEntity>,
        payments: List<TraderPaymentEntity>,
        expenses: List<ExpenseEntity>,
        vaccinations: List<VaccinationEntity>
    ): String {
        val root = JSONObject()
        root.put("app", "AndaMitra")
        root.put("farmName", farmName)
        root.put("exportedAtMillis", System.currentTimeMillis())

        val shedsArr = JSONArray()
        sheds.forEach { s ->
            shedsArr.put(JSONObject().apply {
                put("id", s.id)
                put("name", s.name)
                put("breed", s.breed)
                put("hatchDate", EggMath.formatEpochDay(s.hatchDateEpochDay))
                put("initialBirds", s.initialBirds)
                put("currentLiveBirds", s.currentLiveBirds)
                put("birdPurchaseCostInr", s.birdPurchaseCostInr)
            })
        }
        root.put("sheds", shedsArr)

        val logsArr = JSONArray()
        logs.forEach { l ->
            logsArr.put(JSONObject().apply {
                put("id", l.id)
                put("shedId", l.shedId)
                put("date", EggMath.formatEpochDay(l.dateEpochDay))
                put("goodEggsTotal", l.goodEggsTotal)
                put("crackedEggs", l.crackedEggs)
                put("smallEggs", l.smallEggs)
                put("feedBagsConsumed", l.feedBagsConsumed)
                put("mortalityCount", l.mortalityCount)
                put("waterLiters", l.waterLiters)
                put("notes", l.notes)
            })
        }
        root.put("dailyLogs", logsArr)

        val salesArr = JSONArray()
        sales.forEach { s ->
            salesArr.put(JSONObject().apply {
                put("id", s.id)
                put("date", EggMath.formatEpochDay(s.dateEpochDay))
                put("traderName", s.traderName)
                put("traderPhone", s.traderPhone)
                put("eggGrade", s.eggGrade)
                put("totalEggs", s.totalEggs)
                put("rateType", s.rateType)
                put("rateInr", s.rateInr)
                put("totalBillInr", s.totalBillInr)
                put("amountPaidInr", s.amountPaidInr)
                put("pendingUdhaarInr", s.pendingUdhaarInr)
            })
        }
        root.put("eggSales", salesArr)

        val expArr = JSONArray()
        expenses.forEach { e ->
            expArr.put(JSONObject().apply {
                put("id", e.id)
                put("date", EggMath.formatEpochDay(e.dateEpochDay))
                put("category", e.category)
                put("amountInr", e.amountInr)
                put("feedBagsPurchased", e.feedBagsPurchased)
                put("feedType", e.feedType)
                put("description", e.description)
            })
        }
        root.put("expenses", expArr)

        val feedArr = JSONArray()
        feedTx.forEach { f ->
            feedArr.put(JSONObject().apply {
                put("id", f.id)
                put("date", EggMath.formatEpochDay(f.dateEpochDay))
                put("feedType", f.feedType)
                put("deltaKg", f.deltaKg)
                put("notes", f.notes)
            })
        }
        root.put("feedTransactions", feedArr)

        val payArr = JSONArray()
        payments.forEach { p ->
            payArr.put(JSONObject().apply {
                put("id", p.id)
                put("traderName", p.traderName)
                put("date", EggMath.formatEpochDay(p.dateEpochDay))
                put("amountInr", p.amountInr)
                put("notes", p.notes)
            })
        }
        root.put("traderPayments", payArr)

        val vacArr = JSONArray()
        vaccinations.forEach { v ->
            vacArr.put(JSONObject().apply {
                put("id", v.id)
                put("shedId", v.shedId)
                put("title", v.title)
                put("dueDate", EggMath.formatEpochDay(v.dueDateEpochDay))
                put("targetWeek", v.targetWeek)
                put("isCompleted", v.isCompleted)
            })
        }
        root.put("vaccinations", vacArr)

        return root.toString(2)
    }

    fun buildExcelCsvBackup(
        farmName: String,
        sheds: List<ShedEntity>,
        logs: List<DailyLogEntity>,
        sales: List<EggSaleEntity>,
        expenses: List<ExpenseEntity>
    ): String {
        val shedNames = sheds.associate { it.id to it.name }
        val sb = StringBuilder()
        sb.appendLine("FARM BACKUP REPORT,$farmName")
        sb.appendLine()
        sb.appendLine("=== SHEDS ===")
        sb.appendLine("Shed ID,Name,Breed,Hatch Date,Initial Birds,Live Birds,Bird Cost INR")
        sheds.forEach { s ->
            sb.appendLine("${s.id},\"${esc(s.name)}\",${s.breed},${EggMath.formatEpochDay(s.hatchDateEpochDay)},${s.initialBirds},${s.currentLiveBirds},${s.birdPurchaseCostInr}")
        }
        sb.appendLine()
        sb.appendLine("=== DAILY PRODUCTION LOGS ===")
        sb.appendLine("Date,Shed,Good Eggs,Cracked Eggs,Small Eggs,Feed Bags (50kg),Mortality,Water Liters,Notes")
        logs.forEach { l ->
            val sName = shedNames[l.shedId] ?: "Shed #${l.shedId}"
            sb.appendLine("${EggMath.formatEpochDay(l.dateEpochDay)},\"${esc(sName)}\",${l.goodEggsTotal},${l.crackedEggs},${l.smallEggs},${l.feedBagsConsumed},${l.mortalityCount},${l.waterLiters},\"${esc(l.notes)}\"")
        }
        sb.appendLine()
        sb.appendLine("=== EGG SALES & UDHAAR ===")
        sb.appendLine("Date,Trader,Grade,Peti,Tray,Loose,Total Eggs,Total Bill INR,Paid INR,Pending Udhaar INR")
        sales.forEach { s ->
            sb.appendLine("${EggMath.formatEpochDay(s.dateEpochDay)},\"${esc(s.traderName)}\",${s.eggGrade},${s.petiCount},${s.trayCount},${s.looseCount},${s.totalEggs},${s.totalBillInr},${s.amountPaidInr},${s.pendingUdhaarInr}")
        }
        sb.appendLine()
        sb.appendLine("=== EXPENSES ===")
        sb.appendLine("Date,Category,Amount INR,Feed Bags,Feed Type,Description")
        expenses.forEach { e ->
            sb.appendLine("${EggMath.formatEpochDay(e.dateEpochDay)},${e.category},${e.amountInr},${e.feedBagsPurchased},\"${esc(e.feedType)}\",\"${esc(e.description)}\"")
        }
        return sb.toString()
    }

    private fun esc(value: String): String = value.replace("\"", "\"\"")
}
