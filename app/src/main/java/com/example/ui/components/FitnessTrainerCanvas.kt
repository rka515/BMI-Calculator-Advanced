package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.ExerciseAnimationType
import com.example.model.TrainerAvatar
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.RibbonCobalt
import com.example.ui.theme.RibbonElectricViolet
import com.example.ui.theme.RibbonMagentaPink
import com.example.ui.theme.RibbonSkyCyan
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class SkeletonPose(
    val head: Offset,
    val neck: Offset,
    val shoulderL: Offset,
    val shoulderR: Offset,
    val elbowL: Offset,
    val elbowR: Offset,
    val handL: Offset,
    val handR: Offset,
    val hipL: Offset,
    val hipR: Offset,
    val kneeL: Offset,
    val kneeR: Offset,
    val ankleL: Offset,
    val ankleR: Offset,
    val phaseLabel: String,
    val showWall: Boolean = false
)

@Composable
fun FitnessTrainerStage(
    animationType: ExerciseAnimationType,
    avatar: TrainerAvatar,
    isPlaying: Boolean,
    speedMultiplier: Float,
    modifier: Modifier = Modifier
) {
    val cycleMillis = (2600f / speedMultiplier).toInt().coerceIn(900, 6000)
    val transition = rememberInfiniteTransition(label = "trainer_motion")
    val rawPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = cycleMillis, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "exercise_cycle"
    )
    val effectivePhase = if (isPlaying) rawPhase else 0.25f
    val smoothWave = (0.5f - 0.5f * cos(effectivePhase * 2f * PI.toFloat()))
    val signedWave = sin(effectivePhase * 2f * PI.toFloat())

    val pose = computePose(animationType, smoothWave, signedWave)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(270.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.65f),
                        Color(0xFFE7DEFF).copy(alpha = 0.55f),
                        Color(0xFFD6DCFF).copy(alpha = 0.65f)
                    )
                )
            )
            .border(1.2.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(26.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Futuristic curved lavender studio backdrop arc
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        RibbonElectricViolet.copy(alpha = 0.16f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.5f, h * 0.45f),
                    radius = w * 0.48f
                ),
                center = Offset(w * 0.5f, h * 0.45f),
                radius = w * 0.48f
            )

            // Studio floor ellipse shadow
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        RibbonElectricViolet.copy(alpha = 0.26f),
                        Color.Transparent
                    )
                ),
                topLeft = Offset(w * 0.20f, h * 0.80f),
                size = Size(w * 0.60f, h * 0.12f)
            )

            // Studio wall prop for Wall Push-Ups
            if (pose.showWall) {
                val wallX = w * 0.78f
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.75f),
                            RibbonCobalt.copy(alpha = 0.25f)
                        ),
                        startX = wallX,
                        endX = w
                    ),
                    topLeft = Offset(wallX, h * 0.08f),
                    size = Size(w - wallX, h * 0.78f)
                )
                drawLine(
                    color = RibbonElectricViolet.copy(alpha = 0.65f),
                    start = Offset(wallX, h * 0.08f),
                    end = Offset(wallX, h * 0.86f),
                    strokeWidth = 3.dp.toPx()
                )
            }

            fun pt(norm: Offset): Offset = Offset(norm.x * w, norm.y * h)

            val head = pt(pose.head)
            val neck = pt(pose.neck)
            val shL = pt(pose.shoulderL)
            val shR = pt(pose.shoulderR)
            val elL = pt(pose.elbowL)
            val elR = pt(pose.elbowR)
            val haL = pt(pose.handL)
            val haR = pt(pose.handR)
            val hiL = pt(pose.hipL)
            val hiR = pt(pose.hipR)
            val knL = pt(pose.kneeL)
            val knR = pt(pose.kneeR)
            val anL = pt(pose.ankleL)
            val anR = pt(pose.ankleR)

            val limbScale = 0.96f

            // Back-side limbs (slightly deeper violet shade for genuine 3D depth)
            draw3DSegment(shL, elL, 14f * limbScale, isBack = true)
            draw3DSegment(elL, haL, 11f * limbScale, isBack = true)
            draw3DSegment(hiL, knL, 18f * limbScale, isBack = true)
            draw3DSegment(knL, anL, 14f * limbScale, isBack = true)
            drawSneaker(anL, facingRight = true, isBack = true)

            // Torso armor plate (pearl white + purple athletic trim + Vitaly V)
            draw3DTorso(shL, shR, hiL, hiR)

            // Front-side limbs
            draw3DSegment(hiR, knR, 19f * limbScale, isBack = false)
            draw3DSegment(knR, anR, 14.5f * limbScale, isBack = false)
            drawSneaker(anR, facingRight = true, isBack = false)

            draw3DSegment(shR, elR, 14.5f * limbScale, isBack = false)
            draw3DSegment(elR, haR, 11.5f * limbScale, isBack = false)

            // Glowing joint spheres
            listOf(shL, shR, elL, elR, knL, knR).forEach { joint ->
                drawCircle(
                    color = RibbonElectricViolet,
                    radius = 5.5f * limbScale,
                    center = joint
                )
                drawCircle(
                    color = RibbonSkyCyan.copy(alpha = 0.7f),
                    radius = 2.5f * limbScale,
                    center = joint
                )
            }

            // Hands
            drawCircle(color = Color(0xFF4523A0), radius = 6.5f, center = haL)
            drawCircle(color = Color.White, radius = 7f, center = haR)

            // Neck & Friendly 3D Purple-White Mascot Head
            drawLine(
                color = Color(0xFF5A2EE0),
                start = neck,
                end = head,
                strokeWidth = 11f * limbScale,
                cap = StrokeCap.Round
            )
            drawFuturisticHead(head, scale = 1.0f)
        }

        // Phase & Mascot Badge overlays
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.78f))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "Vitaly • 3D Coach",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = InkPrimary
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.horizontalGradient(listOf(RibbonCobalt, RibbonElectricViolet))
                    )
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = if (isPlaying) pose.phaseLabel else "Paused",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
            }
        }
    }
}

