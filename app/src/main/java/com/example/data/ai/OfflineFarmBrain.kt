package com.example.data.ai

import com.example.data.local.DailyLogEntity
import com.example.data.local.EggSaleEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.ShedEntity
import com.example.data.local.VaccinationEntity
import com.example.domain.EggMath
import com.example.i18n.AppLanguage
import java.util.Locale

data class ParsedQuickLog(
    val shedId: Long,
    val shedName: String,
    val peti: Int,
    val trays: Int,
    val loose: Int,
    val feedBags: Double,
    val mortality: Int,
    val cracked: Int = 0
) {
    val totalGoodEggs: Int get() = EggMath.toEggs(peti, trays, loose)
}

data class FarmAssistantReply(
    val answerText: String,
    val parsedQuickLog: ParsedQuickLog? = null
)

/**
 * 100% Offline Smart Farm Brain.
 * Reads live Room farm data for instant Q&A and parses Hindi/English/Hinglish voice/text logs.
 */
object OfflineFarmBrain {

    fun processInput(
        input: String,
        language: AppLanguage,
        sheds: List<ShedEntity>,
        logs: List<DailyLogEntity>,
        totalFeedKg: Double,
        sales: List<EggSaleEntity>,
        expenses: List<ExpenseEntity>,
        vaccinations: List<VaccinationEntity>
    ): FarmAssistantReply {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) {
            return FarmAssistantReply(helpMessage(language))
        }

        // 1. Check if input looks like a quick daily log entry (contains digits + egg/peti/tray/feed/bag/mortality keywords)
        val parsedLog = tryParseQuickLog(trimmed, sheds)
        if (parsedLog != null) {
            val preview = when (language) {
                AppLanguage.HINDI -> "मैंने आपकी एंट्री समझ ली है:\n• शेड: ${parsedLog.shedName}\n• अंडे: ${parsedLog.peti} पेटी, ${parsedLog.trays} ट्रे, ${parsedLog.loose} खुला (कुल ${parsedLog.totalGoodEggs})\n• दाना: ${parsedLog.feedBags} बैग\n• मृत्यु: ${parsedLog.mortality}\n\nनीचे 'एंट्री कन्फर्म व सेव करें' बटन दबाएं।"
                AppLanguage.HINGLISH -> "Maine aapki quick entry samajh li hai:\n• Shed: ${parsedLog.shedName}\n• Ande: ${parsedLog.peti} Peti, ${parsedLog.trays} Tray, ${parsedLog.loose} Loose (Total ${parsedLog.totalGoodEggs})\n• Dana: ${parsedLog.feedBags} Bags\n• Mortality: ${parsedLog.mortality}\n\nNeeche 'Confirm & Save Log' par tap karein."
                AppLanguage.ENGLISH -> "Quick log parsed:\n• Shed: ${parsedLog.shedName}\n• Eggs: ${parsedLog.peti} Peti, ${parsedLog.trays} Tray, ${parsedLog.loose} Loose (${parsedLog.totalGoodEggs} eggs)\n• Feed: ${parsedLog.feedBags} bags\n• Mortality: ${parsedLog.mortality}\n\nTap 'Confirm & Save Log' below to save."
            }
            return FarmAssistantReply(preview, parsedLog)
        }

        // 2. Otherwise answer live data questions offline
        val q = trimmed.lowercase()
        val matchedShed = findMentionedShed(q, sheds)

