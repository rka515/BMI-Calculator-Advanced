package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.BmiCalculator
import com.example.model.BmiCategory
import com.example.model.GenderOption
import com.example.model.UiState
import com.example.model.UnitSystem
import com.example.model.UserProfile
import com.example.model.WeightLog
import com.example.ui.components.CobaltGlassCard
import com.example.ui.components.GlassCard
import com.example.ui.components.GlossyGradientButton
import com.example.ui.components.WeightProgressChart
import com.example.ui.components.bmiCategoryColor
import com.example.ui.theme.BmiObesityColor
import com.example.ui.theme.CobaltInnerTile
import com.example.ui.theme.HeroGoldHighlight
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.RibbonCobalt
import com.example.ui.theme.RibbonElectricViolet
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ProgressScreen(
    profile: UserProfile?,
    weightLogsState: UiState<List<WeightLog>>,
    weeklyInsightState: UiState<String>,
    isAuthenticated: Boolean,
    onLogWeight: (
        weightKg: Double,
        heightCm: Double,
        ageYears: Int,
        gender: GenderOption,
        unitSystem: UnitSystem,
        note: String?
    ) -> Unit,
    onDeleteLog: (String) -> Unit,
    onRequestWeeklyInsight: () -> Unit,
    onPromptCloudSyncLogin: () -> Unit,
    modifier: Modifier = Modifier
) {
    val unitSystem = UnitSystem.fromWire(profile?.unitSystem)
    val unitLabel = if (unitSystem == UnitSystem.METRIC) "kg" else "lbs"
    var rangeMode by rememberSaveable { mutableStateOf("monthly") }
    var quickWeightInput by rememberSaveable { mutableStateOf("") }
    var quickNoteInput by rememberSaveable { mutableStateOf("") }
    var quickError by rememberSaveable { mutableStateOf<String?>(null) }

    fun formatWeight(kg: Double): String {
        val v = if (unitSystem == UnitSystem.METRIC) kg else BmiCalculator.kgToLbs(kg)
        return "${String.format("%.1f", v)} $unitLabel"
    }

    val logsDesc = (weightLogsState as? UiState.Success)?.data.orEmpty()
    val nowMs = System.currentTimeMillis()
    val filteredLogsDesc = remember(logsDesc, rangeMode) {
        val cutoffMs = if (rangeMode == "weekly") 7L * 86_400_000L else 30L * 86_400_000L
        logsDesc.filter { log ->
            val t = log.recordedAt?.toDate()?.time ?: nowMs
            (nowMs - t) <= cutoffMs
        }.ifEmpty { logsDesc }
    }
    val chronologicalLogs = remember(filteredLogsDesc) { filteredLogsDesc.reversed() }

    val startWeightKg = logsDesc.lastOrNull()?.weightKg ?: profile?.startingWeightKg ?: 65.0
    val currentWeightKg = logsDesc.firstOrNull()?.weightKg ?: profile?.currentWeightKg ?: 65.0
    val goalWeightKg = profile?.goalWeightKg ?: 63.0

    val weeklyDeltaKg = remember(logsDesc) {
        val weekAgo = nowMs - 7L * 86_400_000L
        val baseline = logsDesc.lastOrNull { (it.recordedAt?.toDate()?.time ?: nowMs) >= weekAgo }
        if (logsDesc.size >= 2 && baseline != null) {
            currentWeightKg - baseline.weightKg
        } else null
    }

    val monthlyDeltaKg = remember(logsDesc) {
        val monthAgo = nowMs - 30L * 86_400_000L
        val baseline = logsDesc.lastOrNull { (it.recordedAt?.toDate()?.time ?: nowMs) >= monthAgo }
        if (logsDesc.size >= 2 && baseline != null) {
            currentWeightKg - baseline.weightKg
        } else null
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Progress",
                        style = MaterialTheme.typography.headlineLarge,
                        color = InkPrimary
                    )
                    Text(
                        text = if (isAuthenticated) "Cloud BMI trends" else "Saved on device",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkSecondary
                    )
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.65f))
                        .padding(3.dp)
                ) {
                    listOf("weekly" to "7D", "monthly" to "30D").forEach { (key, label) ->
                        val selected = rangeMode == key
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (selected) RibbonCobalt else Color.Transparent)
                                .clickable { rangeMode = key }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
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

            // Deep Cobalt Summary Card (inspired by reference right-screen grid)
            CobaltGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Summary",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SummaryTile("Starting", formatWeight(startWeightKg), Modifier.weight(1f))
                    SummaryTile("Current", formatWeight(currentWeightKg), Modifier.weight(1f), highlight = true)
                    SummaryTile("Goal", formatWeight(goalWeightKg), Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val weeklyText = weeklyDeltaKg?.let {
                        val v = if (unitSystem == UnitSystem.METRIC) it else BmiCalculator.kgToLbs(it)
                        "${if (v >= 0) "+" else ""}${String.format("%.1f", v)} $unitLabel"
                    } ?: "—"
                    val monthlyText = monthlyDeltaKg?.let {
                        val v = if (unitSystem == UnitSystem.METRIC) it else BmiCalculator.kgToLbs(it)
                        "${if (v >= 0) "+" else ""}${String.format("%.1f", v)} $unitLabel"
                    } ?: "—"

                    SummaryTile("7D Change", weeklyText, Modifier.weight(1f))
                    SummaryTile("30D Change", monthlyText, Modifier.weight(1f))
                }
            }

            // Interactive Trend Chart Card
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.ShowChart, contentDescription = null, tint = RibbonElectricViolet)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Trend Curve",
                        style = MaterialTheme.typography.titleLarge,
                        color = InkPrimary
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                when (weightLogsState) {
                    is UiState.Loading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = RibbonElectricViolet)
                        }
                    }
                    is UiState.Error -> {
                        Text(
                            text = weightLogsState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = BmiObesityColor
                        )
                    }
                    else -> {
                        WeightProgressChart(
                            logsChronological = chronologicalLogs,
                            goalWeightKg = goalWeightKg,
                            unitSystem = unitSystem
                        )
                    }
                }
            }

            if (!isAuthenticated) {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.CloudOff, contentDescription = null, tint = RibbonCobalt)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Device Storage",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = InkPrimary
                                )
                                Text(
                                    text = "Sign in to sync cloud history",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkSecondary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .testTag("progress_sync_login_button")
                                .clip(RoundedCornerShape(14.dp))
                                .background(RibbonElectricViolet)
                                .clickable(onClick = onPromptCloudSyncLogin)
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "Sync",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                    }
                }
            }

            // Personalized Weekly AI Insights Card
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("weekly_ai_insights_card")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = RibbonElectricViolet)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Weekly AI Insights",
                        style = MaterialTheme.typography.titleLarge,
                        color = InkPrimary
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                when (weeklyInsightState) {
                    is UiState.Loading -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = RibbonElectricViolet)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Analyzing your weekly BMI & wellness trends...", style = MaterialTheme.typography.bodyMedium, color = InkSecondary)
                        }
                    }
                    is UiState.Success -> {
                        Text(
                            text = weeklyInsightState.data,
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkPrimary
                        )
                    }
                    is UiState.Error -> {
                        Text(
                            text = weeklyInsightState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = BmiObesityColor
                        )
                    }
                    else -> {
                        Text(
                            text = if (isAuthenticated) {
                                "3-point summary from your recent logs."
                            } else {
                                "Sign in to unlock weekly AI insights."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkSecondary
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                GlossyGradientButton(
                    text = if (isAuthenticated) "Generate Weekly AI Insight" else "Unlock Weekly AI Insights",
                    icon = Icons.Filled.AutoAwesome,
                    enabled = weeklyInsightState !is UiState.Loading,
                    testTag = "generate_weekly_insight_button",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onRequestWeeklyInsight
                )
            }

            // Quick Log Weight Card
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Log Weight Check-In",
                    style = MaterialTheme.typography.titleLarge,
                    color = InkPrimary
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GlassInputField(
                        value = quickWeightInput,
                        onValueChange = { quickWeightInput = it },
                        label = "Weight ($unitLabel)",
                        testTag = "progress_weight_input",
                        modifier = Modifier.weight(1f)
                    )
                    GlassInputField(
                        value = quickNoteInput,
                        onValueChange = { quickNoteInput = it },
                        label = "Note (optional)",
                        testTag = "progress_note_input",
                        keyboardType = androidx.compose.ui.text.input.KeyboardType.Text,
                        modifier = Modifier.weight(1.3f)
                    )
                }
                if (quickError != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = quickError.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = BmiObesityColor
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                GlossyGradientButton(
                    text = "Add Check-In",
                    icon = Icons.Filled.Add,
                    testTag = "progress_add_button",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        val raw = quickWeightInput.trim().toDoubleOrNull()
                        val kg = if (raw == null) null else {
                            if (unitSystem == UnitSystem.METRIC) raw else BmiCalculator.lbsToKg(raw)
                        }
                        if (kg == null || kg !in 15.0..350.0) {
                            quickError = "Enter a valid weight."
                            return@GlossyGradientButton
                        }
                        quickError = null
                        onLogWeight(
                            kg,
                            profile?.heightCm ?: 170.0,
                            (profile?.age ?: 26L).toInt(),
                            GenderOption.fromWire(profile?.gender),
                            unitSystem,
                            quickNoteInput.trim().takeIf { it.isNotEmpty() }
                        )
                        quickWeightInput = ""
                        quickNoteInput = ""
                    }
                )
            }

            // Saved Weight History List
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Weight History",
                    style = MaterialTheme.typography.titleLarge,
                    color = InkPrimary
                )
                Spacer(modifier = Modifier.height(10.dp))
                if (logsDesc.isEmpty()) {
                    Text(
                        text = "No check-ins yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkSecondary
                    )
                } else {
                    val dateFmt = remember { SimpleDateFormat("EEE, MMM d • h:mm a", Locale.getDefault()) }
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        logsDesc.forEach { log ->
                            val category = BmiCategory.fromWire(log.category)
                            val catColor = bmiCategoryColor(category)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(Color.White.copy(alpha = 0.56f))
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = formatWeight(log.weightKg),
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = InkPrimary
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .background(catColor.copy(alpha = 0.16f))
                                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = "BMI ${String.format("%.1f", log.bmi)}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = catColor
                                            )
                                        }
                                    }
                                    Text(
                                        text = dateFmt.format(log.recordedAt?.toDate() ?: Date()),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InkSecondary
                                    )
                                    if (!log.note.isNullOrBlank()) {
                                        Text(
                                            text = log.note,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = InkPrimary
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { onDeleteLog(log.id) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = "Delete weight entry",
                                        tint = InkSecondary
                                    )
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

@Composable
private fun SummaryTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    highlight: Boolean = false
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(CobaltInnerTile)
            .padding(12.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.85f)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = if (highlight) HeroGoldHighlight else Color.White,
            maxLines = 1
        )
    }
}
