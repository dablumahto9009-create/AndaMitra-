package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.local.ExpenseCategory
import com.example.data.local.LayerBreed
import com.example.domain.EggMath
import com.example.ui.components.CategoryAmount
import com.example.ui.components.FeedEggPoint
import com.example.ui.components.FeedVsEggsChartCard
import com.example.ui.components.IncomeExpenseBreakdownCard
import com.example.ui.components.LayCurveChartCard
import com.example.ui.components.LayPoint
import com.example.ui.components.ShedFilterRow
import com.example.ui.theme.AmberEgg
import com.example.ui.theme.DangerRed
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.InfoBlue
import com.example.ui.viewmodel.FarmUiState

@Composable
fun ReportsScreen(
    state: FarmUiState,
    onSelectShed: (Long?) -> Unit
) {
    val strings = state.strings
    var rangeDays by remember { mutableIntStateOf(30) }
    val today = EggMath.todayEpochDay()
    val startDay = if (rangeDays <= 0) Long.MIN_VALUE else (today - rangeDays)

    val targetSheds = if (state.selectedShedId == null) state.sheds else state.sheds.filter { it.id == state.selectedShedId }
    val totalBirds = targetSheds.sumOf { it.currentLiveBirds }.coerceAtLeast(1)
    val primaryBreed = targetSheds.firstOrNull()?.breedEnum ?: LayerBreed.BV300
    val avgHatch = if (targetSheds.isNotEmpty()) {
        targetSheds.map { it.hatchDateEpochDay }.average().toLong()
    } else today - (26 * 7)

    val filteredLogs = state.dailyLogs
        .filter { (state.selectedShedId == null || it.shedId == state.selectedShedId) && it.dateEpochDay >= startDay }
        .groupBy { it.dateEpochDay }
        .toSortedMap()

    val layPoints = filteredLogs.map { (day, dayLogs) ->
        val eggs = dayLogs.sumOf { it.totalAllEggs }
        val actualPct = (eggs * 100.0 / totalBirds).coerceIn(0.0, 105.0)
        val (wk, _) = EggMath.ageWeeksAndDays(avgHatch, day)
        val benchPct = EggMath.standardBreedLayCurve(primaryBreed, wk)
        LayPoint(
            label = EggMath.formatShortDay(day),
            actualLayPct = actualPct,
            benchmarkLayPct = benchPct
        )
    }

    val feedEggPoints = filteredLogs.map { (day, dayLogs) ->
        val bags = dayLogs.sumOf { it.feedBagsConsumed }
        val peti = dayLogs.sumOf { it.totalAllEggs } / EggMath.EGGS_PER_PETI.toDouble()
        FeedEggPoint(
            label = EggMath.formatShortDay(day),
            feedBags = bags,
            eggPeti = peti
        )
    }

    val periodSales = state.eggSales
        .filter { it.dateEpochDay >= startDay }
        .sumOf { it.totalBillInr }

    val periodExpensesList = state.expenses.filter {
        it.dateEpochDay >= startDay && (state.selectedShedId == null || it.shedId == null || it.shedId == state.selectedShedId)
    }
    val periodExpenseTotal = periodExpensesList.sumOf { it.amountInr }

    val catColors = mapOf(
        ExpenseCategory.FEED to InfoBlue,
        ExpenseCategory.CHICKS to AmberEgg,
        ExpenseCategory.MEDICINE to EmeraldBright,
        ExpenseCategory.ELECTRICITY to Color(0xFF8B5CF6),
        ExpenseCategory.LABOR to Color(0xFF0D9488),
        ExpenseCategory.TRANSPORT to Color(0xFFF97316),
        ExpenseCategory.OTHER to DangerRed
    )

    val categoryBreakdown = periodExpensesList
        .groupBy { it.categoryEnum }
        .map { (cat, list) ->
            CategoryAmount(
                label = cat.labelEn,
                amountInr = list.sumOf { it.amountInr },
                color = catColors[cat] ?: InfoBlue
            )
        }
        .sortedByDescending { it.amountInr }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(strings.reportsTitle, style = MaterialTheme.typography.headlineSmall)
        }

        if (state.sheds.isNotEmpty()) {
            item {
                ShedFilterRow(
                    sheds = state.sheds,
                    selectedShedId = state.selectedShedId,
                    strings = strings,
                    onSelectShed = onSelectShed
                )
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(14 to "14D", 30 to "30D", 90 to "90D", 0 to "All").forEach { (days, label) ->
                    FilterChip(
                        selected = rangeDays == days,
                        onClick = { rangeDays = days },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldPrimary,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
        }

        item {
            LayCurveChartCard(
                title = strings.layCurveChartTitle,
                actualLegend = strings.actualLayPct,
                benchmarkLegend = strings.breedBenchmark,
                points = layPoints
            )
        }

        item {
            FeedVsEggsChartCard(
                title = strings.feedVsEggChartTitle,
                feedLabel = strings.bagsUnit,
                eggLabel = strings.petiUnit,
                points = feedEggPoints
            )
        }

        item {
            IncomeExpenseBreakdownCard(
                title = strings.incomeVsExpenseTitle,
                incomeLabel = strings.totalIncome,
                expenseLabel = strings.totalExpense,
                totalIncome = periodSales,
                totalExpense = periodExpenseTotal,
                expenseCategories = categoryBreakdown
            )
        }
    }
}
