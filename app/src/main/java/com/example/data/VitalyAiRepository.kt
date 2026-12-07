package com.example.data

import android.util.Log
import com.example.domain.ExerciseLibrary
import com.example.model.ActivityLevel
import com.example.model.CoachMessage
import com.example.model.ExerciseDefinition
import com.example.model.FitnessGoal
import com.example.model.GroceryItem
import com.example.model.MealDay
import com.example.model.MealItem
import com.example.model.UserProfile
import com.example.model.WeightLog
import com.example.model.DailyWellness
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "VitalyAiRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

data class DietPlannerRequest(
    val age: Int,
    val heightCm: Double,
    val weightKg: Double,
    val goal: FitnessGoal,
    val activityLevel: ActivityLevel,
    val foodPreferences: String,
    val allergies: String,
    val dietaryRestrictions: String,
    val budgetTier: String,
    val availableIngredients: String,
    val cuisinePreferences: String,
    val cookingTimeMinutes: Int
)

data class GeneratedMealPlanResult(
    val title: String,
    val targetCalories: Int,
    val summary: String,
    val days: List<MealDay>,
    val groceryItems: List<GroceryItem>
)

fun interface AiAuthGuard {
    suspend fun requireAuthenticatedToken(): String
}

class FirebaseAiAuthGuard(
    private val authProvider: () -> FirebaseAuth = { Firebase.auth }
) : AiAuthGuard {
    override suspend fun requireAuthenticatedToken(): String {
        val user = authProvider().currentUser
            ?: throw SecurityException("Authentication required: Sign in to access personalized AI services.")
        if (user.isAnonymous) {
            throw SecurityException("Authentication required: Guest sessions cannot access personalized AI services.")
        }
        val token = user.getIdToken(false).await()?.token
        if (token.isNullOrBlank()) {
            throw SecurityException("Authentication token unavailable. Please sign in again.")
        }
        return token
    }
}