private fun DrawScope.draw3DSegment(
    start: Offset,
    end: Offset,
    thickness: Float,
    isBack: Boolean
) {
    // Base dark-violet athletic bodysuit layer
    drawLine(
        color = if (isBack) Color(0xFF3E1E94) else Color(0xFF5328C9),
        start = start,
        end = end,
        strokeWidth = thickness,
        cap = StrokeCap.Round
    )
    // Glossy pearl-white armor shell highlight along upper-left edge
    val offset = Offset(-thickness * 0.14f, -thickness * 0.14f)
    drawLine(
        brush = Brush.linearGradient(
            colors = if (isBack) {
                listOf(Color(0xFFDCD6FF), Color(0xFFB39DFF))
            } else {
                listOf(Color.White, Color(0xFFEBE4FF))
            },
            start = start,
            end = end
        ),
        start = start + offset,
        end = end + offset,
        strokeWidth = thickness * 0.56f,
        cap = StrokeCap.Round
    )
    // Neon purple energy seam
    drawLine(
        color = RibbonMagentaPink.copy(alpha = if (isBack) 0.4f else 0.75f),
        start = start,
        end = end,
        strokeWidth = 2.2f,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.draw3DTorso(
    shL: Offset,
    shR: Offset,
    hiL: Offset,
    hiR: Offset
) {
    val path = Path().apply {
        moveTo(shL.x, shL.y)
        lineTo(shR.x, shR.y)
        val midRight = Offset((shR.x + hiR.x) / 2f - 3f, (shR.y + hiR.y) / 2f)
        val midLeft = Offset((shL.x + hiL.x) / 2f + 3f, (shL.y + hiL.y) / 2f)
        quadraticTo(midRight.x, midRight.y, hiR.x, hiR.y)
        lineTo(hiL.x, hiL.y)
        quadraticTo(midLeft.x, midLeft.y, shL.x, shL.y)
        close()
    }
    drawPath(
        path = path,
        brush = Brush.linearGradient(
            colors = listOf(Color.White, Color(0xFFEDE6FF), Color(0xFF6B35F0))
        )
    )
    drawPath(
        path = path,
        color = RibbonElectricViolet.copy(alpha = 0.75f),
        style = Stroke(width = 2.5f)
    )
    // Vitaly V-emblem on chest
    val chestCenter = Offset((shL.x + shR.x) / 2f, (shL.y + hiL.y) * 0.42f + shL.y * 0.16f)
    val vPath = Path().apply {
        moveTo(chestCenter.x - 8f, chestCenter.y - 5f)
        lineTo(chestCenter.x, chestCenter.y + 6f)
        lineTo(chestCenter.x + 8f, chestCenter.y - 5f)
    }
    drawPath(
        path = vPath,
        color = RibbonElectricViolet,
        style = Stroke(width = 3.2f, cap = StrokeCap.Round)
    )
}

private fun DrawScope.drawSneaker(ankle: Offset, facingRight: Boolean, isBack: Boolean) {
    val dir = if (facingRight) 1f else -1f
    val shoeColor = if (isBack) Color(0xFFD0C4FF) else Color.White
    val soleColor = RibbonElectricViolet
    drawRoundRect(
        color = shoeColor,
        topLeft = Offset(ankle.x - 8f, ankle.y - 4f),
        size = Size(22f, 11f),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f)
    )
    drawLine(
        color = soleColor,
        start = Offset(ankle.x - 8f, ankle.y + 6f),
        end = Offset(ankle.x + 14f * dir, ankle.y + 6f),
        strokeWidth = 3.5f,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawFuturisticHead(center: Offset, scale: Float) {
    val r = 18.5f * scale
    // Friendly pearl-white and lavender athletic helmet shell
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White, Color(0xFFE6DDFF), Color(0xFF7B46F7)),
            center = Offset(center.x - r * 0.25f, center.y - r * 0.25f),
            radius = r * 1.35f
        ),
        radius = r,
        center = center
    )
    // Soft glossy purple-indigo visor face
    drawOval(
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFF3E2694), Color(0xFF7B3DF7), Color(0xFF9E7BFF))
        ),
        topLeft = Offset(center.x - r * 0.42f, center.y - r * 0.36f),
        size = Size(r * 1.28f, r * 0.88f)
    )
    // Friendly glowing cyan eyes
    drawOval(
        color = RibbonSkyCyan,
        topLeft = Offset(center.x - r * 0.12f, center.y - r * 0.12f),
        size = Size(r * 0.22f, r * 0.28f)
    )
    drawOval(
        color = RibbonSkyCyan,
        topLeft = Offset(center.x + r * 0.28f, center.y - r * 0.12f),
        size = Size(r * 0.22f, r * 0.28f)
    )
    // Subtle friendly smile arc & visor highlight
    drawLine(
        color = Color.White.copy(alpha = 0.78f),
        start = Offset(center.x - r * 0.15f, center.y - r * 0.24f),
        end = Offset(center.x + r * 0.45f, center.y - r * 0.18f),
        strokeWidth = 2.0f,
        cap = StrokeCap.Round
    )
}

