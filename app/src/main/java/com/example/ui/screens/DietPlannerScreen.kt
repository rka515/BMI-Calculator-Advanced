package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.DietPlannerRequest
import com.example.model.ActivityLevel
import com.example.model.FitnessGoal
import com.example.model.GroceryItem
import com.example.model.MealDay
import com.example.model.MealItem
import com.example.model.MealPlanDocument
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.components.CobaltGlassCard
import com.example.ui.components.GlassCard
import com.example.ui.components.GlossyGradientButton
import com.example.ui.components.GuestLoginPromptCard
import com.example.ui.theme.BmiHealthyColor
import com.example.ui.theme.BmiObesityColor
import com.example.ui.theme.HeroGoldHighlight
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.RibbonCobalt
import com.example.ui.theme.RibbonElectricViolet
import com.example.viewmodel.DraftMealPlan
import com.example.viewmodel.LoginPromptReason

@Composable
fun DietPlannerScreen(
    isAuthenticated: Boolean,
    isSigningIn: Boolean,
    authErrorMessage: String?,
    profile: UserProfile?,
    draftState: UiState<DraftMealPlan>,
    savedPlansState: UiState<List<MealPlanDocument>>,
    replacingMealKey: String?,
    onGeneratePlan: (DietPlannerRequest) -> Unit,
    onSaveDraftPlan: () -> Unit,
    onReplaceDraftMeal: (dayIdx: Int, mealIdx: Int, allergies: String) -> Unit,
    onReplaceSavedMeal: (plan: MealPlanDocument, dayIdx: Int, mealIdx: Int, allergies: String) -> Unit,
    onToggleDraftGrocery: (idx: Int) -> Unit,
    onToggleSavedGrocery: (plan: MealPlanDocument, idx: Int) -> Unit,
    onDeleteSavedPlan: (String) -> Unit,
    onLoginClick: () -> Unit,
    onCreateAccountClick: () -> Unit,
    onContinueAsGuestClick: () -> Unit,
    onOpenNutritionGuide: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var activeTab by rememberSaveable { mutableStateOf("create") }
    var goal by rememberSaveable { mutableStateOf(FitnessGoal.MAINTENANCE) }
    var activity by rememberSaveable { mutableStateOf(ActivityLevel.MODERATE) }
    var cuisineStyle by rememberSaveable { mutableStateOf("Pakistani & International") }
    var budgetTier by rememberSaveable { mutableStateOf("moderate") }
    var foodPreferences by rememberSaveable { mutableStateOf("High protein, whole grains, fresh vegetables") }
    var allergies by rememberSaveable { mutableStateOf("") }
    var dietaryRestrictions by rememberSaveable { mutableStateOf("Halal") }
    var availableIngredients by rememberSaveable { mutableStateOf("Eggs, chicken, lentils, oats, yogurt, rice") }
    var cookingMinutesInput by rememberSaveable { mutableStateOf("30") }
    var selectedDayIndex by rememberSaveable { mutableIntStateOf(0) }
    var showGroceryList by rememberSaveable { mutableStateOf(false) }

    var syncedUid by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(profile?.userId) {
        if (profile != null && syncedUid != profile.userId) {
            syncedUid = profile.userId
            goal = FitnessGoal.fromWire(profile.fitnessGoal)
            activity = ActivityLevel.fromWire(profile.activityLevel)
            if (!profile.dietPreferences.isNullOrBlank()) foodPreferences = profile.dietPreferences
            if (!profile.allergies.isNullOrBlank()) allergies = profile.allergies
        }
    }

    val savedPlans = (savedPlansState as? UiState.Success)?.data.orEmpty()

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
            // Top Bar with Back Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .testTag("diet_back_button")
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.7f))
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = InkPrimary)
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text("AI Diet Planner", style = MaterialTheme.typography.headlineLarge, color = InkPrimary)
                        Text("7-day meals & grocery list", style = MaterialTheme.typography.labelMedium, color = InkSecondary)
                    }
                }
            }

            if (!isAuthenticated) {
                GuestLoginPromptCard(
                    reason = LoginPromptReason.AI_DIET_PLANNER,
                    isSigningIn = isSigningIn,
                    errorMessage = authErrorMessage,
                    onLoginClick = onLoginClick,
                    onCreateAccountClick = onCreateAccountClick,
                    onContinueAsGuestClick = onContinueAsGuestClick,
                    modifier = Modifier.fillMaxWidth()
                )
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("diet_open_nutrition_guide")
                        .clickable(onClick = onOpenNutritionGuide),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Text(
                        text = "Nutrition Guide",
                        style = MaterialTheme.typography.titleMedium,
                        color = RibbonCobalt
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Browse weight & food tips without signing in →",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkSecondary
                    )
                }
                Spacer(modifier = Modifier.height(48.dp))
                return@Column
            }

            // Mode Tabs: Create vs Saved Plans
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.65f))
                    .padding(4.dp)
            ) {
                listOf("create" to "Create 7-Day Plan", "saved" to "Saved Plans (${savedPlans.size})").forEach { (key, label) ->
                    val selected = activeTab == key
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(50))
                            .background(if (selected) RibbonElectricViolet else Color.Transparent)
                            .clickable { activeTab = key }
                            .padding(vertical = 10.dp)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) Color.White else InkSecondary
                        )
                    }
                }
            }

            if (activeTab == "create") {
                // Planner Preferences Card
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Personalize Your 7-Day Plan", style = MaterialTheme.typography.titleLarge, color = InkPrimary)
                    Spacer(modifier = Modifier.height(10.dp))

                    Text("Goal", style = MaterialTheme.typography.labelMedium, color = InkSecondary)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FitnessGoal.entries.forEach { g ->
                            val selected = goal == g
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (selected) RibbonCobalt else Color.White.copy(0.6f))
                                    .clickable { goal = g }
                                    .padding(vertical = 10.dp, horizontal = 4.dp)
                            ) {
                                Text(
                                    text = g.label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) Color.White else InkPrimary
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Budget & Cuisine", style = MaterialTheme.typography.labelMedium, color = InkSecondary)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("budget" to "Budget", "moderate" to "Moderate", "flexible" to "Flexible").forEach { (tier, lbl) ->
                            val selected = budgetTier == tier
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (selected) RibbonElectricViolet else Color.White.copy(0.6f))
                                    .clickable { budgetTier = tier }
                                    .padding(vertical = 8.dp)
                            ) {
                                Text(lbl, style = MaterialTheme.typography.labelMedium, color = if (selected) Color.White else InkPrimary)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Pakistani & International", "Pakistani Home-Style", "Mediterranean & Global", "South Asian Vegetarian").forEach { c ->
                            val selected = cuisineStyle == c
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(if (selected) RibbonCobalt.copy(0.18f) else Color.White.copy(0.6f))
                                    .border(1.dp, if (selected) RibbonCobalt else Color.White, RoundedCornerShape(50))
                                    .clickable { cuisineStyle = c }
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Text(c, style = MaterialTheme.typography.labelMedium, color = if (selected) RibbonCobalt else InkPrimary)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    GlassInputField(
                        value = foodPreferences,
                        onValueChange = { foodPreferences = it },
                        label = "Food Preferences",
                        testTag = "diet_prefs_input",
                        keyboardType = KeyboardType.Text,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        GlassInputField(
                            value = allergies,
                            onValueChange = { allergies = it },
                            label = "Allergies",
                            testTag = "diet_allergies_input",
                            keyboardType = KeyboardType.Text,
                            modifier = Modifier.weight(1f)
                        )
                        GlassInputField(
                            value = dietaryRestrictions,
                            onValueChange = { dietaryRestrictions = it },
                            label = "Restrictions",
                            testTag = "diet_restrictions_input",
                            keyboardType = KeyboardType.Text,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        GlassInputField(
                            value = availableIngredients,
                            onValueChange = { availableIngredients = it },
                            label = "Available Ingredients",
                            testTag = "diet_ingredients_input",
                            keyboardType = KeyboardType.Text,
                            modifier = Modifier.weight(1.4f)
                        )
                        GlassInputField(
                            value = cookingMinutesInput,
                            onValueChange = { cookingMinutesInput = it },
                            label = "Cook Min",
                            testTag = "diet_cook_time_input",
                            keyboardType = KeyboardType.Number,
                            modifier = Modifier.weight(0.6f)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    GlossyGradientButton(
                        text = if (draftState is UiState.Loading) "Generating 7-Day Plan..." else "Generate 7-Day AI Plan",
                        enabled = draftState !is UiState.Loading,
                        icon = Icons.Filled.AutoAwesome,
                        testTag = "generate_diet_plan_button",
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            selectedDayIndex = 0
                            onGeneratePlan(
                                DietPlannerRequest(
                                    age = (profile?.age ?: 26L).toInt(),
                                    heightCm = profile?.heightCm ?: 170.0,
                                    weightKg = profile?.currentWeightKg ?: 65.0,
                                    goal = goal,
                                    activityLevel = activity,
                                    foodPreferences = foodPreferences,
                                    allergies = allergies,
                                    dietaryRestrictions = dietaryRestrictions,
                                    budgetTier = budgetTier,
                                    availableIngredients = availableIngredients,
                                    cuisinePreferences = cuisineStyle,
                                    cookingTimeMinutes = cookingMinutesInput.toIntOrNull()?.coerceIn(10, 120) ?: 30
                                )
                            )
                        }
                    )
                }

                // Generated Draft View
                when (draftState) {
                    is UiState.Loading -> {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(color = RibbonElectricViolet, modifier = Modifier.size(26.dp))
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "Creating your 7-day meal plan...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = InkPrimary
                                )
                            }
                        }
                    }
                    is UiState.Error -> {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(draftState.message, style = MaterialTheme.typography.bodyMedium, color = BmiObesityColor)
                        }
                    }
                    is UiState.Success -> {
                        val draft = draftState.data
                        PlanDetailsView(
                            title = draft.title,
                            targetCalories = draft.targetCalories,
                            summary = draft.summary,
                            days = draft.days,
                            groceryItems = draft.groceryItems,
                            selectedDayIndex = selectedDayIndex.coerceIn(0, (draft.days.size - 1).coerceAtLeast(0)),
                            showGroceryList = showGroceryList,
                            replacingPrefix = "",
                            replacingMealKey = replacingMealKey,
                            onSelectDay = { selectedDayIndex = it },
                            onToggleGroceryView = { showGroceryList = !showGroceryList },
                            onToggleGroceryItem = onToggleDraftGrocery,
                            onReplaceMeal = { dIdx, mIdx -> onReplaceDraftMeal(dIdx, mIdx, allergies) },
                            primaryActionButton = {
                                GlossyGradientButton(
                                    text = "Save Meal Plan & Grocery List",
                                    icon = Icons.Filled.BookmarkAdded,
                                    testTag = "save_meal_plan_button",
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = onSaveDraftPlan
                                )
                            }
                        )
                    }
                    else -> Unit
                }
            } else {
                // Saved Plans View (offline-ready)
                if (savedPlans.isEmpty()) {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "No saved plans yet. Generate and save a 7-day plan for offline access.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkSecondary
                        )
                    }
                } else {
                    var selectedSavedIdx by rememberSaveable { mutableIntStateOf(0) }
                    val safeSavedIdx = selectedSavedIdx.coerceIn(0, savedPlans.lastIndex)
                    val activeSaved = savedPlans[safeSavedIdx]
                    val parsedDays = activeSaved.parsedDays()
                    val parsedGrocery = activeSaved.parsedGrocery()

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        savedPlans.forEachIndexed { idx, plan ->
                            val selected = idx == safeSavedIdx
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (selected) RibbonCobalt else Color.White.copy(0.65f))
                                    .clickable {
                                        selectedSavedIdx = idx
                                        selectedDayIndex = 0
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = plan.title.take(24),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) Color.White else InkPrimary
                                )
                            }
                        }
                    }

                    PlanDetailsView(
                        title = activeSaved.title,
                        targetCalories = activeSaved.targetCalories.toInt(),
                        summary = activeSaved.summary,
                        days = parsedDays,
                        groceryItems = parsedGrocery,
                        selectedDayIndex = selectedDayIndex.coerceIn(0, (parsedDays.size - 1).coerceAtLeast(0)),
                        showGroceryList = showGroceryList,
                        replacingPrefix = "${activeSaved.id}_",
                        replacingMealKey = replacingMealKey,
                        onSelectDay = { selectedDayIndex = it },
                        onToggleGroceryView = { showGroceryList = !showGroceryList },
                        onToggleGroceryItem = { idx -> onToggleSavedGrocery(activeSaved, idx) },
                        onReplaceMeal = { dIdx, mIdx -> onReplaceSavedMeal(activeSaved, dIdx, mIdx, allergies) },
                        primaryActionButton = {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                IconButton(
                                    onClick = { onDeleteSavedPlan(activeSaved.id) },
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(BmiObesityColor.copy(alpha = 0.14f))
                                        .padding(horizontal = 8.dp)
                                ) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete plan", tint = BmiObesityColor)
                                }
                            }
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(48.dp))
        }
    }
}

