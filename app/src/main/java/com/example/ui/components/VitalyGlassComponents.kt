package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DirectionsRun
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CobaltCardEnd
import com.example.ui.theme.CobaltCardStart
import com.example.ui.theme.GlassBorderBright
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.LavenderCanvasBottom
import com.example.ui.theme.LavenderCanvasMid
import com.example.ui.theme.LavenderCanvasTop
import com.example.ui.theme.RibbonCobalt
import com.example.ui.theme.RibbonElectricViolet
import com.example.ui.theme.RibbonMagentaPink
import com.example.ui.theme.RibbonSkyCyan
import com.example.ui.theme.RibbonSoftLilac
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun VitalyAnimatedBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "vitaly_ribbon_bg")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ribbon_phase"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(LavenderCanvasTop, LavenderCanvasMid, LavenderCanvasBottom)
                )
            )
    ) {
        // Pre-cached 3D ribbon layer shifted smoothly via GPU graphicsLayer (zero per-frame Path/Brush allocation)
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    compositingStrategy = CompositingStrategy.Offscreen
                    scaleX = 1.14f
                    scaleY = 1.14f
                    translationX = sin(phase) * (size.width * 0.036f)
                    translationY = cos(phase) * (size.height * 0.025f)
                }
                .drawWithCache {
                    val w = size.width
                    val h = size.height

                    val orbCyan = Brush.radialGradient(
                        colors = listOf(RibbonSkyCyan.copy(alpha = 0.48f), Color.Transparent),
                        center = Offset(w * 0.20f, h * 0.14f),
                        radius = w * 0.65f
                    )
                    val orbPink = Brush.radialGradient(
                        colors = listOf(RibbonMagentaPink.copy(alpha = 0.40f), Color.Transparent),
                        center = Offset(w * 0.86f, h * 0.32f),
                        radius = w * 0.58f
                    )
                    val orbViolet = Brush.radialGradient(
                        colors = listOf(RibbonElectricViolet.copy(alpha = 0.32f), Color.Transparent),
                        center = Offset(w * 0.48f, h * 0.52f),
                        radius = w * 0.60f
                    )

                    val ribbonPath = Path().apply {
                        moveTo(-w * 0.18f, h * 0.25f)
                        cubicTo(
                            w * 0.24f, h * 0.04f,
                            w * 0.84f, h * 0.14f,
                            w * 0.94f, h * 0.44f
                        )
                        cubicTo(
                            w * 1.04f, h * 0.72f,
                            w * 0.34f, h * 0.94f,
                            -w * 0.14f, h * 0.68f
                        )
                    }
                    val outerBrush = Brush.linearGradient(
                        colors = listOf(
                            RibbonCobalt.copy(alpha = 0.54f),
                            RibbonElectricViolet.copy(alpha = 0.62f),
                            RibbonMagentaPink.copy(alpha = 0.54f)
                        ),
                        start = Offset.Zero,
                        end = Offset(w, h)
                    )
                    val outerStroke = Stroke(width = w * 0.26f, cap = StrokeCap.Round)

                    val innerBrush = Brush.linearGradient(
                        colors = listOf(
                            RibbonSkyCyan.copy(alpha = 0.56f),
                            RibbonElectricViolet.copy(alpha = 0.50f),
                            RibbonMagentaPink.copy(alpha = 0.56f),
                            RibbonCobalt.copy(alpha = 0.48f)
                        ),
                        start = Offset(w * 0.1f, h * 0.1f),
                        end = Offset(w * 0.9f, h * 0.85f)
                    )
                    val innerStroke = Stroke(width = w * 0.14f, cap = StrokeCap.Round)

                    val specularBrush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.58f),
                            RibbonSoftLilac.copy(alpha = 0.22f),
                            Color.White.copy(alpha = 0.46f)
                        )
                    )
                    val specularStroke = Stroke(width = w * 0.032f, cap = StrokeCap.Round)

                    val upperCrest = Path().apply {
                        moveTo(w * 0.12f, -h * 0.04f)
                        cubicTo(
                            w * 0.55f, h * 0.18f,
                            w * 0.20f, h * 0.42f,
                            w * 0.88f, h * 0.55f
                        )
                    }
                    val upperCrestBrush = Brush.linearGradient(
                        colors = listOf(
                            RibbonSkyCyan.copy(alpha = 0.36f),
                            Color.White.copy(alpha = 0.34f),
                            RibbonMagentaPink.copy(alpha = 0.34f)
                        )
                    )
                    val upperCrestStroke = Stroke(width = w * 0.10f, cap = StrokeCap.Round)

                    val lowerWave = Path().apply {
                        moveTo(-w * 0.12f, h * 0.85f)
                        cubicTo(
                            w * 0.30f, h * 0.64f,
                            w * 0.72f, h * 0.98f,
                            w * 1.16f, h * 0.75f
                        )
                    }
                    val lowerBrush = Brush.horizontalGradient(
                        colors = listOf(
                            RibbonCobalt.copy(alpha = 0.50f),
                            RibbonMagentaPink.copy(alpha = 0.42f),
                            RibbonElectricViolet.copy(alpha = 0.50f)
                        )
                    )
                    val lowerStroke = Stroke(width = w * 0.20f, cap = StrokeCap.Round)

                    onDrawBehind {
                        drawCircle(brush = orbCyan, center = Offset(w * 0.20f, h * 0.14f), radius = w * 0.65f)
                        drawCircle(brush = orbPink, center = Offset(w * 0.86f, h * 0.32f), radius = w * 0.58f)
                        drawCircle(brush = orbViolet, center = Offset(w * 0.48f, h * 0.52f), radius = w * 0.60f)
                        drawPath(path = upperCrest, brush = upperCrestBrush, style = upperCrestStroke)
                        drawPath(path = ribbonPath, brush = outerBrush, style = outerStroke)
                        drawPath(path = ribbonPath, brush = innerBrush, style = innerStroke)
                        drawPath(path = ribbonPath, brush = specularBrush, style = specularStroke)
                        drawPath(path = lowerWave, brush = lowerBrush, style = lowerStroke)
                    }
                }
        )
        content()
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 26.dp,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    alphaLevel: Float = 0.58f,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .shadow(
                elevation = 4.dp,
                shape = shape,
                ambientColor = RibbonElectricViolet.copy(alpha = 0.20f),
                spotColor = RibbonCobalt.copy(alpha = 0.22f)
            )
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = (alphaLevel + 0.14f).coerceAtMost(0.92f)),
                        Color(0xFFF3EEFF).copy(alpha = alphaLevel),
                        Color(0xFFE7EBFF).copy(alpha = (alphaLevel - 0.05f).coerceAtLeast(0.35f))
                    )
                )
            )
            .border(
                width = 1.25.dp,
                brush = Brush.linearGradient(
                    colors = listOf(GlassBorderBright, GlassBorderSubtle, GlassBorderBright)
                ),
                shape = shape
            )
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

