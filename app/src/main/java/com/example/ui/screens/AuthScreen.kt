package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.auth.onGoogleSignInClicked
import com.example.ui.components.GlassCard
import com.example.ui.components.GlossyGradientButton
import com.example.ui.components.VitalyLogoMark
import com.example.ui.theme.BmiObesityColor
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.RibbonCobalt
import com.example.ui.theme.RibbonElectricViolet
import com.example.ui.theme.RibbonMagentaPink
import com.example.ui.theme.RibbonSkyCyan
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AuthScreen(
    onContinueAsGuest: () -> Unit,
    onAuthSuccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isSigningIn by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val pulseTransition = rememberInfiniteTransition(label = "welcome_halo")
    val haloPhase by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "halo_phase"
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        val minViewportHeight = maxHeight

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .heightIn(min = minViewportHeight)
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.weight(0.75f))

            // Centered Glossy 3D Glass Halo + VITALY Logo
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(vertical = 16.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(210.dp)
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = 1f + sin(haloPhase) * 0.035f
                                scaleY = 1f + cos(haloPhase) * 0.035f
                            }
                    ) {
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val r = size.minDimension / 2f

                        // Soft glowing aura
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    RibbonElectricViolet.copy(alpha = 0.28f),
                                    RibbonSkyCyan.copy(alpha = 0.16f),
                                    Color.Transparent
                                ),
                                center = Offset(cx, cy),
                                radius = r
                            ),
                            center = Offset(cx, cy),
                            radius = r
                        )

                        // Floating 3D glossy ribbon ring
                        drawCircle(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    RibbonSkyCyan.copy(alpha = 0.65f),
                                    RibbonCobalt.copy(alpha = 0.72f),
                                    RibbonElectricViolet.copy(alpha = 0.80f),
                                    RibbonMagentaPink.copy(alpha = 0.72f),
                                    Color.White.copy(alpha = 0.85f),
                                    RibbonSkyCyan.copy(alpha = 0.65f)
                                )
                            ),
                            radius = r * 0.68f,
                            center = Offset(cx, cy),
                            style = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round)
                        )

                        // Delicate specular rim
                        drawCircle(
                            color = Color.White.copy(alpha = 0.70f),
                            radius = r * 0.76f,
                            center = Offset(cx, cy),
                            style = Stroke(width = 1.5.dp.toPx())
                        )
                    }

                    // Frosted center medallion containing Vitaly Logo Mark
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(118.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.82f),
                                        Color(0xFFEDE8FF).copy(alpha = 0.68f)
                                    )
                                )
                            )
                            .border(1.5.dp, Color.White.copy(alpha = 0.90f), CircleShape)
                    ) {
                        VitalyLogoMark(size = 76.dp)
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = "VITALY",
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 6.sp
                    ),
                    color = InkPrimary
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            // Minimal Frosted Glass Action Capsule
            GlassCard(
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxWidth(),
                cornerRadius = 30.dp,
                contentPadding = PaddingValues(20.dp),
                alphaLevel = 0.66f
            ) {
                if (errorMessage != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(BmiObesityColor.copy(alpha = 0.12f))
                            .padding(12.dp)
                    ) {
                        Text(
                            text = errorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = BmiObesityColor
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }

                GlossyGradientButton(
                    text = "Continue as Guest",
                    icon = Icons.AutoMirrored.Filled.ArrowForward,
                    enabled = !isSigningIn,
                    testTag = "continue_as_guest_button",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onContinueAsGuest
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedButton(
                    onClick = {
                        errorMessage = null
                        isSigningIn = true
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = {
                                isSigningIn = false
                                onAuthSuccess()
                            },
                            onAuthError = { msg ->
                                isSigningIn = false
                                errorMessage = msg
                            },
                            scope = scope,
                            onAuthCancelled = {
                                isSigningIn = false
                            }
                        )
                    },
                    enabled = !isSigningIn,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.25.dp, Color.White.copy(alpha = 0.90f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color.White.copy(alpha = 0.62f),
                        contentColor = InkPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("entry_login_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PersonOutline,
                        contentDescription = null,
                        tint = RibbonElectricViolet,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isSigningIn) "Connecting..." else "Login / Sign Up",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = InkPrimary
                    )
                }
            }
        }
    }
}