private fun lerpOffset(a: Offset, b: Offset, t: Float): Offset =
    Offset(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)

private fun computePose(
    type: ExerciseAnimationType,
    wave: Float,
    signedWave: Float
): SkeletonPose {
    val sw = 0.052f
    val hw = 0.039f

    return when (type) {
        ExerciseAnimationType.SQUATS -> {
            val depth = wave
            val hipY = 0.49f + depth * 0.17f
            val torsoLean = depth * 0.05f
            val shY = 0.29f + depth * 0.19f
            val hipCenter = Offset(0.46f - torsoLean, hipY)
            val shCenter = Offset(0.50f + torsoLean * 0.5f, shY)
            val kneeX = 0.56f + depth * 0.06f
            val kneeY = 0.65f + depth * 0.02f
            SkeletonPose(
                head = Offset(shCenter.x + 0.01f, shCenter.y - 0.10f),
                neck = Offset(shCenter.x, shCenter.y - 0.04f),
                shoulderL = Offset(shCenter.x - sw * 0.7f, shCenter.y),
                shoulderR = Offset(shCenter.x + sw * 0.7f, shCenter.y),
                elbowL = Offset(shCenter.x + 0.07f + depth * 0.05f, shCenter.y + 0.05f - depth * 0.03f),
                elbowR = Offset(shCenter.x + 0.09f + depth * 0.06f, shCenter.y + 0.06f - depth * 0.04f),
                handL = Offset(shCenter.x + 0.14f + depth * 0.08f, shCenter.y + 0.02f - depth * 0.04f),
                handR = Offset(shCenter.x + 0.17f + depth * 0.09f, shCenter.y + 0.03f - depth * 0.05f),
                hipL = Offset(hipCenter.x - hw * 0.5f, hipCenter.y),
                hipR = Offset(hipCenter.x + hw * 0.5f, hipCenter.y),
                kneeL = Offset(kneeX - 0.03f, kneeY),
                kneeR = Offset(kneeX + 0.01f, kneeY + 0.01f),
                ankleL = Offset(0.45f, 0.81f),
                ankleR = Offset(0.50f, 0.82f),
                phaseLabel = if (depth > 0.55f) "Hold Squat" else if (signedWave > 0) "Lowering" else "Drive Up"
            )
        }

        ExerciseAnimationType.PUSH_UPS -> {
            val drop = wave * 0.10f
            val shCenter = Offset(0.67f, 0.59f + drop)
            val hipCenter = Offset(0.43f, 0.65f + drop * 0.55f)
            val ankle = Offset(0.21f, 0.78f)
            SkeletonPose(
                head = Offset(0.75f, 0.55f + drop),
                neck = Offset(0.71f, 0.57f + drop),
                shoulderL = Offset(shCenter.x - 0.01f, shCenter.y - 0.02f),
                shoulderR = Offset(shCenter.x + 0.01f, shCenter.y + 0.01f),
                elbowL = Offset(0.64f - wave * 0.03f, 0.68f + drop * 0.3f),
                elbowR = Offset(0.65f - wave * 0.04f, 0.70f + drop * 0.3f),
                handL = Offset(0.69f, 0.79f),
                handR = Offset(0.71f, 0.80f),
                hipL = Offset(hipCenter.x, hipCenter.y - 0.015f),
                hipR = Offset(hipCenter.x, hipCenter.y + 0.015f),
                kneeL = Offset(0.32f, 0.72f + drop * 0.25f),
                kneeR = Offset(0.32f, 0.73f + drop * 0.25f),
                ankleL = ankle,
                ankleR = Offset(ankle.x + 0.02f, ankle.y + 0.01f),
                phaseLabel = if (wave > 0.6f) "Chest Low" else "Pressing Up"
            )
        }

        ExerciseAnimationType.WALL_PUSH_UPS -> {
            val lean = wave * 0.06f
            val shCenter = Offset(0.54f + lean, 0.34f + lean * 0.2f)
            val hipCenter = Offset(0.45f + lean * 0.6f, 0.56f)
            SkeletonPose(
                head = Offset(shCenter.x + 0.03f, shCenter.y - 0.11f),
                neck = Offset(shCenter.x + 0.01f, shCenter.y - 0.04f),
                shoulderL = Offset(shCenter.x - 0.02f, shCenter.y),
                shoulderR = Offset(shCenter.x + 0.02f, shCenter.y),
                elbowL = Offset(0.64f - wave * 0.04f, 0.39f + wave * 0.05f),
                elbowR = Offset(0.66f - wave * 0.04f, 0.41f + wave * 0.05f),
                handL = Offset(0.76f, 0.35f),
                handR = Offset(0.77f, 0.37f),
                hipL = Offset(hipCenter.x - 0.02f, hipCenter.y),
                hipR = Offset(hipCenter.x + 0.02f, hipCenter.y),
                kneeL = Offset(0.39f + lean * 0.3f, 0.69f),
                kneeR = Offset(0.41f + lean * 0.3f, 0.69f),
                ankleL = Offset(0.34f, 0.82f),
                ankleR = Offset(0.37f, 0.82f),
                phaseLabel = if (wave > 0.55f) "Lean In" else "Push Back",
                showWall = true
            )
        }

        ExerciseAnimationType.LUNGES -> {
            val drop = wave * 0.14f
            val stride = wave * 0.10f
            val shCenter = Offset(0.49f + stride * 0.3f, 0.29f + drop)
            val hipCenter = Offset(0.48f + stride * 0.3f, 0.50f + drop)
            SkeletonPose(
                head = Offset(shCenter.x + 0.01f, shCenter.y - 0.10f),
                neck = Offset(shCenter.x, shCenter.y - 0.04f),
                shoulderL = Offset(shCenter.x - sw * 0.6f, shCenter.y),
                shoulderR = Offset(shCenter.x + sw * 0.6f, shCenter.y),
                elbowL = Offset(shCenter.x - 0.07f, shCenter.y + 0.11f),
                elbowR = Offset(shCenter.x + 0.07f, shCenter.y + 0.11f),
                handL = Offset(hipCenter.x - 0.04f, hipCenter.y - 0.01f),
                handR = Offset(hipCenter.x + 0.04f, hipCenter.y - 0.01f),
                hipL = Offset(hipCenter.x - 0.02f, hipCenter.y),
                hipR = Offset(hipCenter.x + 0.02f, hipCenter.y),
                kneeL = Offset(0.39f - stride * 0.3f, 0.66f + drop * 0.65f),
                kneeR = Offset(0.58f + stride * 0.8f, 0.65f + drop * 0.15f),
                ankleL = Offset(0.31f - stride * 0.5f, 0.81f),
                ankleR = Offset(0.58f + stride * 0.8f, 0.82f),
                phaseLabel = if (wave > 0.55f) "90° Lunge" else "Step & Return"
            )
        }

        ExerciseAnimationType.PLANKS -> {
            val breath = sin(wave * PI.toFloat()) * 0.012f
            SkeletonPose(
                head = Offset(0.74f, 0.58f - breath),
                neck = Offset(0.70f, 0.61f - breath),
                shoulderL = Offset(0.66f, 0.62f - breath),
                shoulderR = Offset(0.67f, 0.64f - breath),
                elbowL = Offset(0.66f, 0.77f),
                elbowR = Offset(0.68f, 0.78f),
                handL = Offset(0.74f, 0.77f),
                handR = Offset(0.76f, 0.78f),
                hipL = Offset(0.43f, 0.67f - breath * 1.4f),
                hipR = Offset(0.43f, 0.69f - breath * 1.4f),
                kneeL = Offset(0.31f, 0.72f),
                kneeR = Offset(0.31f, 0.73f),
                ankleL = Offset(0.20f, 0.78f),
                ankleR = Offset(0.22f, 0.79f),
                phaseLabel = "Core Braced Hold"
            )
        }

        ExerciseAnimationType.GLUTE_BRIDGES -> {
            val lift = wave * 0.14f
            val shCenter = Offset(0.32f, 0.75f)
            val hipCenter = Offset(0.50f, 0.75f - lift)
            SkeletonPose(
                head = Offset(0.22f, 0.73f),
                neck = Offset(0.27f, 0.74f),
                shoulderL = Offset(shCenter.x, shCenter.y - 0.02f),
                shoulderR = Offset(shCenter.x, shCenter.y + 0.02f),
                elbowL = Offset(0.42f, 0.78f),
                elbowR = Offset(0.43f, 0.79f),
                handL = Offset(0.53f, 0.79f),
                handR = Offset(0.54f, 0.80f),
                hipL = Offset(hipCenter.x, hipCenter.y - 0.015f),
                hipR = Offset(hipCenter.x, hipCenter.y + 0.015f),
                kneeL = Offset(0.63f, 0.59f - lift * 0.2f),
                kneeR = Offset(0.65f, 0.60f - lift * 0.2f),
                ankleL = Offset(0.71f, 0.79f),
                ankleR = Offset(0.73f, 0.80f),
                phaseLabel = if (wave > 0.55f) "Bridge Squeeze" else "Slow Lower"
            )
        }

        ExerciseAnimationType.STRETCHING -> {
            val bend = signedWave * 0.09f
            val shCenter = Offset(0.50f + bend, 0.30f + kotlin.math.abs(bend) * 0.2f)
            val hipCenter = Offset(0.50f - bend * 0.2f, 0.51f)
            SkeletonPose(
                head = Offset(shCenter.x + bend * 0.4f, shCenter.y - 0.10f),
                neck = Offset(shCenter.x, shCenter.y - 0.04f),
                shoulderL = Offset(shCenter.x - sw, shCenter.y),
                shoulderR = Offset(shCenter.x + sw, shCenter.y),
                elbowL = Offset(shCenter.x - sw - 0.04f, shCenter.y + 0.11f),
                elbowR = Offset(shCenter.x + sw + 0.02f + bend * 0.5f, shCenter.y - 0.12f),
                handL = Offset(hipCenter.x - hw - 0.03f, hipCenter.y + 0.04f),
                handR = Offset(shCenter.x + bend * 1.2f - 0.02f, shCenter.y - 0.20f),
                hipL = Offset(hipCenter.x - hw, hipCenter.y),
                hipR = Offset(hipCenter.x + hw, hipCenter.y),
                kneeL = Offset(0.45f, 0.67f),
                kneeR = Offset(0.55f, 0.67f),
                ankleL = Offset(0.43f, 0.82f),
                ankleR = Offset(0.57f, 0.82f),
                phaseLabel = "Deep Side Reach"
            )
        }

        ExerciseAnimationType.JUMPING_JACKS -> {
            val jump = wave
            val bounceY = -sin(jump * PI.toFloat()) * 0.04f
            val spread = jump * 0.09f
            val shCenter = Offset(0.50f, 0.29f + bounceY)
            val hipCenter = Offset(0.50f, 0.50f + bounceY)
            val armOpenL = lerpOffset(Offset(0.40f, 0.48f), Offset(0.36f, 0.14f), jump)
            val armOpenR = lerpOffset(Offset(0.60f, 0.48f), Offset(0.64f, 0.14f), jump)
            val handL = lerpOffset(Offset(0.40f, 0.56f), Offset(0.46f, 0.09f), jump)
            val handR = lerpOffset(Offset(0.60f, 0.56f), Offset(0.54f, 0.09f), jump)
            SkeletonPose(
                head = Offset(0.50f, 0.19f + bounceY),
                neck = Offset(0.50f, 0.25f + bounceY),
                shoulderL = Offset(shCenter.x - sw, shCenter.y),
                shoulderR = Offset(shCenter.x + sw, shCenter.y),
                elbowL = armOpenL,
                elbowR = armOpenR,
                handL = handL,
                handR = handR,
                hipL = Offset(hipCenter.x - hw, hipCenter.y),
                hipR = Offset(hipCenter.x + hw, hipCenter.y),
                kneeL = Offset(0.47f - spread * 0.6f, 0.66f + bounceY),
                kneeR = Offset(0.53f + spread * 0.6f, 0.66f + bounceY),
                ankleL = Offset(0.47f - spread, 0.82f + bounceY),
                ankleR = Offset(0.53f + spread, 0.82f + bounceY),
                phaseLabel = if (jump > 0.5f) "Wide Reach" else "Light Hop"
            )
        }

        ExerciseAnimationType.ARM_RAISES -> {
            val lift = wave
            val shCenter = Offset(0.50f, 0.30f)
            val hipCenter = Offset(0.50f, 0.51f)
            val elbowL = lerpOffset(Offset(0.40f, 0.41f), Offset(0.32f, 0.30f), lift)
            val elbowR = lerpOffset(Offset(0.60f, 0.41f), Offset(0.68f, 0.30f), lift)
            val handL = lerpOffset(Offset(0.39f, 0.53f), Offset(0.22f, 0.29f), lift)
            val handR = lerpOffset(Offset(0.61f, 0.53f), Offset(0.78f, 0.29f), lift)
            SkeletonPose(
                head = Offset(0.50f, 0.20f),
                neck = Offset(0.50f, 0.26f),
                shoulderL = Offset(shCenter.x - sw, shCenter.y),
                shoulderR = Offset(shCenter.x + sw, shCenter.y),
                elbowL = elbowL,
                elbowR = elbowR,
                handL = handL,
                handR = handR,
                hipL = Offset(hipCenter.x - hw, hipCenter.y),
                hipR = Offset(hipCenter.x + hw, hipCenter.y),
                kneeL = Offset(0.46f, 0.66f),
                kneeR = Offset(0.54f, 0.66f),
                ankleL = Offset(0.46f, 0.82f),
                ankleR = Offset(0.54f, 0.82f),
                phaseLabel = if (lift > 0.55f) "Shoulder Level" else "Controlled Lower"
            )
        }

        ExerciseAnimationType.HIGH_KNEES -> {
            val alt = signedWave
            val leftUp = (-alt).coerceAtLeast(0f)
            val rightUp = alt.coerceAtLeast(0f)
            val shCenter = Offset(0.50f, 0.29f)
            val hipCenter = Offset(0.50f, 0.50f)
            SkeletonPose(
                head = Offset(0.50f, 0.19f),
                neck = Offset(0.50f, 0.25f),
                shoulderL = Offset(shCenter.x - sw, shCenter.y),
                shoulderR = Offset(shCenter.x + sw, shCenter.y),
                elbowL = Offset(0.40f, 0.40f - rightUp * 0.04f),
                elbowR = Offset(0.60f, 0.40f - leftUp * 0.04f),
                handL = Offset(0.43f, 0.35f - rightUp * 0.08f),
                handR = Offset(0.57f, 0.35f - leftUp * 0.08f),
                hipL = Offset(hipCenter.x - hw, hipCenter.y),
                hipR = Offset(hipCenter.x + hw, hipCenter.y),
                kneeL = Offset(0.45f, 0.66f - leftUp * 0.16f),
                kneeR = Offset(0.55f, 0.66f - rightUp * 0.16f),
                ankleL = Offset(0.45f, 0.82f - leftUp * 0.17f),
                ankleR = Offset(0.55f, 0.82f - rightUp * 0.17f),
                phaseLabel = "Alternating Drive"
            )
        }
    }
}