class VitalyAiRepository(
    private val authGuard: AiAuthGuard = FirebaseAiAuthGuard()
) {

    private val coachSystemInstruction = content {
        text(
            """
            You are Vitaly AI Health Coach — warm, supportive, practical, and evidence-based.
            Help the user with healthy weight gain, sustainable weight loss, weight maintenance,
            balanced eating (including Pakistani and international whole-food meals), food alternatives,
            and safe home exercise guidance.
            SAFETY RULES:
            - Never provide medical diagnoses, prescribe treatments, or replace a clinician.
            - Never recommend crash diets, extreme calorie deficits (<1200 kcal/day), unsafe supplements,
              or excessive overtraining.
            - Respect all user allergies, dietary restrictions, and age context (for users under 20 or
              mentioning pregnancy, advise consulting a qualified healthcare professional).
            - Keep answers friendly, concise, structured with clear bullet points, and immediately actionable.
            """.trimIndent()
        )
    }

    private fun createCoachModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = coachSystemInstruction,
            generationConfig = generationConfig {
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryCoachModel by lazy {
        createCoachModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackCoachModel by lazy {
        createCoachModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val mealItemSchema = Schema.obj(
        properties = mapOf(
            "mealType" to Schema.string("Breakfast, Lunch, Snack, or Dinner"),
            "name" to Schema.string("Dish name"),
            "calories" to Schema.integer("Approximate kcal"),
            "proteinGrams" to Schema.integer("Protein in grams"),
            "carbsGrams" to Schema.integer("Carbs in grams"),
            "fatsGrams" to Schema.integer("Fats in grams"),
            "servingInfo" to Schema.string("Portion size description"),
            "ingredients" to Schema.array(Schema.string(), "List of ingredients with amounts"),
            "instructions" to Schema.string("Clear 2-3 sentence preparation steps"),
            "alternatives" to Schema.array(Schema.string(), "2 suitable healthier or budget food swaps")
        )
    )

    private val mealPlanSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string("Short inviting title for the 7-day plan"),
            "targetCalories" to Schema.integer("Appropriate daily calorie target between 1300 and 3800"),
            "summary" to Schema.string("Practical guidance summary for the user's goal and exercise pairing, max 450 chars"),
            "days" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "dayNumber" to Schema.integer("Day index 1 to 7"),
                        "dayLabel" to Schema.string("e.g. Day 1 - Monday"),
                        "totalCalories" to Schema.integer("Sum of daily meal calories"),
                        "meals" to Schema.array(items = mealItemSchema, description = "3 to 4 balanced meals")
                    )
                ),
                description = "7 days of structured meals"
            ),
            "groceryItems" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "name" to Schema.string("Ingredient with quantity"),
                        "category" to Schema.string("Produce, Protein, Grains, Dairy, or Spices")
                    )
                ),
                description = "Consolidated weekly grocery list up to 35 items"
            )
        )
    )

    private fun createPlanModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = mealPlanSchema
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryPlanModel by lazy {
        createPlanModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackPlanModel by lazy {
        createPlanModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private fun createSingleMealModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = mealItemSchema
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primarySingleMealModel by lazy {
        createSingleMealModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackSingleMealModel by lazy {
        createSingleMealModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val workoutSchema = Schema.obj(
        properties = mapOf(
            "coachNote" to Schema.string("Brief encouraging 2-sentence explanation of why these moves fit the user"),
            "exerciseIds" to Schema.array(
                items = Schema.string(),
                description = "3 to 5 IDs strictly chosen from the provided verified library list"
            )
        )
    )

    private fun createWorkoutModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = workoutSchema
                maxOutputTokens = 1024
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryWorkoutModel by lazy {
        createWorkoutModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackWorkoutModel by lazy {
        createWorkoutModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    fun streamCoachReply(
        userMessage: String,
        history: List<CoachMessage>,
        profile: UserProfile?
    ): Flow<String> = flow {
        authGuard.requireAuthenticatedToken()
        val profileContext = if (profile != null) {
            val heightM = profile.heightCm / 100.0
            val bmi = if (heightM > 0) profile.currentWeightKg / (heightM * heightM) else 22.0
            """
            [User Wellness Context — use gently when relevant:
            Name: ${profile.displayName}, Age: ${profile.age}, Height: ${profile.heightCm} cm,
            Current Weight: ${profile.currentWeightKg} kg, Goal Weight: ${profile.goalWeightKg} kg,
            Approx BMI: ${"%.1f".format(bmi)}, Goal: ${profile.fitnessGoal},
            Activity: ${profile.activityLevel}, Diet Prefs: ${profile.dietPreferences ?: "None"},
            Allergies: ${profile.allergies ?: "None"}]
            """.trimIndent()
        } else ""

        val chatHistory: List<Content> = history.takeLast(12).map { msg ->
            content(if (msg.sender == "user") "user" else "model") {
                text(msg.text)
            }
        }

        val promptToSend = if (profileContext.isNotBlank()) {
            "$profileContext\n\nUser asks: $userMessage"
        } else {
            userMessage
        }

        try {
            withTimeout(PRIMARY_TIMEOUT_MS) {
                val chat = primaryCoachModel.startChat(history = chatHistory)
                val accumulated = StringBuilder()
                chat.sendMessageStream(promptToSend).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        accumulated.append(delta)
                        emit(accumulated.toString())
                    }
                }
                if (accumulated.isBlank()) {
                    throw IllegalStateException("Empty response from primary coach model.")
                }
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary coach stream timed out; falling back", e)
            streamFallbackCoach(chatHistory, promptToSend).collect { emit(it) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary coach stream failed transiently; falling back", e)
            streamFallbackCoach(chatHistory, promptToSend).collect { emit(it) }
        }
    }

    private fun streamFallbackCoach(
        chatHistory: List<Content>,
        promptToSend: String
    ): Flow<String> = flow {
        withTimeout(FALLBACK_TIMEOUT_MS) {
            val chat = fallbackCoachModel.startChat(history = chatHistory)
            val accumulated = StringBuilder()
            chat.sendMessageStream(promptToSend).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    emit(accumulated.toString())
                }
            }
            if (accumulated.isBlank()) {
                throw IllegalStateException("AI Coach returned an empty response.")
            }
        }
    }

    suspend fun generateSevenDayMealPlan(req: DietPlannerRequest): GeneratedMealPlanResult {
        authGuard.requireAuthenticatedToken()
        val goalDescription = when (req.goal) {
            FitnessGoal.WEIGHT_GAIN -> "Healthy Weight Gain (nutritious modest calorie surplus +300 kcal, protein-rich, paired with strength training)"
            FitnessGoal.WEIGHT_LOSS -> "Sustainable Weight Loss (safe moderate deficit -350 to -450 kcal, never below 1300 kcal, high satiety & fiber, paired with cardio + light strength)"
            FitnessGoal.MAINTENANCE -> "Weight Maintenance (balanced maintenance calories, steady daily energy, nutritional variety)"
        }

        val prompt = """
            Generate a complete, practical 7-day personalized meal plan as valid JSON matching the schema.
            User Details:
            - Age: ${req.age} years
            - Height: ${req.heightCm} cm, Weight: ${req.weightKg} kg
            - Goal: $goalDescription
            - Activity Level: ${req.activityLevel.label}
            - Cuisine Preferences: ${req.cuisinePreferences.ifBlank { "Pakistani and International mix" }}
            - Food Preferences: ${req.foodPreferences.ifBlank { "Balanced whole foods" }}
            - Allergies (MUST STRICTLY AVOID): ${req.allergies.ifBlank { "None" }}
            - Dietary Restrictions (MUST HONOR): ${req.dietaryRestrictions.ifBlank { "Halal-friendly / balanced" }}
            - Budget Tier: ${req.budgetTier}
            - Available Ingredients to prioritize: ${req.availableIngredients.ifBlank { "Common pantry staples" }}
            - Max Cooking Time per meal: ${req.cookingTimeMinutes} minutes

            Include authentic Pakistani options (e.g., grilled chicken tikka, daal chawal with brown rice, chana chaat, omelette paratha/whole-wheat roti, palak paneer, yogurt raita) blended with international options as requested.
            Include 4 meals per day (Breakfast, Lunch, Snack, Dinner) for all 7 days, realistic ingredients, serving sizes, clear short steps, approximate nutrition, 2 alternatives per meal, and a consolidated grocery list (max 35 items).
            Ensure no crash dieting or unsafe supplements.
        """.trimIndent()

        val jsonString = runWithFallback(primaryPlanModel, fallbackPlanModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("AI Diet Planner returned an empty response.")
        }

        val root = JSONObject(jsonString)
        val title = root.optString("title", "Vitaly 7-Day Plan").take(120)
        val targetCalories = root.optInt("targetCalories", 2000).coerceIn(1200, 4500)
        val summary = root.optString("summary", "Balanced weekly meal plan.").take(600)

        val daysArray = root.optJSONArray("days") ?: JSONArray()
        val days = (0 until daysArray.length()).map { i ->
            parseMealDay(daysArray.getJSONObject(i), i + 1)
        }

        val groceryArray = root.optJSONArray("groceryItems") ?: JSONArray()
        val groceries = (0 until groceryArray.length()).map { i ->
            val obj = groceryArray.getJSONObject(i)
            GroceryItem(
                name = obj.optString("name", "").trim(),
                category = obj.optString("category", "Pantry").trim(),
                checked = false
            )
        }.filter { it.name.isNotBlank() }.take(80)

        return GeneratedMealPlanResult(
            title = title,
            targetCalories = targetCalories,
            summary = summary,
            days = days,
            groceryItems = groceries
        )
    }

    suspend fun replaceSingleMeal(
        currentMeal: MealItem,
        goal: FitnessGoal,
        cuisineStyle: String,
        budgetTier: String,
        allergies: String
    ): MealItem {
        authGuard.requireAuthenticatedToken()
        val prompt = """
            Replace this meal with a fresh, delicious alternative matching the same meal slot (${currentMeal.mealType})
            and similar target calories (~${currentMeal.calories} kcal).
            Current meal to replace: ${currentMeal.name}
            Goal: ${goal.label}
            Cuisine style: $cuisineStyle (support Pakistani & international options)
            Budget tier: $budgetTier
            Allergies to strictly avoid: ${allergies.ifBlank { "None" }}
        """.trimIndent()

        val jsonString = runWithFallback(primarySingleMealModel, fallbackSingleMealModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        if (jsonString.isBlank()) throw IllegalStateException("Empty meal replacement response.")
        return parseMealItem(JSONObject(jsonString))
    }

    suspend fun recommendExercisesForUser(
        profile: UserProfile?,
        bmiValue: Double
    ): Pair<String, List<ExerciseDefinition>> {
        authGuard.requireAuthenticatedToken()
        val verifiedIds = ExerciseLibrary.allExercises.joinToString("\n") {
            "- ${it.id}: ${it.name} (${it.difficulty}, ${it.category.label}, ${it.targetedMuscles})"
        }
        val prompt = """
            Select 4 exercises strictly by their exact ID from the verified library below for this user:
            - Age: ${profile?.age ?: 26}
            - BMI: ${"%.1f".format(bmiValue)}
            - Fitness Goal: ${profile?.fitnessGoal ?: "maintenance"}
            - Activity Level: ${profile?.activityLevel ?: "moderate"}
            Verified Library:
            $verifiedIds
        """.trimIndent()

        val jsonString = runWithFallback(primaryWorkoutModel, fallbackWorkoutModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        if (jsonString.isBlank()) throw IllegalStateException("Empty workout recommendation response.")
        val json = JSONObject(jsonString)
        val note = json.optString("coachNote", "Tailored routine from your verified Vitaly studio library.")
        val idsArray = json.optJSONArray("exerciseIds") ?: JSONArray()
        val selectedIds = (0 until idsArray.length()).map { idsArray.getString(it) }
        val matched = selectedIds.mapNotNull { id ->
            ExerciseLibrary.allExercises.find { it.id == id }
        }.distinctBy { it.id }

        val finalList = if (matched.isNotEmpty()) matched else ExerciseLibrary.allExercises.take(4)
        return note to finalList
    }

    suspend fun generateWeeklyInsight(
        profile: UserProfile?,
        logs: List<WeightLog>,
        wellness: DailyWellness?
    ): String {
        authGuard.requireAuthenticatedToken()
        val latestLogsSummary = logs.take(7).joinToString("; ") {
            "${"%.1f".format(it.weightKg)}kg (BMI ${"%.1f".format(it.bmi)})"
        }.ifBlank { "No weight check-ins logged yet" }
        val prompt = """
            Provide a warm, encouraging, 3-bullet personalized weekly wellness insight (max 140 words) for this Vitaly user:
            - Goal: ${profile?.fitnessGoal ?: "maintenance"}
            - Current Weight: ${profile?.currentWeightKg ?: 65.0} kg, Goal Weight: ${profile?.goalWeightKg ?: 63.0} kg
            - Recent Logs: $latestLogsSummary
            - Today's Wellness: ${wellness?.waterGlasses ?: 0} water glasses, ${wellness?.activeMinutes ?: 0} active minutes, workoutCompleted=${wellness?.workoutCompleted ?: false}
            Remind gently that insights support everyday wellness and are not medical advice.
        """.trimIndent()
        val reply = runWithFallback(primaryCoachModel, fallbackCoachModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        if (reply.isBlank()) throw IllegalStateException("AI Weekly Insights returned an empty response.")
        return reply.trim()
    }

    private fun parseMealDay(obj: JSONObject, fallbackNumber: Int): MealDay {
        val mealsJson = obj.optJSONArray("meals") ?: JSONArray()
        val meals = (0 until mealsJson.length()).map { i ->
            parseMealItem(mealsJson.getJSONObject(i))
        }
        return MealDay(
            dayNumber = obj.optInt("dayNumber", fallbackNumber),
            dayLabel = obj.optString("dayLabel", "Day $fallbackNumber"),
            totalCalories = obj.optInt("totalCalories", meals.sumOf { it.calories }),
            meals = meals
        )
    }

    private fun parseMealItem(obj: JSONObject): MealItem {
        val ingArr = obj.optJSONArray("ingredients") ?: JSONArray()
        val altArr = obj.optJSONArray("alternatives") ?: JSONArray()
        return MealItem(
            mealType = obj.optString("mealType", "Meal"),
            name = obj.optString("name", "Balanced Dish"),
            calories = obj.optInt("calories", 400),
            proteinGrams = obj.optInt("proteinGrams", 22),
            carbsGrams = obj.optInt("carbsGrams", 45),
            fatsGrams = obj.optInt("fatsGrams", 12),
            servingInfo = obj.optString("servingInfo", "1 serving"),
            ingredients = (0 until ingArr.length()).map { ingArr.getString(it) },
            instructions = obj.optString("instructions", "Prepare fresh and serve warm."),
            alternatives = (0 until altArr.length()).map { altArr.getString(it) }
        )
    }
}
