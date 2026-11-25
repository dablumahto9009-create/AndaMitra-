package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.EggMath
import com.example.ui.theme.AmberEgg
import com.example.ui.theme.DangerRed
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.HairlineOutline
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.JetBrainsMonoFamily
import java.util.Locale
import kotlin.math.roundToInt

data class LayPoint(
    val label: String,
    val actualLayPct: Double,
    val benchmarkLayPct: Double
)

data class FeedEggPoint(
    val label: String,
    val feedBags: Double,
    val eggPeti: Double
)

data class CategoryAmount(
    val label: String,
    val amountInr: Double,
    val color: Color
)

@Composable
fun LayCurveChartCard(
    title: String,
    actualLegend: String,
    benchmarkLegend: String,
    points: List<LayPoint>
) {
    var selectedIdx by remember(points) { mutableIntStateOf((points.lastIndex).coerceAtLeast(0)) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, HairlineOutline)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                LegendDot(EmeraldBright, actualLegend)
                LegendDot(AmberEgg, benchmarkLegend)
            }

            if (points.isEmpty()) {
                Spacer(Modifier.height(16.dp))
                Text(
                    "Log daily eggs to view Lay % vs Standard Breed Curve.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val active = points.getOrNull(selectedIdx) ?: points.last()
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "${active.label}: Actual ${String.format(Locale.ENGLISH, "%.1f%%", active.actualLayPct)}  |  Target ${String.format(Locale.ENGLISH, "%.1f%%", active.benchmarkLayPct)}",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = EmeraldPrimary
                )
                Spacer(Modifier.height(10.dp))
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .pointerInput(points) {
                            detectTapGestures { offset ->
                                if (points.size > 1) {
                                    val idx = ((offset.x / size.width) * (points.size - 1)).roundToInt()
                                        .coerceIn(0, points.lastIndex)
                                    selectedIdx = idx
                                }
                            }
                        }
                ) {
                    val leftPad = 12f
                    val rightPad = 12f
                    val topPad = 14f
                    val bottomPad = 16f
                    val w = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                    val h = (size.height - topPad - bottomPad).coerceAtLeast(1f)

                    // Horizontal guide lines (25%, 50%, 75%, 100%)
                    listOf(25f, 50f, 75f, 100f).forEach { pct ->
                        val y = topPad + h * (1f - pct / 100f)
                        drawLine(
                            color = Color(0xFFE2E8F0),
                            start = Offset(leftPad, y),
                            end = Offset(leftPad + w, y),
                            strokeWidth = 1.5f
                        )
                    }

                    fun xFor(i: Int): Float =
                        if (points.size <= 1) leftPad + w / 2f
                        else leftPad + (i.toFloat() / (points.size - 1)) * w

                    fun yFor(pct: Double): Float =
                        topPad + h * (1f - (pct.coerceIn(0.0, 105.0).toFloat() / 105f))

                    // Benchmark dashed curve
                    val benchPath = Path()
                    points.forEachIndexed { idx, pt ->
                        val x = xFor(idx)
                        val y = yFor(pt.benchmarkLayPct)
                        if (idx == 0) benchPath.moveTo(x, y) else benchPath.lineTo(x, y)
                    }
                    drawPath(
                        path = benchPath,
                        color = AmberEgg,
                        style = Stroke(
                            width = 5f,
                            cap = StrokeCap.Round,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
                        )
                    )

                    // Actual curve + gradient fill
                    val actualPath = Path()
                    val fillPath = Path()
                    points.forEachIndexed { idx, pt ->
                        val x = xFor(idx)
                        val y = yFor(pt.actualLayPct)
                        if (idx == 0) {
                            actualPath.moveTo(x, y)
                            fillPath.moveTo(x, topPad + h)
                            fillPath.lineTo(x, y)
                        } else {
                            actualPath.lineTo(x, y)
                            fillPath.lineTo(x, y)
                        }
                        if (idx == points.lastIndex) {
                            fillPath.lineTo(x, topPad + h)
                            fillPath.close()
                        }
                    }

                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(EmeraldBright.copy(alpha = 0.28f), Color.Transparent),
                            startY = topPad,
                            endY = topPad + h
                        )
                    )
                    drawPath(
                        path = actualPath,
                        color = EmeraldBright,
                        style = Stroke(width = 6f, cap = StrokeCap.Round)
                    )

                    // Points + highlight
                    points.forEachIndexed { idx, pt ->
                        val x = xFor(idx)
                        val y = yFor(pt.actualLayPct)
                        if (idx == selectedIdx) {
                            drawCircle(color = Color.White, radius = 11f, center = Offset(x, y))
                            drawCircle(color = EmeraldPrimary, radius = 7f, center = Offset(x, y))
                        } else {
                            drawCircle(color = EmeraldBright, radius = 4.5f, center = Offset(x, y))
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(points.first().label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (points.size > 2) {
                        Text(points[points.size / 2].label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(points.last().label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun FeedVsEggsChartCard(
    title: String,
    feedLabel: String,
    eggLabel: String,
    points: List<FeedEggPoint>
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, HairlineOutline)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                LegendDot(InfoBlue, feedLabel)
                LegendDot(AmberEgg, eggLabel)
            }
            if (points.isEmpty()) {
                Spacer(Modifier.height(16.dp))
                Text(
                    "Log feed and egg production to view correlation.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Spacer(Modifier.height(12.dp))
                val maxBags = (points.maxOfOrNull { it.feedBags } ?: 1.0).coerceAtLeast(1.0)
                val maxPeti = (points.maxOfOrNull { it.eggPeti } ?: 1.0).coerceAtLeast(1.0)

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                ) {
                    val count = points.size
                    val slotW = size.width / count.coerceAtLeast(1)
                    val barW = (slotW * 0.42f).coerceIn(8f, 36f)
                    val h = size.height - 16f

                    // Feed bars
                    points.forEachIndexed { idx, pt ->
                        val barH = ((pt.feedBags / maxBags) * h).toFloat().coerceAtLeast(4f)
                        val x = idx * slotW + (slotW - barW) / 2f
                        drawRoundRect(
                            color = InfoBlue.copy(alpha = 0.72f),
                            topLeft = Offset(x, size.height - barH),
                            size = Size(barW, barH),
                            cornerRadius = CornerRadius(6f, 6f)
                        )
                    }

                    // Egg Peti overlay line
                    val eggPath = Path()
                    points.forEachIndexed { idx, pt ->
                        val x = idx * slotW + slotW / 2f
                        val y = size.height - ((pt.eggPeti / maxPeti) * h).toFloat()
                        if (idx == 0) eggPath.moveTo(x, y) else eggPath.lineTo(x, y)
                    }
                    drawPath(
                        path = eggPath,
                        color = AmberEgg,
                        style = Stroke(width = 6f, cap = StrokeCap.Round)
                    )
                    points.forEachIndexed { idx, pt ->
                        val x = idx * slotW + slotW / 2f
                        val y = size.height - ((pt.eggPeti / maxPeti) * h).toFloat()
                        drawCircle(color = AmberEgg, radius = 6f, center = Offset(x, y))
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(points.first().label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        "Max: ${String.format(Locale.ENGLISH, "%.1f", maxBags)} bags / ${String.format(Locale.ENGLISH, "%.1f", maxPeti)} peti",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(points.last().label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun IncomeExpenseBreakdownCard(
    title: String,
    incomeLabel: String,
    expenseLabel: String,
    totalIncome: Double,
    totalExpense: Double,
    expenseCategories: List<CategoryAmount>
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, HairlineOutline)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)

            val maxTop = maxOf(totalIncome, totalExpense, 1.0)
            BreakdownBarRow(
                label = incomeLabel,
                amount = totalIncome,
                fraction = (totalIncome / maxTop).toFloat(),
                color = EmeraldBright
            )
            BreakdownBarRow(
                label = expenseLabel,
                amount = totalExpense,
                fraction = (totalExpense / maxTop).toFloat(),
                color = DangerRed
            )

            if (expenseCategories.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                val maxCat = expenseCategories.maxOf { it.amountInr }.coerceAtLeast(1.0)
                expenseCategories.forEach { cat ->
                    BreakdownBarRow(
                        label = cat.label,
                        amount = cat.amountInr,
                        fraction = (cat.amountInr / maxCat).toFloat(),
                        color = cat.color
                    )
                }
            }
        }
    }
}

@Composable
private fun BreakdownBarRow(
    label: String,
    amount: Double,
    fraction: Float,
    color: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
            Text(
                EggMath.formatInr(amount),
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFFF1F5F9))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0.02f, 1f))
                    .height(10.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(color)
            )
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
