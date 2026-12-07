package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DietPlannerRequest
import com.example.data.GuestImportSummary
import com.example.data.LocalGuestRepository
import com.example.data.VitalyAiRepository
import com.example.data.VitalyRepository
import com.example.domain.BmiCalculator
import com.example.domain.ExerciseLibrary
import com.example.model.ActivityLevel
import com.example.model.BmiResult
import com.example.model.CoachMessage
import com.example.model.DailyWellness
import com.example.model.ExerciseDefinition
import com.example.model.FitnessGoal
import com.example.model.GenderOption
import com.example.model.GroceryItem
import com.example.model.MealDay
import com.example.model.MealPlanDocument
import com.example.model.TrainerAvatar
import com.example.model.UiState
import com.example.model.UnitSystem
import com.example.model.UserProfile
import com.example.model.WeightLog
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DraftMealPlan(
    val title: String,
    val goal: FitnessGoal,
    val cuisineStyle: String,
    val budgetTier: String,
    val targetCalories: Int,
    val summary: String,
    val days: List<MealDay>,
    val groceryItems: List<GroceryItem>
)

data class WorkoutRecommendation(
    val note: String,
    val exercises: List<ExerciseDefinition>
)

data class AuthSession(
    val uid: String,
    val displayName: String,
    val email: String?
)

enum class LoginPromptReason(
    val title: String,
    val description: String
) {
    AI_COACH(
        title = "Unlock AI Personal Health Coach",
        description = "Create a free Vitaly account to chat with your personalized AI wellness coach, get tailored advice for your BMI and goals, and keep your conversation synced across devices."
    ),
    AI_DIET_PLANNER(
        title = "Unlock Personalized 7-Day AI Meal Plans",
        description = "Sign in or create an account to generate customized 7-day meal plans tailored to your allergies, budget, cuisine, and fitness goals, with cloud-saved grocery lists."
    ),
    AI_WORKOUT(
        title = "Unlock AI Routine Picker",
        description = "Sign in to get personalized studio workout recommendations matched to your BMI, fitness goal, and activity level. You can still browse all 3D demos freely as a guest!"
    ),
    WEEKLY_INSIGHTS(
        title = "Unlock Weekly AI Insights & Cloud Sync",
        description = "Create an account to receive personalized weekly AI progress insights and securely back up your long-term weight history across devices."
    ),
    PERSONAL_PROFILE(
        title = "Save Your Personal Health Profile",
        description = "Sign in or create an account to save your full health profile in the cloud, sync weight history across devices, and personalize AI guidance."
    )
}

