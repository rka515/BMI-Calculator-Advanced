package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.ExerciseLibrary
import com.example.model.DailyWellness
import com.example.model.ExerciseCategory
import com.example.model.ExerciseDefinition
import com.example.model.TrainerAvatar
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.components.CobaltGlassCard
import com.example.ui.components.FitnessTrainerStage
import com.example.ui.components.GlassCard
import com.example.ui.components.GlossyGradientButton
import com.example.ui.theme.BmiHealthyColor
import com.example.ui.theme.BmiObesityColor
import com.example.ui.theme.BmiOverweightColor
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.RibbonCobalt
import com.example.ui.theme.RibbonElectricViolet
import com.example.ui.theme.RibbonMagentaPink
import com.example.ui.theme.RibbonSkyCyan
import com.example.viewmodel.WorkoutRecommendation
import kotlinx.coroutines.delay

@Composable
fun ActivityStudioScreen(
    profile: UserProfile?,
    dailyWellnessState: UiState<DailyWellness?>,
    workoutRecState: UiState<WorkoutRecommendation>,
    onSelectAvatar: (TrainerAvatar) -> Unit,
    onRequestAiWorkout: () -> Unit,
    onUpdateWellness: (waterDelta: Int, minutesDelta: Int, toggleWorkout: Boolean, toggleHabitId: String?) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeSubTab by rememberSaveable { mutableStateOf("studio") }
    var selectedCategory by rememberSaveable { mutableStateOf(ExerciseCategory.ALL) }
    var selectedExerciseId by rememberSaveable { mutableStateOf(ExerciseLibrary.allExercises.first().id) }
    var isPlaying by rememberSaveable { mutableStateOf(true) }
    var speedMultiplier by rememberSaveable { mutableFloatStateOf(1f) }
    var avatar by remember(profile?.trainerAvatar) {
        mutableStateOf(TrainerAvatar.fromWire(profile?.trainerAvatar))
    }

    val filteredExercises = remember(selectedCategory) {
        if (selectedCategory == ExerciseCategory.ALL) ExerciseLibrary.allExercises
        else ExerciseLibrary.allExercises.filter { it.category == selectedCategory }
    }
    val currentExercise: ExerciseDefinition = remember(selectedExerciseId) {
        ExerciseLibrary.allExercises.find { it.id == selectedExerciseId } ?: ExerciseLibrary.allExercises.first()
    }

    // Rest Timer State
    var restSecondsRemaining by rememberSaveable(selectedExerciseId) { mutableIntStateOf(currentExercise.restSeconds) }
    var restTimerRunning by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(restTimerRunning, restSecondsRemaining) {
        if (restTimerRunning && restSecondsRemaining > 0) {
            delay(1000L)
            restSecondsRemaining -= 1
        } else if (restSecondsRemaining == 0 && restTimerRunning) {
            restTimerRunning = false
        }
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
                .widthIn(max = 640.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Switcher: 3D Exercise Studio vs Daily Wellness
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (activeSubTab == "studio") "Exercise Studio" else "Daily Wellness",
                    style = MaterialTheme.typography.headlineLarge,
                    color = InkPrimary
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.65f))
                        .border(1.dp, Color.White, RoundedCornerShape(50))
                        .padding(3.dp)
                ) {
                    listOf("studio" to "3D Studio", "wellness" to "Wellness").forEach { (key, label) ->
                        val selected = activeSubTab == key
                        Box(
                            modifier = Modifier
                                .testTag("activity_tab_$key")
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (selected) RibbonElectricViolet else Color.Transparent
                                )
                                .clickable { activeSubTab = key }
                                .padding(horizontal = 14.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) Color.White else InkSecondary
                            )
                        }
                    }
                }
            }

            if (activeSubTab == "studio") {
                // Unified Vitaly 3D Coach + AI Picker
                GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.vitaly_trainer_sheet),
                            contentDescription = "Vitaly 3D Coach Mascot",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Vitaly 3D Coach",
                                style = MaterialTheme.typography.titleMedium,
                                color = InkPrimary
                            )
                            Text(
                                text = "Smooth guided form",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkSecondary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // AI Recommended Workout Bar
                    when (workoutRecState) {
                        is UiState.Loading -> {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = RibbonElectricViolet)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Selecting exercises for your BMI & goal...", style = MaterialTheme.typography.labelMedium, color = InkSecondary)
                            }
                        }
                        is UiState.Success -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(RibbonElectricViolet.copy(alpha = 0.10f))
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = "AI Recommended Routine",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = RibbonElectricViolet
                                )
                                Text(
                                    text = workoutRecState.data.note,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = InkPrimary
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    workoutRecState.data.exercises.forEach { ex ->
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .background(Color.White.copy(alpha = 0.85f))
                                                .clickable {
                                                    selectedExerciseId = ex.id
                                                    restTimerRunning = false
                                                    restSecondsRemaining = ex.restSeconds
                                                }
                                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = ex.name,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = RibbonCobalt
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        is UiState.Error -> {
                            Text(workoutRecState.message, style = MaterialTheme.typography.labelMedium, color = BmiObesityColor)
                        }
                        else -> Unit
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    GlossyGradientButton(
                        text = "AI Pick Routine for My Goal",
                        icon = Icons.Filled.AutoAwesome,
                        testTag = "ai_pick_workout_button",
                        modifier = Modifier.fillMaxWidth(),
                        onClick = onRequestAiWorkout
                    )
                }

                // Category Chips + Exercise Horizontal Picker
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ExerciseCategory.entries.forEach { cat ->
                        val selected = selectedCategory == cat
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (selected) RibbonElectricViolet else Color.White.copy(alpha = 0.65f)
                                )
                                .border(1.dp, Color.White, RoundedCornerShape(50))
                                .clickable { selectedCategory = cat }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = cat.label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) Color.White else InkPrimary
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    filteredExercises.forEach { ex ->
                        val selected = ex.id == currentExercise.id
                        Box(
                            modifier = Modifier
                                .testTag("exercise_chip_${ex.id}")
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    if (selected) {
                                        Brush.linearGradient(listOf(RibbonCobalt, RibbonElectricViolet))
                                    } else {
                                        Brush.linearGradient(listOf(Color.White.copy(0.72f), Color.White.copy(0.55f)))
                                    }
                                )
                                .border(1.dp, Color.White, RoundedCornerShape(18.dp))
                                .clickable {
                                    selectedExerciseId = ex.id
                                    restTimerRunning = false
                                    restSecondsRemaining = ex.restSeconds
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Column {
                                Text(
                                    text = ex.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) Color.White else InkPrimary
                                )
                                Text(
                                    text = ex.difficulty,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) Color.White.copy(0.85f) else InkSecondary
                                )
                            }
                        }
                    }
                }

                // LIVE 3D ANIMATED FITNESS CHARACTER STAGE
                FitnessTrainerStage(
                    animationType = currentExercise.animationType,
                    avatar = avatar,
                    isPlaying = isPlaying,
                    speedMultiplier = speedMultiplier
                )

                // Animation Controls + Rest Timer Bar
                GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IconButton(
                                onClick = { isPlaying = !isPlaying },
                                modifier = Modifier
                                    .testTag("trainer_play_pause")
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(RibbonElectricViolet)
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = if (isPlaying) "Pause animation" else "Play animation",
                                    tint = Color.White
                                )
                            }
                            listOf(0.5f to "0.5x", 1f to "1x", 1.5f to "1.5x").forEach { (spd, label) ->
                                val active = speedMultiplier == spd
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (active) RibbonCobalt else Color.White.copy(0.6f))
                                        .clickable { speedMultiplier = spd }
                                        .padding(horizontal = 10.dp, vertical = 7.dp)
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (active) Color.White else InkPrimary
                                    )
                                }
                            }
                        }

                        // Built-in Rest Timer
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.Timer, contentDescription = null, tint = RibbonCobalt, modifier = Modifier.size(18.dp))
                            Text(
                                text = "${restSecondsRemaining}s",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = InkPrimary
                            )
                            Box(
                                modifier = Modifier
                                    .testTag("rest_timer_toggle")
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(RibbonMagentaPink.copy(alpha = 0.16f))
                                    .clickable {
                                        if (restSecondsRemaining == 0) restSecondsRemaining = currentExercise.restSeconds
                                        restTimerRunning = !restTimerRunning
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = if (restTimerRunning) "Pause" else "Rest",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = RibbonMagentaPink
                                )
                            }
                            IconButton(
                                onClick = {
                                    restTimerRunning = false
                                    restSecondsRemaining = currentExercise.restSeconds
                                },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = "Reset rest timer", tint = InkSecondary)
                            }
                        }
                    }
                }

                // Detailed Exercise Breakdown Card
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = currentExercise.name,
                            style = MaterialTheme.typography.headlineMedium,
                            color = InkPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(RibbonElectricViolet.copy(alpha = 0.14f))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = currentExercise.setsReps,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = RibbonElectricViolet
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Targeted Muscles: ${currentExercise.targetedMuscles}",
                        style = MaterialTheme.typography.labelLarge,
                        color = RibbonCobalt
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Text("Correct Posture", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                    Text(currentExercise.correctPosture, style = MaterialTheme.typography.bodyMedium, color = InkSecondary)

                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Step-by-Step Guide", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                    Spacer(modifier = Modifier.height(4.dp))
                    currentExercise.steps.forEachIndexed { idx, step ->
                        Text(
                            text = "${idx + 1}. $step",
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkPrimary,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Common Mistakes to Avoid", style = MaterialTheme.typography.titleMedium, color = BmiOverweightColor)
                    currentExercise.commonMistakes.forEach { mistake ->
                        Text(
                            text = "• $mistake",
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkSecondary
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    CobaltGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 18.dp,
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Text(
                            text = "Safety Note: ${currentExercise.safetyInstructions}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White
                        )
                    }
                }
            } else {
                // SECONDARY DAILY WELLNESS TRACKER
                val wellness = (dailyWellnessState as? UiState.Success)?.data
                val water = (wellness?.waterGlasses ?: 0L).toInt()
                val waterGoal = (wellness?.waterGoalGlasses ?: 8L).toInt()
                val activeMinutes = (wellness?.activeMinutes ?: 0L).toInt()
                val workoutDone = wellness?.workoutCompleted ?: false
                val completedHabits = wellness?.completedHabitIds.orEmpty()

                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.WaterDrop, contentDescription = null, tint = RibbonSkyCyan)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Water Intake", style = MaterialTheme.typography.titleLarge, color = InkPrimary)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "$water / $waterGoal glasses",
                            style = MaterialTheme.typography.headlineMedium,
                            color = InkPrimary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = 0.7f))
                                    .clickable { onUpdateWellness(-1, 0, false, null) }
                                    .padding(horizontal = 16.dp, vertical = 10.dp)
                            ) {
                                Text("-1", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                            }
                            Box(
                                modifier = Modifier
                                    .testTag("wellness_add_water")
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Brush.horizontalGradient(listOf(RibbonCobalt, RibbonSkyCyan)))
                                    .clickable { onUpdateWellness(1, 0, false, null) }
                                    .padding(horizontal = 16.dp, vertical = 10.dp)
                            ) {
                                Text("+1 Glass", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { (water.toFloat() / waterGoal.toFloat()).coerceIn(0f, 1f) },
                        color = RibbonCobalt,
                        trackColor = Color.White.copy(alpha = 0.6f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(50))
                    )
                }

                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Daily Activity & Workout", style = MaterialTheme.typography.titleLarge, color = InkPrimary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "$activeMinutes active minutes today",
                        style = MaterialTheme.typography.headlineMedium,
                        color = RibbonElectricViolet
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(10, 20, 30).forEach { mins ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = 0.7f))
                                    .clickable { onUpdateWellness(0, mins, false, null) }
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Text("+$mins min", style = MaterialTheme.typography.labelLarge, color = InkPrimary)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    GlossyGradientButton(
                        text = if (workoutDone) "Workout Completed Today ✓" else "Mark Workout Complete",
                        testTag = "wellness_toggle_workout",
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onUpdateWellness(0, 0, true, null) }
                    )
                }

                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Healthy Habits", style = MaterialTheme.typography.titleLarge, color = InkPrimary)
                    Spacer(modifier = Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ExerciseLibrary.defaultHabits.forEach { habit ->
                            val checked = completedHabits.contains(habit.id)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color.White.copy(alpha = if (checked) 0.75f else 0.45f))
                                    .clickable { onUpdateWellness(0, 0, false, habit.id) }
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (checked) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                    contentDescription = null,
                                    tint = if (checked) BmiHealthyColor else InkSecondary
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(habit.title, style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                                    Text(habit.subtitle, style = MaterialTheme.typography.bodyMedium, color = InkSecondary)
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(92.dp))
        }
    }
}