@Composable
private fun PlanDetailsView(
    title: String,
    targetCalories: Int,
    summary: String,
    days: List<MealDay>,
    groceryItems: List<GroceryItem>,
    selectedDayIndex: Int,
    showGroceryList: Boolean,
    replacingPrefix: String,
    replacingMealKey: String?,
    onSelectDay: (Int) -> Unit,
    onToggleGroceryView: () -> Unit,
    onToggleGroceryItem: (Int) -> Unit,
    onReplaceMeal: (dayIdx: Int, mealIdx: Int) -> Unit,
    primaryActionButton: @Composable () -> Unit
) {
    CobaltGlassCard(modifier = Modifier.fillMaxWidth()) {
        Text(title, style = MaterialTheme.typography.headlineMedium, color = Color.White)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Target ~$targetCalories kcal/day",
            style = MaterialTheme.typography.labelLarge,
            color = HeroGoldHighlight
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(summary, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.9f))
        Spacer(modifier = Modifier.height(12.dp))
        primaryActionButton()
    }

    // Toggle between Daily Meals & Grocery List
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(16.dp))
                .background(if (!showGroceryList) RibbonElectricViolet else Color.White.copy(0.65f))
                .clickable { if (showGroceryList) onToggleGroceryView() }
                .padding(vertical = 10.dp)
        ) {
            Text("7-Day Meals", style = MaterialTheme.typography.labelLarge, color = if (!showGroceryList) Color.White else InkPrimary)
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(16.dp))
                .background(if (showGroceryList) RibbonElectricViolet else Color.White.copy(0.65f))
                .clickable { if (!showGroceryList) onToggleGroceryView() }
                .padding(vertical = 10.dp)
        ) {
            Text("Grocery List (${groceryItems.size})", style = MaterialTheme.typography.labelLarge, color = if (showGroceryList) Color.White else InkPrimary)
        }
    }

    if (showGroceryList) {
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Weekly Shopping List", style = MaterialTheme.typography.titleLarge, color = InkPrimary)
            Spacer(modifier = Modifier.height(8.dp))
            groceryItems.forEachIndexed { idx, item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onToggleGroceryItem(idx) }
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (item.checked) Icons.Filled.CheckBox else Icons.Filled.CheckBoxOutlineBlank,
                        contentDescription = null,
                        tint = if (item.checked) BmiHealthyColor else RibbonCobalt
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(item.name, style = MaterialTheme.typography.bodyLarge, color = InkPrimary)
                        Text(item.category, style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                    }
                }
            }
        }
    } else if (days.isNotEmpty()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            days.forEachIndexed { idx, d ->
                val selected = idx == selectedDayIndex
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (selected) RibbonCobalt else Color.White.copy(0.68f))
                        .clickable { onSelectDay(idx) }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = d.dayLabel.take(10),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (selected) Color.White else InkPrimary
                    )
                }
            }
        }

        val day = days[selectedDayIndex]
        day.meals.forEachIndexed { mealIdx, meal ->
            val key = "${replacingPrefix}${selectedDayIndex}_$mealIdx"
            MealCard(
                meal = meal,
                isReplacing = replacingMealKey == key,
                onReplaceClick = { onReplaceMeal(selectedDayIndex, mealIdx) }
            )
        }
    }
}