@OptIn(ExperimentalCoroutinesApi::class)
class VitalyViewModel(
    private val repository: VitalyRepository,
    private val aiRepository: VitalyAiRepository,
    private val localGuestRepository: LocalGuestRepository,
    initialSession: AuthSession? = null
) : ViewModel() {

    private companion object {
        const val TAG = "VitalyViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }

    private val _authSession = MutableStateFlow(initialSession)
    val authSession: StateFlow<AuthSession?> = _authSession.asStateFlow()

    val isAuthenticated: StateFlow<Boolean> = _authSession
        .map { it != null }
        .stateIn(viewModelScope, SharingStarted.Eagerly, initialSession != null)

    private var lastInitializedUid: String? = null
    private var lastOfferedImportUid: String? = null

    private val _loginPromptReason = MutableStateFlow<LoginPromptReason?>(null)
    val loginPromptReason: StateFlow<LoginPromptReason?> = _loginPromptReason.asStateFlow()

    private val _pendingGuestImport = MutableStateFlow<GuestImportSummary?>(null)
    val pendingGuestImport: StateFlow<GuestImportSummary?> = _pendingGuestImport.asStateFlow()

    private val _isImportingGuestData = MutableStateFlow(false)
    val isImportingGuestData: StateFlow<Boolean> = _isImportingGuestData.asStateFlow()

    val guestImportSummary: StateFlow<GuestImportSummary> =
        localGuestRepository.weightRecords.flatMapLatest {
            localGuestRepository.wellnessRecords.map {
                localGuestRepository.getImportSummary()
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = localGuestRepository.getImportSummary()
        )

    private fun <T> Flow<T>.toUiStateFlow(label: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val profileState: StateFlow<UiState<UserProfile?>> = _authSession
        .flatMapLatest { session ->
            if (session == null) {
                localGuestRepository.guestProfileFlow.map<UserProfile, UserProfile?> { it }
            } else {
                repository.observeUserProfile(session.uid)
            }
        }
        .toUiStateFlow("profile")

    val weightLogsState: StateFlow<UiState<List<WeightLog>>> = _authSession
        .flatMapLatest { session ->
            if (session == null) {
                localGuestRepository.weightLogsFlow
            } else {
                repository.observeWeightLogs(session.uid)
            }
        }
        .toUiStateFlow("weight history")

    val dailyWellnessState: StateFlow<UiState<DailyWellness?>> = _authSession
        .flatMapLatest { session ->
            if (session == null) {
                localGuestRepository.observeDailyWellness(localGuestRepository.todayDateKey())
            } else {
                repository.observeDailyWellness(session.uid)
            }
        }
        .toUiStateFlow("daily wellness")

    val mealPlansState: StateFlow<UiState<List<MealPlanDocument>>> = _authSession
        .flatMapLatest { session ->
            if (session == null) flowOf(emptyList())
            else repository.observeMealPlans(session.uid)
        }
        .toUiStateFlow("meal plans")

    val coachMessagesState: StateFlow<UiState<List<CoachMessage>>> = _authSession
        .flatMapLatest { session ->
            if (session == null) flowOf(emptyList())
            else repository.observeCoachMessages(session.uid)
        }
        .toUiStateFlow("coach chat")

    private val _coachStreamingState = MutableStateFlow<UiState<String>>(UiState.Idle)
    val coachStreamingState: StateFlow<UiState<String>> = _coachStreamingState.asStateFlow()

    private val _dietDraftState = MutableStateFlow<UiState<DraftMealPlan>>(UiState.Idle)
    val dietDraftState: StateFlow<UiState<DraftMealPlan>> = _dietDraftState.asStateFlow()

    private val _replacingMealKey = MutableStateFlow<String?>(null)
    val replacingMealKey: StateFlow<String?> = _replacingMealKey.asStateFlow()

    private val _workoutRecState = MutableStateFlow<UiState<WorkoutRecommendation>>(UiState.Idle)
    val workoutRecState: StateFlow<UiState<WorkoutRecommendation>> = _workoutRecState.asStateFlow()

    private val _weeklyInsightState = MutableStateFlow<UiState<String>>(UiState.Idle)
    val weeklyInsightState: StateFlow<UiState<String>> = _weeklyInsightState.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    // Interactive BMI Calculator State (works offline & in Guest Mode)
    private val _bmiResult = MutableStateFlow(
        localGuestRepository.preferences.value.let { prefs ->
            BmiCalculator.calculate(
                weightKg = prefs.currentWeightKg,
                heightCm = prefs.heightCm,
                ageYears = prefs.age
            )
        }
    )
    val bmiResult: StateFlow<BmiResult> = _bmiResult.asStateFlow()

    init {
        initialSession?.let { onSessionUpdated(it) }
    }

    fun onSessionUpdated(session: AuthSession?) {
        _authSession.value = session
        if (session == null) {
            lastInitializedUid = null
            lastOfferedImportUid = null
            _pendingGuestImport.value = null
            _coachStreamingState.value = UiState.Idle
            _dietDraftState.value = UiState.Idle
            _workoutRecState.value = UiState.Idle
            _weeklyInsightState.value = UiState.Idle
            return
        }

        // Dismiss any guest login gate once signed in
        _loginPromptReason.value = null

        if (lastInitializedUid != session.uid) {
            lastInitializedUid = session.uid
            viewModelScope.launch {
                val result = repository.ensureUserProfile(session.displayName, session.email)
                if (result.isFailure) {
                    _statusBanner.value = result.exceptionOrNull()?.localizedMessage
                        ?: "Could not initialize cloud profile."
                } else if (lastOfferedImportUid != session.uid) {
                    val summary = localGuestRepository.getImportSummary()
                    if (summary.hasUnsyncedRecords) {
                        lastOfferedImportUid = session.uid
                        _pendingGuestImport.value = summary
                    }
                }
            }
        }
    }

    fun requestLoginPrompt(reason: LoginPromptReason) {
        if (_authSession.value == null) {
            _loginPromptReason.value = reason
        }
    }

    fun dismissLoginPrompt() {
        _loginPromptReason.value = null
    }

    fun offerGuestDataImportIfAvailable() {
        if (_authSession.value == null) return
        val summary = localGuestRepository.getImportSummary()
        if (summary.hasUnsyncedRecords) {
            _pendingGuestImport.value = summary
        } else {
            _statusBanner.value = "All local guest records are already synced."
        }
    }

    fun confirmImportGuestData() {
        if (_authSession.value == null) return
        val weightRecords = localGuestRepository.getUnsyncedWeightRecords()
        val wellnessRecords = localGuestRepository.getUnsyncedWellnessRecords()
        val prefs = localGuestRepository.preferences.value

        if (weightRecords.isEmpty() && wellnessRecords.isEmpty()) {
            _pendingGuestImport.value = null
            return
        }

        viewModelScope.launch {
            _isImportingGuestData.value = true
            val res = repository.importGuestData(weightRecords, wellnessRecords, prefs)
            _isImportingGuestData.value = false
            if (res.isSuccess) {
                val (syncedLogIds, syncedDates) = res.getOrThrow()
                // Mark as synced while preserving all local records on device
                localGuestRepository.markRecordsSynced(syncedLogIds, syncedDates)
                _pendingGuestImport.value = null
                _statusBanner.value = "Synced ${syncedLogIds.size} BMI logs and ${syncedDates.size} wellness days to your account!"
            } else {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage
                    ?: "Could not sync guest data right now. Your local records remain safe."
            }
        }
    }

    fun declineImportGuestData() {
        // Never silently delete guest data; simply dismiss the modal
        _pendingGuestImport.value = null
        _statusBanner.value = "Guest records kept safely on this device."
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun calculateBmi(
        weightKg: Double,
        heightCm: Double,
        ageYears: Int,
        isPregnantContext: Boolean = false
    ): BmiResult {
        val result = BmiCalculator.calculate(weightKg, heightCm, ageYears, isPregnantContext)
        _bmiResult.value = result
        if (_authSession.value == null) {
            localGuestRepository.updateGuestBasicPrefs(
                age = ageYears,
                heightCm = heightCm,
                currentWeightKg = weightKg
            )
        }
        return result
    }

    fun saveBmiReading(
        weightKg: Double,
        heightCm: Double,
        ageYears: Int,
        gender: GenderOption,
        unitSystem: UnitSystem,
        note: String?
    ) {
        val result = calculateBmi(weightKg, heightCm, ageYears)
        if (_authSession.value == null) {
            localGuestRepository.saveGuestBmiReading(
                weightKg = weightKg,
                heightCm = heightCm,
                ageYears = ageYears,
                gender = gender,
                unitSystem = unitSystem,
                bmi = result.bmi,
                category = result.category,
                note = note
            )
            _statusBanner.value = "Saved BMI ${result.bmi} locally on this device"
            return
        }

        val existingLogs = (weightLogsState.value as? UiState.Success)?.data.orEmpty()
        viewModelScope.launch {
            repository.updateProfileFields(
                mapOf(
                    "age" to ageYears.coerceIn(5, 120).toLong(),
                    "gender" to gender.wireValue,
                    "unitSystem" to unitSystem.wireValue
                )
            )
            val logResult = repository.logBmiWeightEntry(
                weightKg = weightKg,
                heightCm = heightCm,
                bmi = result.bmi,
                category = result.category,
                note = note,
                isFirstEntry = existingLogs.isEmpty()
            )
            _statusBanner.value = if (logResult.isSuccess) {
                "Saved BMI ${result.bmi} to your progress history"
            } else {
                logResult.exceptionOrNull()?.localizedMessage ?: "Failed to save weight entry"
            }
        }
    }

    fun deleteWeightLog(logId: String) {
        if (_authSession.value == null) {
            localGuestRepository.deleteGuestWeightLog(logId)
            _statusBanner.value = "Removed local entry"
            return
        }
        viewModelScope.launch {
            val res = repository.deleteWeightLog(logId)
            if (res.isFailure) {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to delete entry"
            }
        }
    }

    fun updateGuestUnitSystem(unitSystem: UnitSystem) {
        if (_authSession.value == null) {
            localGuestRepository.updateGuestBasicPrefs(unitSystem = unitSystem)
        }
    }

    fun updateProfile(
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
    ) {
        if (_authSession.value == null) {
            _loginPromptReason.value = LoginPromptReason.PERSONAL_PROFILE
            return
        }
        viewModelScope.launch {
            val res = repository.updateProfileFields(
                mapOf(
                    "displayName" to displayName.trim().ifBlank { "Friend" }.take(60),
                    "age" to age.coerceIn(5, 120).toLong(),
                    "gender" to gender.wireValue,
                    "heightCm" to heightCm.coerceIn(50.0, 260.0),
                    "currentWeightKg" to currentWeightKg.coerceIn(15.0, 350.0),
                    "goalWeightKg" to goalWeightKg.coerceIn(15.0, 350.0),
                    "unitSystem" to unitSystem.wireValue,
                    "activityLevel" to activityLevel.wireValue,
                    "fitnessGoal" to fitnessGoal.wireValue,
                    "trainerAvatar" to trainerAvatar.wireValue,
                    "dietPreferences" to dietPreferences.trim().take(300),
                    "allergies" to allergies.trim().take(300)
                )
            )
            _statusBanner.value = if (res.isSuccess) {
                "Profile updated"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Could not update profile"
            }
        }
    }

    fun setTrainerAvatar(avatar: TrainerAvatar) {
        if (_authSession.value == null) {
            localGuestRepository.updateGuestTrainerAvatar(avatar)
            return
        }
        viewModelScope.launch {
            repository.updateProfileFields(mapOf("trainerAvatar" to avatar.wireValue))
        }
    }

    fun updateDailyWellness(
        waterGlassesDelta: Int = 0,
        activeMinutesDelta: Int = 0,
        toggleWorkoutDone: Boolean = false,
        toggleHabitId: String? = null
    ) {
        val current = (dailyWellnessState.value as? UiState.Success)?.data
        val water = ((current?.waterGlasses?.toInt() ?: 0) + waterGlassesDelta).coerceIn(0, 30)
        val goalWater = (current?.waterGoalGlasses?.toInt() ?: 8).coerceIn(1, 20)
        val minutes = ((current?.activeMinutes?.toInt() ?: 0) + activeMinutesDelta).coerceIn(0, 600)
        val workoutDone = if (toggleWorkoutDone) !(current?.workoutCompleted ?: false) else (current?.workoutCompleted ?: false)
        val habits = (current?.completedHabitIds ?: emptyList()).toMutableList()
        if (toggleHabitId != null) {
            if (habits.contains(toggleHabitId)) habits.remove(toggleHabitId) else habits.add(toggleHabitId)
        }

        if (_authSession.value == null) {
            localGuestRepository.upsertGuestDailyWellness(
                dateKey = localGuestRepository.todayDateKey(),
                waterGlasses = water,
                waterGoalGlasses = goalWater,
                activeMinutes = minutes,
                workoutCompleted = workoutDone,
                completedHabitIds = habits
            )
            return
        }

        viewModelScope.launch {
            val res = repository.upsertDailyWellness(
                dateKey = repository.todayDateKey(),
                waterGlasses = water,
                waterGoalGlasses = goalWater,
                activeMinutes = minutes,
                workoutCompleted = workoutDone,
                completedHabitIds = habits
            )
            if (res.isFailure) {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to update daily wellness"
            }
        }
    }

    fun sendCoachMessage(userInput: String) {
        if (_authSession.value == null) {
            _loginPromptReason.value = LoginPromptReason.AI_COACH
            return
        }
        val trimmed = userInput.trim()
        if (trimmed.isEmpty()) return
        val history = (coachMessagesState.value as? UiState.Success)?.data.orEmpty()
        val profile = (profileState.value as? UiState.Success)?.data

        viewModelScope.launch {
            val saveUserMsg = repository.addCoachMessage("user", trimmed)
            if (saveUserMsg.isFailure) {
                _coachStreamingState.value = UiState.Error(
                    saveUserMsg.exceptionOrNull()?.localizedMessage ?: "Failed to save message"
                )
                return@launch
            }
            _coachStreamingState.value = UiState.Loading
            var finalReply = ""
            try {
                aiRepository.streamCoachReply(trimmed, history, profile).collect { partial ->
                    finalReply = partial
                    _coachStreamingState.value = UiState.Streaming(partial)
                }
                if (finalReply.isNotBlank()) {
                    repository.addCoachMessage("assistant", finalReply)
                    _coachStreamingState.value = UiState.Idle
                } else {
                    _coachStreamingState.value = UiState.Error("AI Coach returned an empty response.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI Coach timed out", e)
                _coachStreamingState.value = UiState.Error("AI Coach timed out. Please check your connection and try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: SecurityException) {
                Log.w(TAG, "Unauthorized AI Coach access blocked", e)
                _coachStreamingState.value = UiState.Error(e.message ?: "Authentication required.")
                _loginPromptReason.value = LoginPromptReason.AI_COACH
            } catch (e: Exception) {
                Log.e(TAG, "AI Coach error", e)
                _coachStreamingState.value = UiState.Error(e.localizedMessage ?: "AI Coach failed to respond.")
            }
        }
    }

    fun clearCoachHistory() {
        if (_authSession.value == null) return
        val ids = (coachMessagesState.value as? UiState.Success)?.data?.map { it.id }.orEmpty()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repository.clearCoachMessages(ids)
            _coachStreamingState.value = UiState.Idle
        }
    }

    fun generateMealPlan(request: DietPlannerRequest) {
        if (_authSession.value == null) {
            _loginPromptReason.value = LoginPromptReason.AI_DIET_PLANNER
            return
        }
        viewModelScope.launch {
            _dietDraftState.value = UiState.Loading
            try {
                val result = aiRepository.generateSevenDayMealPlan(request)
                _dietDraftState.value = UiState.Success(
                    DraftMealPlan(
                        title = result.title,
                        goal = request.goal,
                        cuisineStyle = request.cuisinePreferences.ifBlank { "Pakistani & International" },
                        budgetTier = request.budgetTier,
                        targetCalories = result.targetCalories,
                        summary = result.summary,
                        days = result.days,
                        groceryItems = result.groceryItems
                    )
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Meal plan generation timed out", e)
                _dietDraftState.value = UiState.Error("Meal plan generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: SecurityException) {
                Log.w(TAG, "Unauthorized diet plan generation blocked", e)
                _dietDraftState.value = UiState.Error(e.message ?: "Authentication required.")
                _loginPromptReason.value = LoginPromptReason.AI_DIET_PLANNER
            } catch (e: Exception) {
                Log.e(TAG, "Meal plan generation failed", e)
                _dietDraftState.value = UiState.Error(e.localizedMessage ?: "Failed to generate meal plan.")
            }
        }
    }

    fun replaceDraftMeal(dayIndex: Int, mealIndex: Int, allergies: String) {
        if (_authSession.value == null) {
            _loginPromptReason.value = LoginPromptReason.AI_DIET_PLANNER
            return
        }
        val currentState = _dietDraftState.value as? UiState.Success ?: return
        val draft = currentState.data
        val day = draft.days.getOrNull(dayIndex) ?: return
        val meal = day.meals.getOrNull(mealIndex) ?: return
        val key = "${dayIndex}_$mealIndex"

        viewModelScope.launch {
            _replacingMealKey.value = key
            try {
                val updatedMeal = aiRepository.replaceSingleMeal(
                    currentMeal = meal,
                    goal = draft.goal,
                    cuisineStyle = draft.cuisineStyle,
                    budgetTier = draft.budgetTier,
                    allergies = allergies
                )
                val newMeals = day.meals.toMutableList().apply { set(mealIndex, updatedMeal) }
                val newDay = day.copy(
                    meals = newMeals,
                    totalCalories = newMeals.sumOf { it.calories }
                )
                val newDays = draft.days.toMutableList().apply { set(dayIndex, newDay) }
                _dietDraftState.value = UiState.Success(draft.copy(days = newDays))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Meal replacement failed", e)
                _statusBanner.value = e.localizedMessage ?: "Could not replace meal."
            } finally {
                _replacingMealKey.value = null
            }
        }
    }

    fun replaceSavedMeal(plan: MealPlanDocument, dayIndex: Int, mealIndex: Int, allergies: String) {
        if (_authSession.value == null) {
            _loginPromptReason.value = LoginPromptReason.AI_DIET_PLANNER
            return
        }
        val days = plan.parsedDays().toMutableList()
        val day = days.getOrNull(dayIndex) ?: return
        val meal = day.meals.getOrNull(mealIndex) ?: return
        val goal = FitnessGoal.fromWire(plan.goalType)
        val key = "${plan.id}_${dayIndex}_$mealIndex"

        viewModelScope.launch {
            _replacingMealKey.value = key
            try {
                val updatedMeal = aiRepository.replaceSingleMeal(
                    currentMeal = meal,
                    goal = goal,
                    cuisineStyle = plan.cuisineStyle,
                    budgetTier = plan.budgetTier,
                    allergies = allergies
                )
                val newMeals = day.meals.toMutableList().apply { set(mealIndex, updatedMeal) }
                days[dayIndex] = day.copy(meals = newMeals, totalCalories = newMeals.sumOf { it.calories })
                repository.updateMealPlan(plan.id, days, plan.parsedGrocery())
                _statusBanner.value = "Updated ${updatedMeal.mealType} with ${updatedMeal.name}"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Saved meal replacement failed", e)
                _statusBanner.value = e.localizedMessage ?: "Could not replace saved meal."
            } finally {
                _replacingMealKey.value = null
            }
        }
    }

    fun saveDraftMealPlan() {
        if (_authSession.value == null) {
            _loginPromptReason.value = LoginPromptReason.AI_DIET_PLANNER
            return
        }
        val draft = (_dietDraftState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            val res = repository.saveMealPlan(
                title = draft.title,
                goal = draft.goal,
                cuisineStyle = draft.cuisineStyle,
                budgetTier = draft.budgetTier,
                targetCalories = draft.targetCalories,
                summary = draft.summary,
                days = draft.days,
                groceryItems = draft.groceryItems
            )
            _statusBanner.value = if (res.isSuccess) {
                "Meal plan & grocery list saved offline & to cloud!"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to save meal plan"
            }
        }
    }

    fun toggleDraftGrocery(index: Int) {
        val draft = (_dietDraftState.value as? UiState.Success)?.data ?: return
        val list = draft.groceryItems.toMutableList()
        val item = list.getOrNull(index) ?: return
        list[index] = item.copy(checked = !item.checked)
        _dietDraftState.value = UiState.Success(draft.copy(groceryItems = list))
    }

    fun toggleSavedPlanGrocery(plan: MealPlanDocument, index: Int) {
        if (_authSession.value == null) return
        val groceries = plan.parsedGrocery().toMutableList()
        val item = groceries.getOrNull(index) ?: return
        groceries[index] = item.copy(checked = !item.checked)
        viewModelScope.launch {
            repository.updateMealPlan(plan.id, plan.parsedDays(), groceries)
        }
    }

    fun deleteSavedMealPlan(planId: String) {
        if (_authSession.value == null) return
        viewModelScope.launch {
            val res = repository.deleteMealPlan(planId)
            if (res.isFailure) {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to delete meal plan"
            }
        }
    }

    fun requestAiWorkoutRecommendation() {
        if (_authSession.value == null) {
            _loginPromptReason.value = LoginPromptReason.AI_WORKOUT
            return
        }
        val profile = (profileState.value as? UiState.Success)?.data
        val bmi = _bmiResult.value.bmi
        viewModelScope.launch {
            _workoutRecState.value = UiState.Loading
            try {
                val (note, exercises) = aiRepository.recommendExercisesForUser(profile, bmi)
                _workoutRecState.value = UiState.Success(WorkoutRecommendation(note, exercises))
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Workout recommendation timed out", e)
                _workoutRecState.value = UiState.Error("Workout recommendation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: SecurityException) {
                Log.w(TAG, "Unauthorized AI workout recommendation blocked", e)
                _workoutRecState.value = UiState.Error(e.message ?: "Authentication required.")
                _loginPromptReason.value = LoginPromptReason.AI_WORKOUT
            } catch (e: Exception) {
                Log.e(TAG, "Workout recommendation failed", e)
                _workoutRecState.value = UiState.Error(e.localizedMessage ?: "Failed to get AI workout recommendation.")
            }
        }
    }

    fun requestWeeklyAiInsight() {
        if (_authSession.value == null) {
            _loginPromptReason.value = LoginPromptReason.WEEKLY_INSIGHTS
            return
        }
        val profile = (profileState.value as? UiState.Success)?.data
        val logs = (weightLogsState.value as? UiState.Success)?.data.orEmpty()
        val wellness = (dailyWellnessState.value as? UiState.Success)?.data
        viewModelScope.launch {
            _weeklyInsightState.value = UiState.Loading
            try {
                val insight = aiRepository.generateWeeklyInsight(profile, logs, wellness)
                _weeklyInsightState.value = UiState.Success(insight)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Weekly AI insight timed out", e)
                _weeklyInsightState.value = UiState.Error("Weekly insight timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: SecurityException) {
                Log.w(TAG, "Unauthorized weekly AI insight blocked", e)
                _weeklyInsightState.value = UiState.Error(e.message ?: "Authentication required.")
                _loginPromptReason.value = LoginPromptReason.WEEKLY_INSIGHTS
            } catch (e: Exception) {
                Log.e(TAG, "Weekly AI insight failed", e)
                _weeklyInsightState.value = UiState.Error(e.localizedMessage ?: "Failed to generate weekly AI insight.")
            }
        }
    }
}
