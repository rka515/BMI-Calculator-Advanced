package com.example.ui.components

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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.UnitSystem
import com.example.model.WeightLog
import com.example.domain.BmiCalculator
import com.example.ui.theme.HeroGoldHighlight
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.RibbonCobalt
import com.example.ui.theme.RibbonElectricViolet
import com.example.ui.theme.RibbonMagentaPink
import com.example.ui.theme.RibbonSkyCyan
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

@Composable
fun WeightProgressChart(
    logsChronological: List<WeightLog>,
    goalWeightKg: Double,
    unitSystem: UnitSystem,
    modifier: Modifier = Modifier
) {
    if (logsChronological.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(170.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color.White.copy(alpha = 0.35f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Log at least one BMI or weight entry to visualize your trend curve.",
                style = MaterialTheme.typography.bodyMedium,
                color = InkSecondary,
                modifier = Modifier.padding(horizontal = 24.dp)
            )
        }
        return
    }

    var selectedIndex by remember(logsChronological.size) {
        mutableIntStateOf(logsChronological.lastIndex)
    }
    val selectedLog = logsChronological.getOrNull(selectedIndex) ?: logsChronological.last()

    val displayValues = logsChronological.map { log ->
        if (unitSystem == UnitSystem.METRIC) log.weightKg else BmiCalculator.kgToLbs(log.weightKg)
    }
    val goalDisplay = if (unitSystem == UnitSystem.METRIC) goalWeightKg else BmiCalculator.kgToLbs(goalWeightKg)
    val unitLabel = if (unitSystem == UnitSystem.METRIC) "kg" else "lbs"

    val rawMin = minOf(displayValues.minOrNull() ?: 50.0, goalDisplay)
    val rawMax = maxOf(displayValues.maxOrNull() ?: 80.0, goalDisplay)
    val padding = ((rawMax - rawMin) * 0.25).coerceAtLeast(2.5)
    val minVal = rawMin - padding
    val maxVal = rawMax + padding
    val range = (maxVal - minVal).coerceAtLeast(1.0)

    val dateFormatter = remember { SimpleDateFormat("MMM d", Locale.getDefault()) }
    val selectedDateText = dateFormatter.format(selectedLog.recordedAt?.toDate() ?: Date())
    val selectedVal = displayValues.getOrElse(selectedIndex) { displayValues.last() }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Selected: $selectedDateText",
                    style = MaterialTheme.typography.labelMedium,
                    color = InkSecondary
                )
                Text(
                    text = "${String.format("%.1f", selectedVal)} $unitLabel  •  BMI ${String.format("%.1f", selectedLog.bmi)}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = InkPrimary
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(RibbonCobalt.copy(alpha = 0.14f))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "Goal ${String.format("%.1f", goalDisplay)} $unitLabel",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = RibbonCobalt
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(175.dp)
                .pointerInput(logsChronological) {
                    detectTapGestures { offset ->
                        if (displayValues.size <= 1) {
                            selectedIndex = 0
                        } else {
                            val padX = 16.dp.toPx()
                            val usableW = (size.width - padX * 2).coerceAtLeast(1f)
                            val step = usableW / (displayValues.size - 1)
                            var bestIdx = 0
                            var bestDist = Float.MAX_VALUE
                            displayValues.indices.forEach { idx ->
                                val px = padX + idx * step
                                val dist = abs(offset.x - px)
                                if (dist < bestDist) {
                                    bestDist = dist
                                    bestIdx = idx
                                }
                            }
                            selectedIndex = bestIdx
                        }
                    }
                }
        ) {
            val padX = 16.dp.toPx()
            val padY = 18.dp.toPx()
            val usableW = (size.width - padX * 2).coerceAtLeast(1f)
            val usableH = (size.height - padY * 2).coerceAtLeast(1f)

            fun yFor(value: Double): Float {
                val ratio = ((value - minVal) / range).toFloat().coerceIn(0f, 1f)
                return padY + usableH * (1f - ratio)
            }

            // Soft horizontal grid lines
            listOf(0.25f, 0.5f, 0.75f).forEach { frac ->
                val y = padY + usableH * frac
                drawLine(
                    color = Color.White.copy(alpha = 0.55f),
                    start = Offset(padX, y),
                    end = Offset(size.width - padX, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            // Dashed Goal Weight line
            val goalY = yFor(goalDisplay)
            drawLine(
                color = RibbonCobalt.copy(alpha = 0.7f),
                start = Offset(padX, goalY),
                end = Offset(size.width - padX, goalY),
                strokeWidth = 1.8.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
            )

            val points = displayValues.mapIndexed { idx, value ->
                val x = if (displayValues.size == 1) {
                    size.width / 2f
                } else {
                    padX + (usableW * idx / (displayValues.size - 1))
                }
                Offset(x, yFor(value))
            }

            if (points.size >= 2) {
                val linePath = Path().apply {
                    moveTo(points.first().x, points.first().y)
                    for (i in 0 until points.lastIndex) {
                        val p0 = points[i]
                        val p1 = points[i + 1]
                        val midX = (p0.x + p1.x) / 2f
                        cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                    }
                }
                val fillPath = Path().apply {
                    addPath(linePath)
                    lineTo(points.last().x, size.height - padY)
                    lineTo(points.first().x, size.height - padY)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            RibbonElectricViolet.copy(alpha = 0.34f),
                            RibbonSkyCyan.copy(alpha = 0.08f),
                            Color.Transparent
                        )
                    )
                )
                drawPath(
                    path = linePath,
                    brush = Brush.horizontalGradient(
                        colors = listOf(RibbonCobalt, RibbonElectricViolet, RibbonMagentaPink)
                    ),
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            points.forEachIndexed { idx, pt ->
                val isSelected = idx == selectedIndex
                if (isSelected) {
                    drawCircle(
                        color = HeroGoldHighlight.copy(alpha = 0.45f),
                        radius = 12.dp.toPx(),
                        center = pt
                    )
                }
                drawCircle(
                    color = Color.White,
                    radius = if (isSelected) 6.5.dp.toPx() else 4.5.dp.toPx(),
                    center = pt
                )
                drawCircle(
                    color = if (isSelected) RibbonMagentaPink else RibbonElectricViolet,
                    radius = if (isSelected) 4.dp.toPx() else 2.8.dp.toPx(),
                    center = pt
                )
            }
        }
    }
}