@Composable
private fun MealCard(
    meal: MealItem,
    isReplacing: Boolean,
    onReplaceClick: () -> Unit
) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = meal.mealType.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = RibbonElectricViolet
                )
                Text(
                    text = meal.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = InkPrimary
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(RibbonCobalt.copy(alpha = 0.14f))
                    .clickable(enabled = !isReplacing, onClick = onReplaceClick)
                    .padding(horizontal = 10.dp, vertical = 7.dp)
            ) {
                if (isReplacing) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = RibbonCobalt)
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, tint = RibbonCobalt, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Replace", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = RibbonCobalt)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "${meal.calories} kcal  •  P ${meal.proteinGrams}g  •  C ${meal.carbsGrams}g  •  F ${meal.fatsGrams}g  •  ${meal.servingInfo}",
            style = MaterialTheme.typography.labelMedium,
            color = RibbonCobalt
        )

        if (meal.ingredients.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text("Ingredients", style = MaterialTheme.typography.labelLarge, color = InkPrimary)
            Text(meal.ingredients.joinToString(" • "), style = MaterialTheme.typography.bodyMedium, color = InkSecondary)
        }

        if (meal.instructions.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text("Preparation", style = MaterialTheme.typography.labelLarge, color = InkPrimary)
            Text(meal.instructions, style = MaterialTheme.typography.bodyMedium, color = InkPrimary)
        }

        if (meal.alternatives.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Alternatives: ${meal.alternatives.joinToString(" / ")}",
                style = MaterialTheme.typography.labelMedium,
                color = BmiHealthyColor
            )
        }
    }
}
