package com.example

import com.example.data.ai.OfflineFarmBrain
import com.example.data.local.DailyLogEntity
import com.example.data.local.EggSaleEntity
import com.example.data.local.LayerBreed
import com.example.data.local.ShedEntity
import com.example.domain.EggMath
import com.example.i18n.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun petiTrayLooseConversion_isAccurate() {
        val total = EggMath.toEggs(peti = 18, trays = 3, loose = 12)
        assertEquals(18 * 210 + 3 * 30 + 12, total)

        val breakdown = EggMath.fromEggs(total)
        assertEquals(18, breakdown.peti)
        assertEquals(3, breakdown.trays)
        assertEquals(12, breakdown.loose)
    }

    @Test
    fun indianInrFormatting_isAccurate() {
        assertEquals("₹1,25,000", EggMath.formatInr(125000.0))
        assertEquals("-₹4,500", EggMath.formatInr(-4500.0))
    }

    @Test
    fun offlineFarmBrain_parsesHinglishQuickLog() {
        val today = EggMath.todayEpochDay()
        val sheds = listOf(
            ShedEntity(
                id = 1L,
                name = "Shed 1",
                breed = LayerBreed.BV300.name,
                hatchDateEpochDay = today - 180,
                initialBirds = 5000,
                currentLiveBirds = 4980
            )
        )
        val reply = OfflineFarmBrain.processInput(
            input = "Shed 1 me 18 peti anda, 5 bag feed, 1 mortality",
            language = AppLanguage.HINGLISH,
            sheds = sheds,
            logs = emptyList(),
            totalFeedKg = 750.0,
            sales = emptyList(),
            expenses = emptyList(),
            vaccinations = emptyList()
        )
        assertNotNull(reply.parsedQuickLog)
        val parsed = reply.parsedQuickLog!!
        assertEquals(1L, parsed.shedId)
        assertEquals(18, parsed.peti)
        assertEquals(5.0, parsed.feedBags, 0.01)
        assertEquals(1, parsed.mortality)
    }

    @Test
    fun offlineFarmBrain_answersGodamAndUdhaarQuestions() {
        val today = EggMath.todayEpochDay()
        val sheds = listOf(
            ShedEntity(
                id = 1L,
                name = "Shed 1",
                hatchDateEpochDay = today - 180,
                initialBirds = 1000,
                currentLiveBirds = 1000
            )
        )
        val sales = listOf(
            EggSaleEntity(
                id = 1L,
                dateEpochDay = today,
                traderName = "Sharma Traders",
                totalEggs = 2100,
                rateInr = 165.0,
                totalBillInr = 11550.0,
                amountPaidInr = 5000.0
            )
        )
        val godamReply = OfflineFarmBrain.processInput(
            input = "Godam mein kitna dana bacha hai?",
            language = AppLanguage.HINGLISH,
            sheds = sheds,
            logs = emptyList(),
            totalFeedKg = 350.0,
            sales = sales,
            expenses = emptyList(),
            vaccinations = emptyList()
        )
        assertTrue(godamReply.answerText.contains("7.0"))

        val udhaarReply = OfflineFarmBrain.processInput(
            input = "Kis vyapari par kitna udhaar hai?",
            language = AppLanguage.HINGLISH,
            sheds = sheds,
            logs = emptyList(),
            totalFeedKg = 350.0,
            sales = sales,
            expenses = emptyList(),
            vaccinations = emptyList()
        )
        assertTrue(udhaarReply.answerText.contains("Sharma Traders"))
        assertTrue(udhaarReply.answerText.contains("6,550"))
    }

    @Test
    fun eggMathDateHelpers_matchUtcEpochDayAndFormatCorrectly() {
        // 1970-01-01 = epoch day 0; 2024-02-29 (leap day) = epoch day 19782
        val leapDayMillis = 19782L * 86_400_000L
        assertEquals(19782L, EggMath.epochDayFromUtcMillis(leapDayMillis))
        assertEquals("29 Feb 2024", EggMath.formatEpochDay(19782L))
        assertEquals("29/02", EggMath.formatShortDay(19782L))
        assertTrue(EggMath.monthStartEpochDay() <= EggMath.todayEpochDay())
    }
}
