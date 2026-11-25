package com.example.domain

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.widget.Toast
import com.example.i18n.AppLanguage
import java.util.Locale

object WhatsAppReportFormatter {
    fun formatDailyReport(
        language: AppLanguage,
        farmName: String,
        scopeTitle: String,
        dateText: String,
        kpis: EggMath.DashboardKpis
    ): String {
        val bd = kpis.todayBreakdown
        val layStr = String.format(Locale.ENGLISH, "%.1f%%", kpis.todayLayPct)
        val feedStr = String.format(Locale.ENGLISH, "%.1f", kpis.todayFeedBags)
        val gPerBird = String.format(Locale.ENGLISH, "%.0f", kpis.feedPerBirdGrams)

        return when (language) {
            AppLanguage.HINDI -> """
                🥚 *$farmName - दैनिक फार्म रिपोर्ट*
                📅 तारीख: $dateText
                🏠 शेड: $scopeTitle
                🐔 जीवित मुर्गियां: ${EggMath.formatIndianNumber(kpis.liveBirds)}
                📦 आज के अंडे: ${bd.peti} पेटी, ${bd.trays} ट्रे, ${bd.loose} खुला (कुल ${EggMath.formatIndianNumber(kpis.todayTotalEggs)})
                📈 उत्पादन (Lay %): $layStr
                🥣 दाना खपत: $feedStr बैग ($gPerBird ग्राम/मुर्गी)
                ⚠️ आज मृत्यु: ${kpis.todayMortality}
                — AndaMitra App द्वारा भेजा गया
            """.trimIndent()

            AppLanguage.HINGLISH -> """
                🥚 *$farmName - Daily Farm Report*
                📅 Date: $dateText
                🏠 Shed: $scopeTitle
                🐔 Live Birds: ${EggMath.formatIndianNumber(kpis.liveBirds)}
                📦 Aaj ke Ande: ${bd.peti} Peti, ${bd.trays} Tray, ${bd.loose} Loose (Total ${EggMath.formatIndianNumber(kpis.todayTotalEggs)})
                📈 Lay %: $layStr
                🥣 Dana Khapat: $feedStr Bags ($gPerBird g/bird)
                ⚠️ Aaj Mortality: ${kpis.todayMortality}
                — Sent via AndaMitra
            """.trimIndent()

            AppLanguage.ENGLISH -> """
                🥚 *$farmName - Daily Farm Report*
                📅 Date: $dateText
                🏠 Shed: $scopeTitle
                🐔 Live Birds: ${EggMath.formatIndianNumber(kpis.liveBirds)}
                📦 Today's Eggs: ${bd.peti} Peti, ${bd.trays} Tray, ${bd.loose} Loose (Total ${EggMath.formatIndianNumber(kpis.todayTotalEggs)})
                📈 Hen-Day Lay %: $layStr
                🥣 Feed Consumed: $feedStr Bags ($gPerBird g/bird)
                ⚠️ Today's Mortality: ${kpis.todayMortality}
                — Sent via AndaMitra
            """.trimIndent()
        }
    }

    fun shareOnWhatsApp(context: Context, message: String) {
        val packages = listOf("com.whatsapp", "com.whatsapp.w4b")
        for (pkg in packages) {
            val waIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
                setPackage(pkg)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(waIntent)
                return
            } catch (_: ActivityNotFoundException) {
                // Try next package
            } catch (_: Exception) {
                // Try next package
            }
        }

        val fallback = Intent.createChooser(
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
            },
            "Share Daily Report"
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(fallback)
        } catch (_: Exception) {
            Toast.makeText(context, "No sharing app found on this device", Toast.LENGTH_SHORT).show()
        }
    }
}