        // Question: Godam / Feed stock
        if (q.containsAny("godam", "dana", "feed", "stock", "bag", "गोदाम", "दाना", "स्टॉक")) {
            val bags = totalFeedKg / EggMath.KG_PER_BAG
            val lowWarn = bags < EggMath.LOW_FEED_ALERT_BAGS
            val bagsFmt = String.format(Locale.ENGLISH, "%.1f", bags)
            val kgFmt = String.format(Locale.ENGLISH, "%.0f", totalFeedKg)
            val ans = when (language) {
                AppLanguage.HINDI -> "दाना गोदाम में अभी $bagsFmt बैग ($kgFmt किग्रा) दाना बचा है।" +
                    if (lowWarn) " ⚠️ स्टॉक 10 बैग से कम है, जल्द ऑर्डर करें।" else " ✅ स्टॉक पर्याप्त है।"
                AppLanguage.HINGLISH -> "Godam me abhi $bagsFmt Bags ($kgFmt kg) dana bacha hai." +
                    if (lowWarn) " ⚠️ Stock 10 bags se kam hai, jaldi order karein." else " ✅ Stock theek hai."
                AppLanguage.ENGLISH -> "Current Feed Godam stock is $bagsFmt bags ($kgFmt kg)." +
                    if (lowWarn) " ⚠️ Stock is below 10 bags — reorder soon." else " ✅ Stock level is healthy."
            }
            return FarmAssistantReply(ans)
        }

        // Question: Udhaar / Vyapari / Trader / Khata
        if (q.containsAny("udhaar", "udhar", "vyapari", "trader", "khata", "due", "pending", "उधार", "व्यापारी", "खाता", "बाकी")) {
            val byTrader = sales
                .groupBy { it.traderName.ifBlank { "Cash / Walk-in" } }
                .mapValues { (_, list) -> list.sumOf { it.pendingUdhaarInr } }
                .filterValues { it > 0.5 }
                .entries
                .sortedByDescending { it.value }

            val totalPending = byTrader.sumOf { it.value }
            val ans = if (byTrader.isEmpty()) {
                when (language) {
                    AppLanguage.HINDI -> "अभी किसी भी व्यापारी पर कोई उधार बाकी नहीं है! 🎉"
                    AppLanguage.HINGLISH -> "Abhi kisi bhi vyapari par koi udhaar baki nahi hai! 🎉"
                    AppLanguage.ENGLISH -> "There is zero pending udhaar across all traders! 🎉"
                }
            } else {
                val lines = byTrader.take(5).joinToString("\n") { "• ${it.key}: ${EggMath.formatInr(it.value)}" }
                when (language) {
                    AppLanguage.HINDI -> "कुल बाजार उधार: ${EggMath.formatInr(totalPending)}\n\nप्रमुख बकाया:\n$lines"
                    AppLanguage.HINGLISH -> "Total Market Udhaar: ${EggMath.formatInr(totalPending)}\n\nVyapari hisab:\n$lines"
                    AppLanguage.ENGLISH -> "Total Pending Udhaar: ${EggMath.formatInr(totalPending)}\n\nTop balances:\n$lines"
                }
            }
            return FarmAssistantReply(ans)
        }

        // Question: Profit / Loss / Income / Expense
        if (q.containsAny("profit", "loss", "kamai", "munafa", "kharch", "expense", "income", "mahine", "मुनाफा", "लाभ", "खर्च", "महीने")) {
            val kpis = EggMath.computeDashboardKpis(sheds, logs, sales, expenses, matchedShed?.id)
            val ans = when (language) {
                AppLanguage.HINDI -> "इस महीने का हिसाब:\n• कुल अंडा बिक्री: ${EggMath.formatInr(kpis.monthIncomeInr)}\n• कुल खर्च: ${EggMath.formatInr(kpis.monthExpenseInr)}\n• शुद्ध ${if (kpis.monthNetProfitInr >= 0) "लाभ" else "हानि"}: ${EggMath.formatInr(kpis.monthNetProfitInr)}"
                AppLanguage.HINGLISH -> "Is mahine ka hisab:\n• Total Egg Sales: ${EggMath.formatInr(kpis.monthIncomeInr)}\n• Total Kharch: ${EggMath.formatInr(kpis.monthExpenseInr)}\n• Net ${if (kpis.monthNetProfitInr >= 0) "Profit" else "Loss"}: ${EggMath.formatInr(kpis.monthNetProfitInr)}"
                AppLanguage.ENGLISH -> "Current Month Summary:\n• Egg Sales: ${EggMath.formatInr(kpis.monthIncomeInr)}\n• Expenses: ${EggMath.formatInr(kpis.monthExpenseInr)}\n• Net ${if (kpis.monthNetProfitInr >= 0) "Profit" else "Loss"}: ${EggMath.formatInr(kpis.monthNetProfitInr)}"
            }
            return FarmAssistantReply(ans)
        }

