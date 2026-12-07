package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.GuestImportSummary
import com.example.ui.theme.BmiObesityColor
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.RibbonCobalt
import com.example.ui.theme.RibbonElectricViolet
import com.example.ui.theme.RibbonMagentaPink
import com.example.viewmodel.LoginPromptReason

@Composable
fun GuestLoginPromptCard(
    reason: LoginPromptReason,
    isSigningIn: Boolean,
    errorMessage: String?,
    onLoginClick: () -> Unit,
    onCreateAccountClick: () -> Unit,
    onContinueAsGuestClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier.testTag("guest_login_prompt_card"),
        contentPadding = PaddingValues(20.dp),
        alphaLevel = 0.78f
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(RibbonCobalt, RibbonElectricViolet, RibbonMagentaPink)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = reason.title,
                style = MaterialTheme.typography.headlineMedium,
                color = InkPrimary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = reason.description,
                style = MaterialTheme.typography.bodyMedium,
                color = InkSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(12.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(RibbonElectricViolet.copy(alpha = 0.08f))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Account Benefits",
                    style = MaterialTheme.typography.labelLarge,
                    color = RibbonElectricViolet
                )
                Text(
                    text = "• AI Health Coach & custom 7-day meal plans",
                    style = MaterialTheme.typography.labelMedium,
                    color = InkPrimary
                )
                Text(
                    text = "• Weekly AI insights & cloud sync",
                    style = MaterialTheme.typography.labelMedium,
                    color = InkPrimary
                )
                Text(
                    text = "• Local guest records preserved",
                    style = MaterialTheme.typography.labelMedium,
                    color = InkPrimary
                )
            }

            if (!errorMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(BmiObesityColor.copy(alpha = 0.12f))
                        .padding(10.dp)
                ) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = BmiObesityColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            GlossyGradientButton(
                text = if (isSigningIn) "Connecting..." else "Login",
                icon = Icons.Filled.LockOpen,
                enabled = !isSigningIn,
                testTag = "prompt_login_button",
                modifier = Modifier.fillMaxWidth(),
                onClick = onLoginClick
            )

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = onCreateAccountClick,
                enabled = !isSigningIn,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.2.dp, RibbonElectricViolet.copy(alpha = 0.55f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = Color.White.copy(alpha = 0.72f),
                    contentColor = InkPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("prompt_create_account_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.PersonAdd,
                    contentDescription = null,
                    tint = RibbonElectricViolet,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Create Account",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = InkPrimary
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            TextButton(
                onClick = onContinueAsGuestClick,
                enabled = !isSigningIn,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("prompt_continue_guest_button")
            ) {
                Text(
                    text = "Continue Browsing as Guest",
                    style = MaterialTheme.typography.labelLarge,
                    color = InkSecondary
                )
            }
        }
    }
}

@Composable
fun GuestLoginPromptDialog(
    reason: LoginPromptReason,
    isSigningIn: Boolean,
    errorMessage: String?,
    onLoginClick: () -> Unit,
    onCreateAccountClick: () -> Unit,
    onContinueAsGuestClick: () -> Unit
) {
    Dialog(onDismissRequest = { if (!isSigningIn) onContinueAsGuestClick() }) {
        GuestLoginPromptCard(
            reason = reason,
            isSigningIn = isSigningIn,
            errorMessage = errorMessage,
            onLoginClick = onLoginClick,
            onCreateAccountClick = onCreateAccountClick,
            onContinueAsGuestClick = onContinueAsGuestClick
        )
    }
}

@Composable
fun GuestImportDialog(
    summary: GuestImportSummary,
    isImporting: Boolean,
    onConfirmImport: () -> Unit,
    onKeepLocalOnly: () -> Unit
) {
    Dialog(onDismissRequest = { if (!isImporting) onKeepLocalOnly() }) {
        GlassCard(
            modifier = Modifier.testTag("guest_import_dialog"),
            contentPadding = PaddingValues(20.dp),
            alphaLevel = 0.84f
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(listOf(RibbonCobalt, RibbonElectricViolet))
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.CloudUpload,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Import Guest Records?",
                    style = MaterialTheme.typography.headlineMedium,
                    color = InkPrimary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Sync ${summary.unsyncedWeightLogCount} BMI check-in(s) and ${summary.unsyncedWellnessDayCount} wellness day(s) saved on this device?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Existing records stay intact with no duplicates.",
                    style = MaterialTheme.typography.labelSmall,
                    color = RibbonCobalt,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(16.dp))

                if (isImporting) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(vertical = 12.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = RibbonElectricViolet,
                            strokeWidth = 2.5.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Syncing safely to your account...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkPrimary
                        )
                    }
                } else {
                    GlossyGradientButton(
                        text = "Import & Sync to Account",
                        icon = Icons.Filled.CloudUpload,
                        testTag = "confirm_import_guest_data",
                        modifier = Modifier.fillMaxWidth(),
                        onClick = onConfirmImport
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedButton(
                        onClick = onKeepLocalOnly,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, InkSecondary.copy(alpha = 0.35f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color.White.copy(alpha = 0.65f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("decline_import_guest_data")
                    ) {
                        Text(
                            text = "Keep on Device Only",
                            style = MaterialTheme.typography.labelLarge,
                            color = InkSecondary
                        )
                    }
                }
            }
        }
    }
}