@Composable
fun CobaltGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 26.dp,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .shadow(
                elevation = 5.dp,
                shape = shape,
                ambientColor = RibbonCobalt.copy(alpha = 0.30f),
                spotColor = RibbonElectricViolet.copy(alpha = 0.32f)
            )
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(CobaltCardStart, CobaltCardEnd)
                )
            )
            .border(
                width = 1.25.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.62f),
                        Color.White.copy(alpha = 0.20f)
                    )
                ),
                shape = shape
            )
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

@Composable
fun GlossyGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    testTag: String = "glossy_button"
) {
    val shape = RoundedCornerShape(20.dp)
    val gradient = if (enabled) {
        Brush.horizontalGradient(
            colors = listOf(RibbonCobalt, RibbonElectricViolet, RibbonMagentaPink)
        )
    } else {
        Brush.horizontalGradient(
            colors = listOf(
                RibbonCobalt.copy(alpha = 0.4f),
                RibbonElectricViolet.copy(alpha = 0.4f)
            )
        )
    }
    Box(
        modifier = modifier
            .testTag(testTag)
            .minimumInteractiveComponentSize()
            .height(54.dp)
            .shadow(
                elevation = if (enabled) 4.dp else 0.dp,
                shape = shape,
                ambientColor = RibbonElectricViolet.copy(alpha = 0.4f),
                spotColor = RibbonMagentaPink.copy(alpha = 0.4f)
            )
            .clip(shape)
            .background(gradient)
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = 0.55f),
                shape = shape
            )
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        // Top glossy sheen highlight
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.White.copy(alpha = 0.28f), Color.Transparent)
                    )
                )
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 20.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun VitalyLogoMark(modifier: Modifier = Modifier, size: Dp = 36.dp) {
    Spacer(
        modifier = modifier
            .size(size)
            .drawWithCache {
                val w = this.size.width
                val h = this.size.height
                val bgBrush = Brush.linearGradient(
                    colors = listOf(RibbonCobalt, RibbonElectricViolet, RibbonMagentaPink)
                )
                val vPath = Path().apply {
                    moveTo(w * 0.27f, h * 0.30f)
                    lineTo(w * 0.50f, h * 0.73f)
                    lineTo(w * 0.73f, h * 0.30f)
                }
                val vStroke = Stroke(width = w * 0.13f, cap = StrokeCap.Round)
                val pulse = Path().apply {
                    moveTo(w * 0.20f, h * 0.52f)
                    lineTo(w * 0.36f, h * 0.52f)
                    lineTo(w * 0.44f, h * 0.38f)
                    lineTo(w * 0.53f, h * 0.60f)
                    lineTo(w * 0.63f, h * 0.48f)
                    lineTo(w * 0.80f, h * 0.48f)
                }
                val pulseStroke = Stroke(width = w * 0.055f, cap = StrokeCap.Round)
                onDrawBehind {
                    drawCircle(brush = bgBrush, radius = w / 2f)
                    drawPath(path = vPath, color = Color.White, style = vStroke)
                    drawPath(path = pulse, color = RibbonSkyCyan, style = pulseStroke)
                }
            }
    )
}