        // Question: Vaccine / Deworming
        if (q.containsAny("vaccine", "tika", "deworm", "टीका", "वैक्सीन")) {
            val nextVaccines = vaccinations.filter { !it.isCompleted }.sortedBy { it.dueDateEpochDay }.take(3)
            val ans = if (nextVaccines.isEmpty()) {
                when (language) {
                    AppLanguage.HINDI -> "सभी निर्धारित टीके पूरे हो चुके हैं।"
                    AppLanguage.HINGLISH -> "Sabhi scheduled vaccines poore ho chuke hain."
                    AppLanguage.ENGLISH -> "All scheduled vaccines are marked completed."
                }
            } else {
                val shedMap = sheds.associate { it.id to it.name }
                val lines = nextVaccines.joinToString("\n") { v ->
                    "• ${v.title} (${shedMap[v.shedId] ?: "Shed"}) — ${EggMath.formatEpochDay(v.dueDateEpochDay)}"
                }
                when (language) {
                    AppLanguage.HINDI -> "आगामी टीकाकरण सूची:\n$lines"
                    AppLanguage.HINGLISH -> "Aane wale vaccines:\n$lines"
                    AppLanguage.ENGLISH -> "Upcoming Vaccines:\n$lines"
                }
            }
            return FarmAssistantReply(ans)
        }

        // Question: Lay %, Cost per Egg, Production, Birds, Shed status
        val kpis = EggMath.computeDashboardKpis(sheds, logs, sales, expenses, matchedShed?.id)
        val scopeName = matchedShed?.name ?: if (language == AppLanguage.HINDI) "सभी शेड" else "All Sheds"
        val bd = kpis.todayBreakdown
        val layStr = String.format(Locale.ENGLISH, "%.1f%%", kpis.todayLayPct)
        val costStr = String.format(Locale.ENGLISH, "₹%.2f", kpis.costPerEggInr)
        val feedPerBirdStr = String.format(Locale.ENGLISH, "%.0f", kpis.feedPerBirdGrams)

