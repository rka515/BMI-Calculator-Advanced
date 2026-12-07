package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BmiCategory
import com.example.ui.theme.BmiHealthyColor
import com.example.ui.theme.BmiObesityColor
import com.example.ui.theme.BmiOverweightColor
import com.example.ui.theme.BmiUnderweightColor
import com.example.ui.theme.BmiYouthColor
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.RibbonCobalt
import com.example.ui.theme.RibbonElectricViolet
import com.example.ui.theme.RibbonMagentaPink
import com.example.ui.theme.RibbonSkyCyan
import kotlin.math.cos
import kotlin.math.sin

fun bmiCategoryColor(category: BmiCategory): Color = when (category) {
    BmiCategory.UNDERWEIGHT -> BmiUnderweightColor
    BmiCategory.HEALTHY -> BmiHealthyColor
    BmiCategory.OVERWEIGHT -> BmiOverweightColor
    BmiCategory.OBESITY -> BmiObesityColor
    BmiCategory.YOUTH_SCREENING -> BmiYouthColor
}

@Composable
fun AnimatedBmiGauge(
    bmi: Double,
    category: BmiCategory,
    modifier: Modifier = Modifier
) {
    val targetFraction = ((bmi.toFloat() - 12f) / (40f - 12f)).coerceIn(0.04f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
        label = "bmi_gauge_fraction"
    )
    val animatedBmi by animateFloatAsState(
        targetValue = bmi.toFloat(),
        animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing),
        label = "bmi_number"
    )
    val accentColor = bmiCategoryColor(category)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxWidth()
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(214.dp)
        ) {
            Spacer(
                modifier = Modifier
                    .size(214.dp)
                    .drawWithCache {
                        val strokeWidth = 20.dp.toPx()
                        val inset = strokeWidth / 2f + 8.dp.toPx()
                        val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                        val topLeft = Offset(inset, inset)
                        val outerRadius = size.minDimension / 2f - 4.dp.toPx()
                        val arcStroke = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        val trackColor = Color.White.copy(alpha = 0.65f)
                        val ringBrush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.55f),
                                Color(0xFFEDE8FF).copy(alpha = 0.25f)
                            )
                        )
                        val spectrumBrush = Brush.sweepGradient(
                            0.0f to BmiUnderweightColor,
                            0.32f to BmiHealthyColor,
                            0.62f to BmiOverweightColor,
                            0.90f to BmiObesityColor,
                            1.0f to RibbonMagentaPink
                        )
                        val outerDotR = 15.dp.toPx()
                        val midDotR = 9.dp.toPx()
                        val innerDotR = 5.5.dp.toPx()

                        onDrawBehind {
                            drawCircle(brush = ringBrush, radius = outerRadius)
                            drawArc(
                                color = trackColor,
                                startAngle = 140f,
                                sweepAngle = 260f,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = arcStroke
                            )
                            val sweep = 260f * animatedFraction
                            drawArc(
                                brush = spectrumBrush,
                                startAngle = 140f,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = arcStroke
                            )
                            val angleRad = Math.toRadians((140f + sweep).toDouble())
                            val radius = arcSize.width / 2f
                            val cx = size.width / 2f + (radius * cos(angleRad)).toFloat()
                            val cy = size.height / 2f + (radius * sin(angleRad)).toFloat()
                            val dotCenter = Offset(cx, cy)
                            drawCircle(color = accentColor.copy(alpha = 0.35f), radius = outerDotR, center = dotCenter)
                            drawCircle(color = Color.White, radius = midDotR, center = dotCenter)
                            drawCircle(color = accentColor, radius = innerDotR, center = dotCenter)
                        }
                    }
            )

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "BMI SCORE",
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 1.4.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = InkSecondary
                )
                Text(
                    text = String.format("%.1f", animatedBmi),
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 48.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = InkPrimary
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(accentColor.copy(alpha = 0.16f))
                        .border(1.dp, accentColor.copy(alpha = 0.55f), RoundedCornerShape(50))
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = category.label,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = accentColor
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Visual BMI Range Spectrum Bar
        BmiSpectrumBar(bmi = bmi, isYouth = category == BmiCategory.YOUTH_SCREENING)
    }
}

@Composable
fun BmiSpectrumBar(
    bmi: Double,
    isYouth: Boolean,
    modifier: Modifier = Modifier
) {
    val markerFraction by animateFloatAsState(
        targetValue = ((bmi.toFloat() - 14f) / (38f - 14f)).coerceIn(0.03f, 0.97f),
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "spectrum_marker"
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp)
                .drawWithCache {
                    val barTop = 7.dp.toPx()
                    val barHeight = 8.dp.toPx()
                    val barCorner = CornerRadius(barHeight / 2f, barHeight / 2f)
                    val barBrush = Brush.horizontalGradient(
                        colors = listOf(
                            RibbonSkyCyan,
                            BmiHealthyColor,
                            BmiOverweightColor,
                            BmiObesityColor,
                            RibbonElectricViolet
                        )
                    )
                    val r1 = 9.dp.toPx()
                    val r2 = 7.dp.toPx()
                    val r3 = 4.dp.toPx()
                    val shadowColor = InkPrimary.copy(alpha = 0.25f)

                    onDrawBehind {
                        drawRoundRect(
                            brush = barBrush,
                            topLeft = Offset(0f, barTop),
                            size = Size(size.width, barHeight),
                            cornerRadius = barCorner
                        )
                        val x = size.width * markerFraction
                        val y = barTop + barHeight / 2f
                        val center = Offset(x, y)
                        drawCircle(color = shadowColor, radius = r1, center = center)
                        drawCircle(color = Color.White, radius = r2, center = center)
                        drawCircle(color = RibbonCobalt, radius = r3, center = center)
                    }
                }
        )
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (isYouth) "Under 18.5" else "<18.5 Under",
                style = MaterialTheme.typography.labelSmall,
                color = InkSecondary
            )
            Text(
                text = "18.5–24.9 Healthy",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = BmiHealthyColor
            )
            Text(
                text = "25–29.9 Over",
                style = MaterialTheme.typography.labelSmall,
                color = InkSecondary
            )
            Text(
                text = "30+ High",
                style = MaterialTheme.typography.labelSmall,
                color = InkSecondary
            )
        }
    }
}