enum class VitalyNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("home", "Home", Icons.Filled.Home, Icons.Outlined.Home),
    PROGRESS("progress", "Progress", Icons.Filled.ShowChart, Icons.Outlined.ShowChart),
    COACH("coach", "AI Coach", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome),
    ACTIVITY("activity", "Activity", Icons.Filled.DirectionsRun, Icons.Outlined.DirectionsRun),
    PROFILE("profile", "Profile", Icons.Filled.Person, Icons.Outlined.Person)
}

@Composable
fun VitalyBottomNavBar(
    currentRoute: String?,
    onSelectTab: (VitalyNavTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = Color.White.copy(alpha = 0.78f),
            border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.90f)),
            shadowElevation = 5.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                VitalyNavTab.entries.forEach { tab ->
                    val selected = currentRoute == tab.route
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("nav_${tab.route}")
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(22.dp))
                            .then(
                                if (selected) {
                                    Modifier.background(
                                        Brush.horizontalGradient(
                                            colors = listOf(
                                                RibbonCobalt.copy(alpha = 0.18f),
                                                RibbonElectricViolet.copy(alpha = 0.22f)
                                            )
                                        )
                                    )
                                } else Modifier
                            )
                            .clickable { onSelectTab(tab) }
                            .padding(vertical = 6.dp, horizontal = 4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .then(
                                    if (selected) {
                                        Modifier.background(
                                            Brush.linearGradient(
                                                colors = listOf(RibbonCobalt, RibbonElectricViolet)
                                            )
                                        )
                                    } else Modifier
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = tab.label,
                                tint = if (selected) Color.White else InkSecondary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (selected) InkPrimary else InkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