        val ans = when (language) {
            AppLanguage.HINDI -> "$scopeName की लाइव रिपोर्ट:\n• जीवित मुर्गियां: ${kpis.liveBirds}\n• आज के अंडे: ${bd.peti} पेटी, ${bd.trays} ट्रे, ${bd.loose} खुला (${kpis.todayTotalEggs})\n• Lay %: $layStr\n• प्रति अंडा लागत: $costStr\n• दाना/मुर्गी: $feedPerBirdStr ग्राम"
            AppLanguage.HINGLISH -> "$scopeName ki live report:\n• Live Birds: ${kpis.liveBirds}\n• Aaj ke Ande: ${bd.peti} Peti, ${bd.trays} Tray, ${bd.loose} Loose (${kpis.todayTotalEggs})\n• Lay %: $layStr\n• Cost per Egg: $costStr\n• Feed/Bird: $feedPerBirdStr g"
            AppLanguage.ENGLISH -> "$scopeName Live Summary:\n• Live Birds: ${kpis.liveBirds}\n• Today's Eggs: ${bd.peti} Peti, ${bd.trays} Tray, ${bd.loose} Loose (${kpis.todayTotalEggs})\n• Lay %: $layStr\n• Cost/Egg: $costStr\n• Feed/Bird: $feedPerBirdStr g"
        }
        return FarmAssistantReply(ans)
    }

    private fun tryParseQuickLog(input: String, sheds: List<ShedEntity>): ParsedQuickLog? {
        if (sheds.isEmpty()) return null
        val q = input.lowercase()
        val hasLogIntent = q.containsAny(
            "peti", "tray", "bag", "bags", "mortality", "mar", "anda", "ande", "egg", "eggs",
            "पेटी", "ट्रे", "बैग", "अंडे", "अंडा", "मृत्यु"
        )
        val hasNumber = Regex("\\d+").containsMatchIn(q)
        if (!hasLogIntent || !hasNumber) return null
        // Avoid triggering on pure questions like "Shed 1 ka lay % aur cost per egg kya hai?"
        if (q.containsAny("kya", "kitna", "kitne", "batao", "what", "how much", "show", "क्या", "कितना", "बताओ", "?")) {
            return null
        }

        val shed = findMentionedShed(q, sheds) ?: sheds.first()

        val peti = extractIntBefore(q, listOf("peti", "पेटी", "box"))
        val trays = extractIntBefore(q, listOf("tray", "trays", "ट्रे"))
        val loose = extractIntBefore(q, listOf("loose", "khula", "खुला"))
        val directEggs = if (peti == 0 && trays == 0 && loose == 0) {
            extractIntBefore(q, listOf("anda", "ande", "egg", "eggs", "अंडे", "अंडा"))
        } else 0
        val totalFromDirect = EggMath.fromEggs(directEggs)

        val feedBags = extractDoubleBefore(q, listOf("bag", "bags", "bori", "बैग", "बोरी"))
        val mortality = extractIntBefore(q, listOf("mortality", "dead", "mar", "mrit", "मृत्यु"))

        if (peti == 0 && trays == 0 && loose == 0 && directEggs == 0 && feedBags == 0.0 && mortality == 0) {
            return null
        }

        return ParsedQuickLog(
            shedId = shed.id,
            shedName = shed.name,
            peti = if (peti > 0 || trays > 0 || loose > 0) peti else totalFromDirect.peti,
            trays = if (peti > 0 || trays > 0 || loose > 0) trays else totalFromDirect.trays,
            loose = if (peti > 0 || trays > 0 || loose > 0) loose else totalFromDirect.loose,
            feedBags = feedBags,
            mortality = mortality
        )
    }

    private fun findMentionedShed(q: String, sheds: List<ShedEntity>): ShedEntity? {
        sheds.firstOrNull { q.contains(it.name.lowercase()) }?.let { return it }
        val shedNumMatch = Regex("(?:shed|शेड)\\s*(\\d+)").find(q)
        if (shedNumMatch != null) {
            val idx = shedNumMatch.groupValues[1].toIntOrNull()?.minus(1) ?: -1
            if (idx in sheds.indices) return sheds[idx]
        }
        return null
    }

    private fun extractIntBefore(q: String, keywords: List<String>): Int {
        val pattern = "(\\d+)\\s*(?:${keywords.joinToString("|")})"
        val m = Regex(pattern).find(q) ?: return 0
        return m.groupValues[1].toIntOrNull() ?: 0
    }

    private fun extractDoubleBefore(q: String, keywords: List<String>): Double {
        val pattern = "(\\d+(?:\\.\\d+)?)\\s*(?:${keywords.joinToString("|")})"
        val m = Regex(pattern).find(q) ?: return 0.0
        return m.groupValues[1].toDoubleOrNull() ?: 0.0
    }

    private fun String.containsAny(vararg words: String): Boolean = words.any { this.contains(it) }

    private fun helpMessage(language: AppLanguage): String = when (language) {
        AppLanguage.HINDI -> "पूछें: 'शेड 1 का Lay % क्या है?', 'गोदाम में कितना दाना है?', 'किस पर उधार है?', या बोलें 'Shed 1 18 पेटी अंडे 5 बैग दाना 1 मृत्यु'"
        AppLanguage.HINGLISH -> "Puchhein: 'Shed 1 ka lay % aur cost per egg kya hai?', 'Godam me kitna dana hai?', 'Kis vyapari par udhaar hai?', ya type karein 'Shed 1 me 18 peti anda, 5 bag feed, 1 mortality'"
        AppLanguage.ENGLISH -> "Ask: 'What is Shed 1 lay %?', 'How much feed in godam?', 'Pending udhaar?', or log: 'Shed 1 18 peti eggs 5 bags feed 1 mortality'"
    }
}
