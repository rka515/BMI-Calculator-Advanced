package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.auth.signOut
import com.example.data.GuestImportSummary
import com.example.domain.BmiCalculator
import com.example.model.ActivityLevel
import com.example.model.FitnessGoal
import com.example.model.GenderOption
import com.example.model.TrainerAvatar
import com.example.model.UnitSystem
import com.example.model.UserProfile
import com.example.ui.components.CobaltGlassCard
import com.example.ui.components.GlassCard
import com.example.ui.components.GlossyGradientButton
import com.example.ui.theme.BmiObesityColor
import com.example.ui.theme.HeroGoldHighlight
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.RibbonCobalt
import com.example.ui.theme.RibbonElectricViolet

@Composable
fun ProfileScreen(
    isAuthenticated: Boolean,
    isSigningIn: Boolean,
    authErrorMessage: String?,
    profile: UserProfile?,
    guestImportSummary: GuestImportSummary,
    isImportingGuestData: Boolean,
    onSaveProfile: (
        displayName: String,
        age: Int,
        gender: GenderOption,
        heightCm: Double,
        currentWeightKg: Double,
        goalWeightKg: Double,
        unitSystem: UnitSystem,
        activityLevel: ActivityLevel,
        fitnessGoal: FitnessGoal,
        trainerAvatar: TrainerAvatar,
        dietPreferences: String,
        allergies: String
    ) -> Unit,
    onRequestImportGuestData: () -> Unit,
    onLoginClick: () -> Unit,
    onCreateAccountClick: () -> Unit,
    onOpenNutritionGuide: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var syncedUid by rememberSaveable { mutableStateOf("") }
    var displayName by rememberSaveable { mutableStateOf("Guest") }
    var ageInput by rememberSaveable { mutableStateOf("26") }
    var gender by rememberSaveable { mutableStateOf(GenderOption.PREFER_NOT_TO_SAY) }
    var unitSystem by rememberSaveable { mutableStateOf(UnitSystem.METRIC) }
    var heightInput by rememberSaveable { mutableStateOf("170") }
    var currentWeightInput by rememberSaveable { mutableStateOf("65") }
    var goalWeightInput by rememberSaveable { mutableStateOf("63") }
    var activityLevel by rememberSaveable { mutableStateOf(ActivityLevel.MODERATE) }
    var fitnessGoal by rememberSaveable { mutableStateOf(FitnessGoal.MAINTENANCE) }
    var trainerAvatar by rememberSaveable { mutableStateOf(TrainerAvatar.MALE) }
    var dietPreferences by rememberSaveable { mutableStateOf("") }
    var allergies by rememberSaveable { mutableStateOf("") }
    var validationError by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(profile) {
        if (profile != null && syncedUid != profile.userId) {
            syncedUid = profile.userId
            displayName = profile.displayName
            ageInput = profile.age.toString()
            gender = GenderOption.fromWire(profile.gender)
            unitSystem = UnitSystem.fromWire(profile.unitSystem)
            heightInput = String.format("%.0f", profile.heightCm)
            currentWeightInput = if (unitSystem == UnitSystem.METRIC) {
                String.format("%.1f", profile.currentWeightKg)
            } else {
                String.format("%.1f", BmiCalculator.kgToLbs(profile.currentWeightKg))
            }
            goalWeightInput = if (unitSystem == UnitSystem.METRIC) {
                String.format("%.1f", profile.goalWeightKg)
            } else {
                String.format("%.1f", BmiCalculator.kgToLbs(profile.goalWeightKg))
            }
            activityLevel = ActivityLevel.fromWire(profile.activityLevel)
            fitnessGoal = FitnessGoal.fromWire(profile.fitnessGoal)
            trainerAvatar = TrainerAvatar.fromWire(profile.trainerAvatar)
            dietPreferences = profile.dietPreferences.orEmpty()
            allergies = profile.allergies.orEmpty()
        }
    }

    val weightUnit = if (unitSystem == UnitSystem.METRIC) "kg" else "lbs"

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = if (isAuthenticated) "Profile" else "Guest Profile",
                style = MaterialTheme.typography.headlineLarge,
                color = InkPrimary
            )

            CobaltGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Person,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = if (isAuthenticated) displayName else "Guest Mode",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                        Text(
                            text = if (isAuthenticated) {
                                profile?.email ?: "Signed in"
                            } else {
                                "${guestImportSummary.totalLocalWeightLogCount} saved on device"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                    }
                }
            }

            if (!isAuthenticated) {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Vitaly Account",
                        style = MaterialTheme.typography.titleLarge,
                        color = InkPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Unlock AI Coach, 7-day meal plans, and cloud sync.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkSecondary
                    )

                    if (!authErrorMessage.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(BmiObesityColor.copy(alpha = 0.12f))
                                .padding(10.dp)
                        ) {
                            Text(
                                text = authErrorMessage,
                                style = MaterialTheme.typography.bodyMedium,
                                color = BmiObesityColor
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    GlossyGradientButton(
                        text = if (isSigningIn) "Connecting..." else "Login",
                        icon = Icons.Filled.LockOpen,
                        enabled = !isSigningIn,
                        testTag = "profile_login_button",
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
                            .testTag("profile_create_account_button")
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

                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onOpenNutritionGuide,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, RibbonCobalt.copy(alpha = 0.45f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color.White.copy(alpha = 0.55f),
                            contentColor = RibbonCobalt
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("profile_nutrition_guide_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MenuBook,
                            contentDescription = null,
                            tint = RibbonCobalt,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Nutrition Guide",
                            style = MaterialTheme.typography.labelLarge,
                            color = RibbonCobalt
                        )
                    }
                }
            } else if (guestImportSummary.hasUnsyncedRecords) {
                val totalToSync = guestImportSummary.unsyncedWeightLogCount + guestImportSummary.unsyncedWellnessDayCount
                CobaltGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Text(
                        text = "Unsynced Guest Records Found",
                        style = MaterialTheme.typography.titleLarge,
                        color = HeroGoldHighlight
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${guestImportSummary.unsyncedWeightLogCount} BMI check-in(s) and ${guestImportSummary.unsyncedWellnessDayCount} wellness day(s) are saved locally on this device.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.92f)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    GlossyGradientButton(
                        text = if (isImportingGuestData) "Syncing..." else "Sync $totalToSync Record(s)",
                        icon = Icons.Filled.CloudUpload,
                        enabled = !isImportingGuestData,
                        testTag = "profile_sync_guest_button",
                        modifier = Modifier.fillMaxWidth(),
                        onClick = onRequestImportGuestData
                    )
                }
            }

            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Measurements & Preferences", style = MaterialTheme.typography.titleLarge, color = InkPrimary)
                Spacer(modifier = Modifier.height(10.dp))

                GlassInputField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = "Display Name",
                    testTag = "profile_name_input",
                    keyboardType = KeyboardType.Text,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    GlassInputField(
                        value = ageInput,
                        onValueChange = { ageInput = it },
                        label = "Age",
                        testTag = "profile_age_input",
                        modifier = Modifier.weight(0.7f)
                    )
                    GlassInputField(
                        value = heightInput,
                        onValueChange = { heightInput = it },
                        label = "Height (cm)",
                        testTag = "profile_height_input",
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    GlassInputField(
                        value = currentWeightInput,
                        onValueChange = { currentWeightInput = it },
                        label = "Current ($weightUnit)",
                        testTag = "profile_weight_input",
                        modifier = Modifier.weight(1f)
                    )
                    GlassInputField(
                        value = goalWeightInput,
                        onValueChange = { goalWeightInput = it },
                        label = "Goal ($weightUnit)",
                        testTag = "profile_goal_weight_input",
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text("Units", style = MaterialTheme.typography.labelMedium, color = InkSecondary)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    UnitSystem.entries.forEach { u ->
                        val selected = unitSystem == u
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) RibbonCobalt else Color.White.copy(0.6f))
                                .clickable { unitSystem = u }
                                .padding(vertical = 8.dp)
                        ) {
                            Text(u.label, style = MaterialTheme.typography.labelMedium, color = if (selected) Color.White else InkPrimary)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text("Primary Wellness Goal", style = MaterialTheme.typography.labelMedium, color = InkSecondary)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    FitnessGoal.entries.forEach { g ->
                        val selected = fitnessGoal == g
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) RibbonElectricViolet else Color.White.copy(0.6f))
                                .clickable { fitnessGoal = g }
                                .padding(vertical = 8.dp, horizontal = 4.dp)
                        ) {
                            Text(g.label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = if (selected) Color.White else InkPrimary)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text("Activity Level", style = MaterialTheme.typography.labelMedium, color = InkSecondary)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ActivityLevel.entries.forEach { a ->
                        val selected = activityLevel == a
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) RibbonCobalt else Color.White.copy(0.6f))
                                .clickable { activityLevel = a }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(a.label, style = MaterialTheme.typography.labelMedium, color = if (selected) Color.White else InkPrimary)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                GlassInputField(
                    value = dietPreferences,
                    onValueChange = { dietPreferences = it },
                    label = "Food & Cuisine Preferences",
                    testTag = "profile_diet_input",
                    keyboardType = KeyboardType.Text,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                GlassInputField(
                    value = allergies,
                    onValueChange = { allergies = it },
                    label = "Allergies / Restrictions",
                    testTag = "profile_allergies_input",
                    keyboardType = KeyboardType.Text,
                    modifier = Modifier.fillMaxWidth()
                )

                if (validationError != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(validationError.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = BmiObesityColor)
                }

                Spacer(modifier = Modifier.height(14.dp))
                GlossyGradientButton(
                    text = if (isAuthenticated) "Save Profile" else "Save Personal Profile (Sign In)",
                    icon = Icons.Filled.Save,
                    testTag = "profile_save_button",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        val age = ageInput.toIntOrNull()
                        val hCm = heightInput.toDoubleOrNull()
                        val rawCurr = currentWeightInput.toDoubleOrNull()
                        val rawGoal = goalWeightInput.toDoubleOrNull()
                        if (age == null || age !in 5..120 || hCm == null || hCm !in 50.0..260.0 || rawCurr == null || rawGoal == null) {
                            validationError = "Please enter valid numeric age, height, and weights."
                            return@GlossyGradientButton
                        }
                        val currKg = if (unitSystem == UnitSystem.METRIC) rawCurr else BmiCalculator.lbsToKg(rawCurr)
                        val goalKg = if (unitSystem == UnitSystem.METRIC) rawGoal else BmiCalculator.lbsToKg(rawGoal)
                        if (currKg !in 15.0..350.0 || goalKg !in 15.0..350.0) {
                            validationError = "Weights must be between 15 and 350 kg."
                            return@GlossyGradientButton
                        }
                        validationError = null
                        onSaveProfile(
                            displayName,
                            age,
                            gender,
                            hCm,
                            currKg,
                            goalKg,
                            unitSystem,
                            activityLevel,
                            fitnessGoal,
                            trainerAvatar,
                            dietPreferences,
                            allergies
                        )
                    }
                )
            }

            if (isAuthenticated) {
                OutlinedButton(
                    onClick = { signOut(credentialManager, scope) },
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = BmiObesityColor)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sign Out", color = BmiObesityColor, style = MaterialTheme.typography.titleMedium)
                }
            }

            Spacer(modifier = Modifier.height(92.dp))
        }
    }
}
