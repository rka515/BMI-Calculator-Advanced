package com.example

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.test.core.app.ApplicationProvider
import com.example.data.AiAuthGuard
import com.example.data.DietPlannerRequest
import com.example.data.GuestPreferences
import com.example.data.GuestWeightRecord
import com.example.data.GuestWellnessRecord
import com.example.data.LocalGuestRepository
import com.example.data.VitalyAiRepository
import com.example.data.VitalyRepository
import com.example.model.ActivityLevel
import com.example.model.BmiCategory
import com.example.model.CoachMessage
import com.example.model.DailyWellness
import com.example.model.FitnessGoal
import com.example.model.GenderOption
import com.example.model.MealPlanDocument
import com.example.model.UiState
import com.example.model.UnitSystem
import com.example.model.UserProfile
import com.example.model.WeightLog
import com.example.ui.components.GuestImportDialog
import com.example.ui.components.GuestLoginPromptDialog
import com.example.ui.components.VitalyAnimatedBackground
import com.example.ui.screens.ActivityStudioScreen
import com.example.ui.screens.AiCoachScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DietPlannerScreen
import com.example.ui.screens.HomeBmiScreen
import com.example.ui.screens.NutritionGuideScreen
import com.example.ui.theme.VitalyTheme
import com.example.viewmodel.AuthSession
import com.example.viewmodel.LoginPromptReason
import com.example.viewmodel.VitalyViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class GuestFlowRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var localGuestRepository: LocalGuestRepository
    private lateinit var fakeCloudRepo: FakeVitalyRepository
    private lateinit var blockedAiRepo: VitalyAiRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("vitaly_guest_local_store", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
        localGuestRepository = LocalGuestRepository(context)
        fakeCloudRepo = FakeVitalyRepository()
        blockedAiRepo = VitalyAiRepository(
            authGuard = AiAuthGuard {
                throw SecurityException("Authentication required: Guest sessions cannot access personalized AI services.")
            }
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // Scenarios 1 & 2: Open app without login -> Entry shows Continue as Guest (primary) & Login/Create Account (secondary) -> Enter Guest Mode directly into BMI calculator
    @Test
    fun scenario1_and_2_entryScreenOffersGuestFirstAndEntersBmiCalculator() {
        var enteredGuest by mutableStateOf(false)
        val vm = VitalyViewModel(fakeCloudRepo, blockedAiRepo, localGuestRepository, initialSession = null)

        composeRule.setContent {
            VitalyTheme {
                VitalyAnimatedBackground {
                    if (!enteredGuest) {
                        AuthScreen(
                            onContinueAsGuest = { enteredGuest = true },
                            onAuthSuccess = {}
                        )
                    } else {
                        val bmi by vm.bmiResult.collectAsStateWithLifecycle()
                        val profileState by vm.profileState.collectAsStateWithLifecycle()
                        val profile = (profileState as? UiState.Success)?.data
                        HomeBmiScreen(
                            profile = profile,
                            bmiResult = bmi,
                            isAuthenticated = false,
                            onCalculateBmi = { w, h, a -> vm.calculateBmi(w, h, a) },
                            onSaveBmiReading = { w, h, a, g, u, note ->
                                vm.saveBmiReading(w, h, a, g, u, note)
                            },
                            onUnitChanged = { vm.updateGuestUnitSystem(it) },
                            onOpenProfile = {},
                            onOpenNutritionGuide = {},
                            onOpenDietPlanner = {},
                            onOpenActivityStudio = {}
                        )
                    }
                }
            }
        }

        // Scenario 1: Minimal welcome screen shows VITALY logo + Primary & Secondary entry actions only
        composeRule.onNodeWithText("VITALY").assertIsDisplayed()
        composeRule.onNodeWithText("Continue as Guest").assertIsDisplayed()
        composeRule.onNodeWithText("Login / Sign Up").assertIsDisplayed()
        composeRule.onNodeWithTag("continue_as_guest_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("entry_login_button").performScrollTo().assertIsDisplayed()

        // Scenario 2: Tap Continue as Guest -> immediate BMI calculator access
        composeRule.onNodeWithTag("continue_as_guest_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertTrue(enteredGuest)
        composeRule.onNodeWithTag("home_guest_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("calculate_bmi_button").performScrollTo().assertIsDisplayed()
    }

    // Scenario 3: Calculate BMI and persist record locally without account
    @Test
    fun scenario3_guestCalculatesAndSavesBmiLocallyAcrossRestarts() {
        val vm = VitalyViewModel(fakeCloudRepo, blockedAiRepo, localGuestRepository, initialSession = null)

        composeRule.setContent {
            VitalyTheme {
                val bmi by vm.bmiResult.collectAsStateWithLifecycle()
                val profileState by vm.profileState.collectAsStateWithLifecycle()
                val profile = (profileState as? UiState.Success)?.data
                HomeBmiScreen(
                    profile = profile,
                    bmiResult = bmi,
                    isAuthenticated = false,
                    onCalculateBmi = { w, h, a -> vm.calculateBmi(w, h, a) },
                    onSaveBmiReading = { w, h, a, g, u, note ->
                        vm.saveBmiReading(w, h, a, g, u, note)
                    },
                    onUnitChanged = { vm.updateGuestUnitSystem(it) },
                    onOpenProfile = {},
                    onOpenNutritionGuide = {},
                    onOpenDietPlanner = {},
                    onOpenActivityStudio = {}
                )
            }
        }

        composeRule.onNodeWithTag("bmi_height_cm_input").performTextReplacement("180")
        composeRule.onNodeWithTag("bmi_weight_input").performTextReplacement("81")
        composeRule.onNodeWithTag("bmi_age_input").performTextReplacement("29")
        composeRule.onNodeWithTag("calculate_bmi_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertEquals(25.0, vm.bmiResult.value.bmi, 0.1)

        composeRule.onNodeWithTag("save_bmi_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Verify persistence in a fresh LocalGuestRepository instance (simulating app restart)
        val reloadedRepo = LocalGuestRepository(context)
        assertEquals(1, reloadedRepo.weightRecords.value.size)
        val saved = reloadedRepo.weightRecords.value.first()
        assertEquals(81.0, saved.weightKg, 0.01)
        assertEquals(180.0, saved.heightCm, 0.01)
        assertFalse(saved.syncedToCloud)
    }

    // Scenario 4 & 6: Exercise Studio & Daily Wellness tools work for guests; AI Workout picker prompts login
    @Test
    fun scenario4_and_6_exerciseStudioAndWellnessWorkForGuestsWhileAiWorkoutPromptsLogin() {
        val vm = VitalyViewModel(fakeCloudRepo, blockedAiRepo, localGuestRepository, initialSession = null)

        composeRule.setContent {
            VitalyTheme {
                val profileState by vm.profileState.collectAsStateWithLifecycle()
                val wellnessState by vm.dailyWellnessState.collectAsStateWithLifecycle()
                val workoutRecState by vm.workoutRecState.collectAsStateWithLifecycle()
                val loginPrompt by vm.loginPromptReason.collectAsStateWithLifecycle()

                ActivityStudioScreen(
                    profile = (profileState as? UiState.Success)?.data,
                    dailyWellnessState = wellnessState,
                    workoutRecState = workoutRecState,
                    onSelectAvatar = { vm.setTrainerAvatar(it) },
                    onRequestAiWorkout = { vm.requestAiWorkoutRecommendation() },
                    onUpdateWellness = { w, m, toggleW, habit ->
                        vm.updateDailyWellness(w, m, toggleW, habit)
                    }
                )

                val reason = loginPrompt
                if (reason != null) {
                    GuestLoginPromptDialog(
                        reason = reason,
                        isSigningIn = false,
                        errorMessage = null,
                        onLoginClick = {},
                        onCreateAccountClick = {},
                        onContinueAsGuestClick = { vm.dismissLoginPrompt() }
                    )
                }
            }
        }

        // Scenario 4: Exercise Studio visible with unified gender-neutral Vitaly 3D Coach & no Male/Female toggles
        composeRule.onNodeWithText("Exercise Studio").assertIsDisplayed()
        composeRule.onNodeWithText("Vitaly • 3D Coach").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("avatar_male").assertDoesNotExist()
        composeRule.onNodeWithTag("avatar_female").assertDoesNotExist()
        composeRule.onNodeWithTag("trainer_play_pause").performScrollTo().assertIsDisplayed()
        assertNull(vm.loginPromptReason.value)

        // Switching to AI Pick Routine prompts login cleanly
        composeRule.onNodeWithTag("ai_pick_workout_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(LoginPromptReason.AI_WORKOUT, vm.loginPromptReason.value)
        composeRule.onNodeWithTag("guest_login_prompt_card").assertIsDisplayed()
        composeRule.onNodeWithTag("prompt_continue_guest_button").performClick()
        composeRule.waitForIdle()
        assertNull(vm.loginPromptReason.value)

        // Scenario 6: Daily Wellness tracker works locally in Guest Mode
        composeRule.onNodeWithTag("activity_tab_wellness").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("wellness_add_water").performScrollTo().performClick()
        composeRule.onNodeWithTag("wellness_toggle_workout").performScrollTo().performClick()
        composeRule.waitForIdle()

        val reloaded = LocalGuestRepository(context)
        val todayWellness = reloaded.wellnessRecords.value[reloaded.todayDateKey()]
        assertNotNull(todayWellness)
        assertEquals(1, todayWellness?.waterGlasses)
        assertTrue(todayWellness?.workoutCompleted == true)
    }

    // Scenario 5: General Nutrition & Weight Guidance accessible in Guest Mode
    @Test
    fun scenario5_nutritionGuideAccessibleWithoutLoginForGainLossAndHealthyEating() {
        composeRule.setContent {
            VitalyTheme {
                NutritionGuideScreen(
                    onOpenDietPlanner = {},
                    onBack = {}
                )
            }
        }

        composeRule.onNodeWithText("Nutrition & Weight Guide").assertIsDisplayed()
        composeRule.onNodeWithText("Gentle, Nutrient-Dense Surplus").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("nutrition_cat_weight_loss").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Sustainable Deficit Without Crash Diets").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("nutrition_cat_healthy_eating").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Smart Everyday Food Swaps").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("nutrition_cat_nutrition_basics").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Macronutrients & Hydration").performScrollTo().assertIsDisplayed()
    }

    // Scenario 7: AI Personal Health Coach shows login prompt in UI AND backend guard blocks guest execution
    @Test
    fun scenario7_aiCoachShowsGuestLoginPromptAndEnforcesBackendGuard() = runTest {
        val vm = VitalyViewModel(fakeCloudRepo, blockedAiRepo, localGuestRepository, initialSession = null)
        var continueGuestTapped = false

        composeRule.setContent {
            VitalyTheme {
                AiCoachScreen(
                    isAuthenticated = false,
                    isSigningIn = false,
                    authErrorMessage = null,
                    messagesState = UiState.Success(emptyList()),
                    streamingState = UiState.Idle,
                    onSendMessage = { vm.sendCoachMessage(it) },
                    onClearHistory = {},
                    onOpenDietPlanner = {},
                    onLoginClick = {},
                    onCreateAccountClick = {},
                    onContinueAsGuestClick = { continueGuestTapped = true }
                )
            }
        }

        composeRule.onNodeWithTag("guest_login_prompt_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("prompt_login_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("prompt_create_account_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("prompt_continue_guest_button").performScrollTo().performClick()
        assertTrue(continueGuestTapped)

        // Direct call to ViewModel does not hit backend
        vm.sendCoachMessage("Help me lose weight")
        assertEquals(LoginPromptReason.AI_COACH, vm.loginPromptReason.value)

        // Direct call to AI Repository (bypassing ViewModel/UI) MUST throw SecurityException
        var caughtSecurity = false
        try {
            blockedAiRepo.streamCoachReply("Hi", emptyList(), null).collect {}
        } catch (_: SecurityException) {
            caughtSecurity = true
        }
        assertTrue("Expected SecurityException when calling AI Coach unauthenticated", caughtSecurity)
    }

    // Scenario 8: Customized Diet Generator shows login prompt + guest fallback AND backend guard blocks guest execution
    @Test
    fun scenario8_dietPlannerShowsGuestLoginPromptAndEnforcesBackendGuard() = runTest {
        val vm = VitalyViewModel(fakeCloudRepo, blockedAiRepo, localGuestRepository, initialSession = null)
        var openedNutritionGuide = false

        composeRule.setContent {
            VitalyTheme {
                DietPlannerScreen(
                    isAuthenticated = false,
                    isSigningIn = false,
                    authErrorMessage = null,
                    profile = null,
                    draftState = UiState.Idle,
                    savedPlansState = UiState.Success(emptyList()),
                    replacingMealKey = null,
                    onGeneratePlan = { vm.generateMealPlan(it) },
                    onSaveDraftPlan = {},
                    onReplaceDraftMeal = { _, _, _ -> },
                    onReplaceSavedMeal = { _, _, _, _ -> },
                    onToggleDraftGrocery = {},
                    onToggleSavedGrocery = { _, _ -> },
                    onDeleteSavedPlan = {},
                    onLoginClick = {},
                    onCreateAccountClick = {},
                    onContinueAsGuestClick = {},
                    onOpenNutritionGuide = { openedNutritionGuide = true },
                    onBack = {}
                )
            }
        }

        composeRule.onNodeWithTag("guest_login_prompt_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("prompt_login_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("prompt_create_account_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("diet_open_nutrition_guide").performScrollTo().performClick()
        assertTrue(openedNutritionGuide)

        // Direct call to AI Repository MUST throw SecurityException for guest
        var dietBlocked = false
        try {
            blockedAiRepo.generateSevenDayMealPlan(
                DietPlannerRequest(
                    age = 28,
                    heightCm = 172.0,
                    weightKg = 70.0,
                    goal = FitnessGoal.MAINTENANCE,
                    activityLevel = ActivityLevel.MODERATE,
                    foodPreferences = "Balanced",
                    allergies = "",
                    dietaryRestrictions = "",
                    budgetTier = "moderate",
                    availableIngredients = "Oats, eggs",
                    cuisinePreferences = "International",
                    cookingTimeMinutes = 25
                )
            )
        } catch (_: SecurityException) {
            dietBlocked = true
        }
        assertTrue("Expected SecurityException when calling Diet Planner unauthenticated", dietBlocked)

        var insightBlocked = false
        try {
            blockedAiRepo.generateWeeklyInsight(null, emptyList(), null)
        } catch (_: SecurityException) {
            insightBlocked = true
        }
        assertTrue("Expected SecurityException when calling Weekly Insights unauthenticated", insightBlocked)
    }

    // Scenarios 9 & 10: Upgrade from Guest Mode -> Offer import -> Preserve local records & prevent duplicates
    @Test
    fun scenario9_and_10_accountUpgradeOffersImportPreservesGuestDataAndPreventsDuplicates() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)

        // Guest saves 2 BMI records and 1 wellness day locally
        localGuestRepository.saveGuestBmiReading(
            weightKg = 72.0,
            heightCm = 175.0,
            ageYears = 27,
            gender = GenderOption.MALE,
            unitSystem = UnitSystem.METRIC,
            bmi = 23.5,
            category = BmiCategory.HEALTHY,
            note = "Guest Check-in 1"
        )
        localGuestRepository.saveGuestBmiReading(
            weightKg = 71.4,
            heightCm = 175.0,
            ageYears = 27,
            gender = GenderOption.MALE,
            unitSystem = UnitSystem.METRIC,
            bmi = 23.3,
            category = BmiCategory.HEALTHY,
            note = "Guest Check-in 2"
        )
        localGuestRepository.upsertGuestDailyWellness(
            dateKey = localGuestRepository.todayDateKey(),
            waterGlasses = 5,
            waterGoalGlasses = 8,
            activeMinutes = 25,
            workoutCompleted = true,
            completedHabitIds = listOf("water")
        )

        val vm = VitalyViewModel(fakeCloudRepo, blockedAiRepo, localGuestRepository, initialSession = null)

        // Upgrade Guest Mode -> Authenticated Account
        vm.onSessionUpdated(AuthSession(uid = "user_123", displayName = "Sara", email = "sara@vitaly.app"))
        advanceUntilIdle()

        // Scenario 9: Guest import offer is automatically presented with accurate counts
        val offered = vm.pendingGuestImport.value
        assertNotNull(offered)
        assertEquals(2, offered?.unsyncedWeightLogCount)
        assertEquals(1, offered?.unsyncedWellnessDayCount)

        // Render GuestImportDialog and verify controls
        composeRule.setContent {
            VitalyTheme {
                val summary by vm.guestImportSummary.collectAsStateWithLifecycle()
                GuestImportDialog(
                    summary = summary,
                    isImporting = false,
                    onConfirmImport = { vm.confirmImportGuestData() },
                    onKeepLocalOnly = { vm.declineImportGuestData() }
                )
            }
        }
        composeRule.onNodeWithTag("guest_import_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("confirm_import_guest_data").assertIsDisplayed()
        composeRule.onNodeWithTag("decline_import_guest_data").assertIsDisplayed()

        // First test Decline -> preserves all local records intact (never silently deleted)
        vm.declineImportGuestData()
        assertNull(vm.pendingGuestImport.value)
        assertEquals(2, localGuestRepository.weightRecords.value.size)
        assertFalse(localGuestRepository.weightRecords.value.first().syncedToCloud)

        // User later triggers import from Profile ("Sync Records") -> confirm import
        vm.offerGuestDataImportIfAvailable()
        assertNotNull(vm.pendingGuestImport.value)
        vm.confirmImportGuestData()
        advanceUntilIdle()

        // Verify cloud received exactly 2 weight logs + 1 wellness day
        assertEquals(2, fakeCloudRepo.cloudWeightLogs.size)
        assertEquals(1, fakeCloudRepo.cloudWellnessByDate.size)
        assertNull(vm.pendingGuestImport.value)

        // Verify local records are STILL preserved (not deleted) and marked synced
        assertEquals(2, localGuestRepository.weightRecords.value.size)
        assertTrue(localGuestRepository.weightRecords.value.all { it.syncedToCloud })
        assertFalse(localGuestRepository.getImportSummary().hasUnsyncedRecords)

        // Verify deduplication: re-importing the same records does not create duplicate cloud rows
        fakeCloudRepo.importGuestData(
            weightRecords = localGuestRepository.weightRecords.value,
            wellnessRecords = localGuestRepository.wellnessRecords.value.values.toList(),
            guestPrefs = localGuestRepository.preferences.value
        )
        assertEquals(2, fakeCloudRepo.cloudWeightLogs.size)
    }

    private class FakeVitalyRepository : VitalyRepository(
        dbProvider = { error("Firestore not used in FakeVitalyRepository") },
        authProvider = { error("FirebaseAuth not used in FakeVitalyRepository") }
    ) {
        val cloudWeightLogs = linkedMapOf<String, GuestWeightRecord>()
        val cloudWellnessByDate = linkedMapOf<String, GuestWellnessRecord>()
        private val profileFlow = MutableStateFlow<UserProfile?>(null)

        override fun observeUserProfile(userId: String): Flow<UserProfile?> = profileFlow

        override fun observeWeightLogs(userId: String): Flow<List<WeightLog>> =
            flowOf(cloudWeightLogs.values.map { it.toWeightLog() })

        override fun observeDailyWellness(userId: String, dateKey: String): Flow<DailyWellness?> =
            flowOf(cloudWellnessByDate[dateKey]?.toDailyWellness())

        override fun observeMealPlans(userId: String): Flow<List<MealPlanDocument>> =
            flowOf(emptyList())

        override fun observeCoachMessages(userId: String): Flow<List<CoachMessage>> =
            flowOf(emptyList())

        override suspend fun ensureUserProfile(displayName: String, email: String?): Result<Unit> {
            if (profileFlow.value == null) {
                profileFlow.value = UserProfile(
                    userId = "user_123",
                    displayName = displayName,
                    email = email
                )
            }
            return Result.success(Unit)
        }

        override suspend fun importGuestData(
            weightRecords: List<GuestWeightRecord>,
            wellnessRecords: List<GuestWellnessRecord>,
            guestPrefs: GuestPreferences
        ): Result<Pair<Set<String>, Set<String>>> {
            val importedLogs = mutableSetOf<String>()
            val importedDates = mutableSetOf<String>()

            weightRecords.forEach { rec ->
                if (!cloudWeightLogs.containsKey(rec.clientRecordId)) {
                    cloudWeightLogs[rec.clientRecordId] = rec
                }
                importedLogs += rec.clientRecordId
            }

            wellnessRecords.forEach { w ->
                val existing = cloudWellnessByDate[w.dateKey]
                cloudWellnessByDate[w.dateKey] = if (existing == null) {
                    w
                } else {
                    existing.copy(
                        waterGlasses = maxOf(existing.waterGlasses, w.waterGlasses),
                        activeMinutes = maxOf(existing.activeMinutes, w.activeMinutes),
                        workoutCompleted = existing.workoutCompleted || w.workoutCompleted,
                        completedHabitIds = (existing.completedHabitIds + w.completedHabitIds).distinct()
                    )
                }
                importedDates += w.dateKey
            }

            return Result.success(importedLogs to importedDates)
        }
    }
}
