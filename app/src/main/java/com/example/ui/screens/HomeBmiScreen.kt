package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.BmiCalculator
import com.example.model.BmiResult
import com.example.model.GenderOption
import com.example.model.UnitSystem
import com.example.model.UserProfile
import com.example.ui.components.AnimatedBmiGauge
import com.example.ui.components.CobaltGlassCard
import com.example.ui.components.GlassCard
import com.example.ui.components.GlossyGradientButton
import com.example.ui.components.VitalyLogoMark
import com.example.ui.theme.BmiObesityColor
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.RibbonCobalt
import com.example.ui.theme.RibbonElectricViolet
import com.example.ui.theme.RibbonMagentaPink
import java.util.Calendar

@Composable
fun HomeBmiScreen(
    profile: UserProfile?,
    bmiResult: BmiResult,
    isAuthenticated: Boolean,
    onCalculateBmi: (weightKg: Double, heightCm: Double, ageYears: Int) -> Unit,
    onSaveBmiReading: (
        weightKg: Double,
        heightCm: Double,
        ageYears: Int,
        gender: GenderOption,
        unitSystem: UnitSystem,
        note: String?
    ) -> Unit,
    onUnitChanged: (UnitSystem) -> Unit,
    onOpenProfile: () -> Unit,
    onOpenNutritionGuide: () -> Unit,
    onOpenDietPlanner: () -> Unit,
    onOpenActivityStudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    var syncedProfileId by rememberSaveable { mutableStateOf("") }
    var unitSystem by rememberSaveable { mutableStateOf(UnitSystem.METRIC) }
    var gender by rememberSaveable { mutableStateOf(GenderOption.PREFER_NOT_TO_SAY) }
    var heightCmInput by rememberSaveable { mutableStateOf("170") }
    var heightFtInput by rememberSaveable { mutableStateOf("5") }
    var heightInInput by rememberSaveable { mutableStateOf("7") }
    var weightInput by rememberSaveable { mutableStateOf("65") }
    var ageInput by rememberSaveable { mutableStateOf("26") }
    var validationError by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(profile?.userId) {
        if (profile != null && syncedProfileId != profile.userId) {
            syncedProfileId = profile.userId
            unitSystem = UnitSystem.fromWire(profile.unitSystem)
            gender = GenderOption.fromWire(profile.gender)
            ageInput = profile.age.toString()
            if (unitSystem == UnitSystem.METRIC) {
                heightCmInput = String.format("%.0f", profile.heightCm)
                weightInput = String.format("%.1f", profile.currentWeightKg)
            } else {
                val (ft, inch) = BmiCalculator.cmToFeetInches(profile.heightCm)
                heightFtInput = ft.toString()
                heightInInput = inch.toString()
                weightInput = String.format("%.1f", BmiCalculator.kgToLbs(profile.currentWeightKg))
            }
            onCalculateBmi(profile.currentWeightKg, profile.heightCm, profile.age.toInt())
        }
    }

    val greetingPrefix = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when {
            hour < 12 -> "Good morning"
            hour < 17 -> "Good afternoon"
            else -> "Good evening"
        }
    }
    val firstName = profile?.displayName?.substringBefore(" ")?.ifBlank { "Friend" } ?: "Friend"

    fun parseCurrentInputs(): Triple<Double, Double, Int>? {
        val age = ageInput.trim().toIntOrNull()
        if (age == null || age !in 5..120) {
            validationError = "Please enter a valid age between 5 and 120 years."
            return null
        }
        val heightCm = if (unitSystem == UnitSystem.METRIC) {
            val cm = heightCmInput.trim().toDoubleOrNull()
            if (cm == null || cm !in 50.0..260.0) {
                validationError = "Please enter height between 50 and 260 cm."
                return null
            }
            cm
        } else {
            val ft = heightFtInput.trim().toIntOrNull()
            val inches = heightInInput.trim().toDoubleOrNull() ?: 0.0
            if (ft == null || ft !in 2..8 || inches !in 0.0..11.9) {
                validationError = "Please enter valid feet (2–8) and inches (0–11)."
                return null
            }
            BmiCalculator.feetInchesToCm(ft, inches).coerceIn(50.0, 260.0)
        }
        val weightKg = if (unitSystem == UnitSystem.METRIC) {
            val kg = weightInput.trim().toDoubleOrNull()
            if (kg == null || kg !in 15.0..350.0) {
                validationError = "Please enter weight between 15 and 350 kg."
                return null
            }
            kg
        } else {
            val lbs = weightInput.trim().toDoubleOrNull()
            if (lbs == null || lbs !in 33.0..770.0) {
                validationError = "Please enter weight between 33 and 770 lbs."
                return null
            }
            BmiCalculator.lbsToKg(lbs).coerceIn(15.0, 350.0)
        }
        validationError = null
        return Triple(weightKg, heightCm, age)
    }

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
            // TOP SECTION: Vitaly Logo + Greeting + Profile Icon
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    VitalyLogoMark(size = 40.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "VITALY",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = RibbonElectricViolet
                            )
                            if (!isAuthenticated) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .testTag("home_guest_badge")
                                        .clip(RoundedCornerShape(50))
                                        .background(RibbonCobalt.copy(alpha = 0.14f))
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "Guest",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = RibbonCobalt
                                    )
                                }
                            }
                        }
                        Text(
                            text = "$greetingPrefix, $firstName",
                            style = MaterialTheme.typography.headlineMedium,
                            color = InkPrimary
                        )
                    }
                }
                IconButton(
                    onClick = onOpenProfile,
                    modifier = Modifier
                        .testTag("home_profile_button")
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.65f))
                        .border(1.dp, Color.White, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Person,
                        contentDescription = "Open Profile",
                        tint = InkPrimary
                    )
                }
            }

            // MAIN BMI CALCULATOR CARD
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "BMI Calculator",
                        style = MaterialTheme.typography.headlineMedium,
                        color = InkPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    // Unit Switcher (metric / imperial)
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.65f))
                            .border(1.dp, Color.White, RoundedCornerShape(50))
                            .padding(3.dp)
                    ) {
                        UnitSystem.entries.forEach { option ->
                            val selected = unitSystem == option
                            Box(
                                modifier = Modifier
                                    .testTag("unit_${option.wireValue}")
                                    .clip(RoundedCornerShape(50))
                                    .then(
                                        if (selected) {
                                            Modifier.background(
                                                Brush.horizontalGradient(
                                                    listOf(RibbonCobalt, RibbonElectricViolet)
                                                )
                                            )
                                        } else Modifier
                                    )
                                    .clickable {
                                        if (unitSystem != option) {
                                            // Convert visible fields gracefully
                                            if (option == UnitSystem.IMPERIAL) {
                                                val cm = heightCmInput.toDoubleOrNull() ?: 170.0
                                                val kg = weightInput.toDoubleOrNull() ?: 65.0
                                                val (ft, inch) = BmiCalculator.cmToFeetInches(cm)
                                                heightFtInput = ft.toString()
                                                heightInInput = inch.toString()
                                                weightInput = String.format("%.1f", BmiCalculator.kgToLbs(kg))
                                            } else {
                                                val ft = heightFtInput.toIntOrNull() ?: 5
                                                val inch = heightInInput.toDoubleOrNull() ?: 7.0
                                                val lbs = weightInput.toDoubleOrNull() ?: 143.0
                                                heightCmInput = String.format("%.0f", BmiCalculator.feetInchesToCm(ft, inch))
                                                weightInput = String.format("%.1f", BmiCalculator.lbsToKg(lbs))
                                            }
                                            unitSystem = option
                                            onUnitChanged(option)
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = option.label,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) Color.White else InkSecondary
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Height & Weight & Age Inputs
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (unitSystem == UnitSystem.METRIC) {
                        GlassInputField(
                            value = heightCmInput,
                            onValueChange = { heightCmInput = it },
                            label = "Height (cm)",
                            testTag = "bmi_height_cm_input",
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        GlassInputField(
                            value = heightFtInput,
                            onValueChange = { heightFtInput = it },
                            label = "Feet",
                            testTag = "bmi_height_ft_input",
                            modifier = Modifier.weight(0.5f)
                        )
                        GlassInputField(
                            value = heightInInput,
                            onValueChange = { heightInInput = it },
                            label = "In",
                            testTag = "bmi_height_in_input",
                            modifier = Modifier.weight(0.5f)
                        )
                    }
                    GlassInputField(
                        value = weightInput,
                        onValueChange = { weightInput = it },
                        label = if (unitSystem == UnitSystem.METRIC) "Weight (kg)" else "Weight (lbs)",
                        testTag = "bmi_weight_input",
                        modifier = Modifier.weight(1f)
                    )
                    GlassInputField(
                        value = ageInput,
                        onValueChange = { ageInput = it },
                        label = "Age",
                        testTag = "bmi_age_input",
                        modifier = Modifier.weight(0.7f)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Optional Gender Selection
                Text(
                    text = "Gender",
                    style = MaterialTheme.typography.labelMedium,
                    color = InkSecondary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GenderOption.entries.forEach { option ->
                        val selected = gender == option
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (selected) {
                                        RibbonElectricViolet.copy(alpha = 0.18f)
                                    } else {
                                        Color.White.copy(alpha = 0.45f)
                                    }
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (selected) RibbonElectricViolet else Color.White.copy(alpha = 0.7f),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { gender = option }
                                .padding(vertical = 8.dp, horizontal = 4.dp)
                        ) {
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) RibbonElectricViolet else InkSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }

                if (validationError != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = validationError.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = BmiObesityColor
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                GlossyGradientButton(
                    text = "Calculate BMI",
                    icon = Icons.Filled.Calculate,
                    testTag = "calculate_bmi_button",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        val parsed = parseCurrentInputs() ?: return@GlossyGradientButton
                        onCalculateBmi(parsed.first, parsed.second, parsed.third)
                    }
                )
            }

            // RESULT SECTION: Animated Circular BMI Meter & Guidance
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                AnimatedBmiGauge(
                    bmi = bmiResult.bmi,
                    category = bmiResult.category
                )

                Spacer(modifier = Modifier.height(16.dp))

                val minStr = if (unitSystem == UnitSystem.METRIC) {
                    "${String.format("%.1f", bmiResult.healthyWeightMinKg)} kg"
                } else {
                    "${String.format("%.0f", BmiCalculator.kgToLbs(bmiResult.healthyWeightMinKg))} lbs"
                }
                val maxStr = if (unitSystem == UnitSystem.METRIC) {
                    "${String.format("%.1f", bmiResult.healthyWeightMaxKg)} kg"
                } else {
                    "${String.format("%.0f", BmiCalculator.kgToLbs(bmiResult.healthyWeightMaxKg))} lbs"
                }

                CobaltGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 20.dp,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Text(
                        text = if (bmiResult.isYouth) {
                            "Youth Screening Notice"
                        } else {
                            "Healthy Weight Range for Your Height: $minStr – $maxStr"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = bmiResult.explanation,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.92f)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Next Step: ${bmiResult.nextStep}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color(0xFFFFE53B)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.55f))
                        .padding(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Info,
                        contentDescription = null,
                        tint = RibbonCobalt,
                        modifier = Modifier
                            .size(18.dp)
                            .padding(top = 2.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = bmiResult.screeningDisclaimer,
                        style = MaterialTheme.typography.labelMedium,
                        color = InkSecondary
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GlossyGradientButton(
                        text = "Save to Progress",
                        icon = Icons.Filled.BookmarkAdded,
                        testTag = "save_bmi_button",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            val parsed = parseCurrentInputs() ?: return@GlossyGradientButton
                            onSaveBmiReading(
                                parsed.first,
                                parsed.second,
                                parsed.third,
                                gender,
                                unitSystem,
                                "BMI Check-in"
                            )
                        }
                    )
                }
            }

            // Clean secondary quick links: Nutrition Guide (Guest-friendly), 3D Studio & AI Diet Planner
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GlassCard(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_open_nutrition_guide")
                        .clickable(onClick = onOpenNutritionGuide),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(RibbonCobalt, RibbonElectricViolet))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.MenuBook, contentDescription = null, tint = Color.White, modifier = Modifier.size(19.dp))
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Nutrition",
                        style = MaterialTheme.typography.titleMedium,
                        color = InkPrimary
                    )
                    Text(
                        text = "Weight & food guides",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkSecondary
                    )
                }

                GlassCard(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_open_studio")
                        .clickable(onClick = onOpenActivityStudio),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(RibbonCobalt, RibbonMagentaPink))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.DirectionsRun, contentDescription = null, tint = Color.White, modifier = Modifier.size(19.dp))
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "3D Studio",
                        style = MaterialTheme.typography.titleMedium,
                        color = InkPrimary
                    )
                    Text(
                        text = "Guided moves",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkSecondary
                    )
                }
            }

            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_open_diet_planner")
                    .clickable(onClick = onOpenDietPlanner),
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(RibbonElectricViolet, RibbonMagentaPink))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.RestaurantMenu, contentDescription = null, tint = Color.White, modifier = Modifier.size(19.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "AI Diet Plan",
                                style = MaterialTheme.typography.titleMedium,
                                color = InkPrimary
                            )
                            Text(
                                text = if (isAuthenticated) "7-day meals & grocery list" else "7-day meals • Account",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkSecondary
                            )
                        }
                    }
                    Text(
                        text = "Open →",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = RibbonElectricViolet
                    )
                }
            }

            Spacer(modifier = Modifier.height(92.dp))
        }
    }
}

@Composable
fun GlassInputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    testTag: String,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Decimal
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, maxLines = 1) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Color.White.copy(alpha = 0.72f),
            unfocusedContainerColor = Color.White.copy(alpha = 0.50f),
            focusedBorderColor = RibbonElectricViolet,
            unfocusedBorderColor = Color.White.copy(alpha = 0.85f),
            focusedLabelColor = RibbonElectricViolet,
            unfocusedLabelColor = InkSecondary,
            focusedTextColor = InkPrimary,
            unfocusedTextColor = InkPrimary
        ),
        modifier = modifier.testTag(testTag)
    )
}
