package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Idle : UiState<Nothing>
    data object Loading : UiState<Nothing>
    data class Streaming<T>(val data: T) : UiState<T>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class UnitSystem(val wireValue: String, val label: String) {
    METRIC("metric", "kg / cm"),
    IMPERIAL("imperial", "lbs / ft");

    companion object {
        fun fromWire(value: String?): UnitSystem =
            entries.firstOrNull { it.wireValue == value } ?: METRIC
    }
}

enum class GenderOption(val wireValue: String, val label: String) {
    FEMALE("female", "Female"),
    MALE("male", "Male"),
    NON_BINARY("non_binary", "Non-binary"),
    PREFER_NOT_TO_SAY("prefer_not_to_say", "Skip");

    companion object {
        fun fromWire(value: String?): GenderOption =
            entries.firstOrNull { it.wireValue == value } ?: PREFER_NOT_TO_SAY
    }
}

enum class FitnessGoal(val wireValue: String, val label: String, val subtitle: String) {
    WEIGHT_LOSS("weight_loss", "Sustainable Loss", "Gentle calorie deficit & lean tone"),
    WEIGHT_GAIN("weight_gain", "Healthy Gain", "Nutritious surplus & strength"),
    MAINTENANCE("maintenance", "Maintain Balance", "Steady energy & daily vitality");

    companion object {
        fun fromWire(value: String?): FitnessGoal =
            entries.firstOrNull { it.wireValue == value } ?: MAINTENANCE
    }
}

enum class ActivityLevel(val wireValue: String, val label: String, val multiplier: Double) {
    SEDENTARY("sedentary", "Sedentary", 1.2),
    LIGHT("light", "Light (1-2x/wk)", 1.375),
    MODERATE("moderate", "Moderate (3-4x/wk)", 1.55),
    ACTIVE("active", "Active (5-6x/wk)", 1.725),
    ATHLETE("athlete", "Daily Training", 1.9);

    companion object {
        fun fromWire(value: String?): ActivityLevel =
            entries.firstOrNull { it.wireValue == value } ?: MODERATE
    }
}

enum class TrainerAvatar(val wireValue: String, val label: String) {
    FEMALE("female", "Vitaly Coach"),
    MALE("male", "Vitaly Coach");

    companion object {
        fun fromWire(value: String?): TrainerAvatar =
            entries.firstOrNull { it.wireValue == value } ?: MALE
    }
}

enum class BmiCategory(val wireValue: String, val label: String, val rangeText: String) {
    UNDERWEIGHT("underweight", "Underweight", "Below 18.5"),
    HEALTHY("healthy", "Healthy Range", "18.5 – 24.9"),
    OVERWEIGHT("overweight", "Overweight", "25.0 – 29.9"),
    OBESITY("obesity", "Obesity Range", "30.0 or above"),
    YOUTH_SCREENING("youth_screening", "Youth Screening", "Age < 20 Percentile");

    companion object {
        fun fromWire(value: String?): BmiCategory =
            entries.firstOrNull { it.wireValue == value } ?: HEALTHY
    }
}

data class BmiResult(
    val bmi: Double,
    val category: BmiCategory,
    val isYouth: Boolean,
    val healthyWeightMinKg: Double,
    val healthyWeightMaxKg: Double,
    val explanation: String,
    val nextStep: String,
    val screeningDisclaimer: String
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Friend",
    val email: String? = null,
    val age: Long = 26L,
    val gender: String = GenderOption.PREFER_NOT_TO_SAY.wireValue,
    val heightCm: Double = 170.0,
    val currentWeightKg: Double = 65.0,
    val startingWeightKg: Double = 65.0,
    val goalWeightKg: Double = 63.0,
    val unitSystem: String = UnitSystem.METRIC.wireValue,
    val activityLevel: String = ActivityLevel.MODERATE.wireValue,
    val fitnessGoal: String = FitnessGoal.MAINTENANCE.wireValue,
    val trainerAvatar: String = TrainerAvatar.MALE.wireValue,
    val dietPreferences: String? = null,
    val allergies: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "userId" to uid,
            "displayName" to displayName.trim().ifBlank { "Friend" }.take(60),
            "email" to email?.take(120),
            "age" to age.coerceIn(5L, 120L),
            "gender" to GenderOption.fromWire(gender).wireValue,
            "heightCm" to heightCm.coerceIn(50.0, 260.0),
            "currentWeightKg" to currentWeightKg.coerceIn(15.0, 350.0),
            "startingWeightKg" to startingWeightKg.coerceIn(15.0, 350.0),
            "goalWeightKg" to goalWeightKg.coerceIn(15.0, 350.0),
            "unitSystem" to UnitSystem.fromWire(unitSystem).wireValue,
            "activityLevel" to ActivityLevel.fromWire(activityLevel).wireValue,
            "fitnessGoal" to FitnessGoal.fromWire(fitnessGoal).wireValue,
            "trainerAvatar" to TrainerAvatar.fromWire(trainerAvatar).wireValue,
            "dietPreferences" to dietPreferences?.trim()?.takeIf { it.isNotEmpty() }?.take(300),
            "allergies" to allergies?.trim()?.takeIf { it.isNotEmpty() }?.take(300),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }
}

@Keep
@IgnoreExtraProperties
data class WeightLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val weightKg: Double = 65.0,
    val heightCm: Double = 170.0,
    val bmi: Double = 22.5,
    val category: String = BmiCategory.HEALTHY.wireValue,
    val note: String? = null,
    @ServerTimestamp val recordedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DailyWellness(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val waterGlasses: Long = 0L,
    val waterGoalGlasses: Long = 8L,
    val activeMinutes: Long = 0L,
    val workoutCompleted: Boolean = false,
    val completedHabitIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class MealItem(
    val mealType: String = "Breakfast",
    val name: String = "",
    val calories: Int = 450,
    val proteinGrams: Int = 25,
    val carbsGrams: Int = 45,
    val fatsGrams: Int = 14,
    val servingInfo: String = "1 serving",
    val ingredients: List<String> = emptyList(),
    val instructions: String = "",
    val alternatives: List<String> = emptyList()
) {
    fun toMap(): Map<String, Any> = mapOf(
        "mealType" to mealType,
        "name" to name,
        "calories" to calories,
        "proteinGrams" to proteinGrams,
        "carbsGrams" to carbsGrams,
        "fatsGrams" to fatsGrams,
        "servingInfo" to servingInfo,
        "ingredients" to ingredients,
        "instructions" to instructions,
        "alternatives" to alternatives
    )

    companion object {
        fun fromMap(map: Map<*, *>): MealItem = MealItem(
            mealType = map["mealType"] as? String ?: "Meal",
            name = map["name"] as? String ?: "",
            calories = (map["calories"] as? Number)?.toInt() ?: 0,
            proteinGrams = (map["proteinGrams"] as? Number)?.toInt() ?: 0,
            carbsGrams = (map["carbsGrams"] as? Number)?.toInt() ?: 0,
            fatsGrams = (map["fatsGrams"] as? Number)?.toInt() ?: 0,
            servingInfo = map["servingInfo"] as? String ?: "1 serving",
            ingredients = (map["ingredients"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
            instructions = map["instructions"] as? String ?: "",
            alternatives = (map["alternatives"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
        )
    }
}

data class MealDay(
    val dayNumber: Int = 1,
    val dayLabel: String = "Day 1",
    val totalCalories: Int = 2000,
    val meals: List<MealItem> = emptyList()
) {
    fun toMap(): Map<String, Any> = mapOf(
        "dayNumber" to dayNumber,
        "dayLabel" to dayLabel,
        "totalCalories" to totalCalories,
        "meals" to meals.map { it.toMap() }
    )

    companion object {
        fun fromMap(map: Map<*, *>): MealDay = MealDay(
            dayNumber = (map["dayNumber"] as? Number)?.toInt() ?: 1,
            dayLabel = map["dayLabel"] as? String ?: "Day 1",
            totalCalories = (map["totalCalories"] as? Number)?.toInt() ?: 0,
            meals = (map["meals"] as? List<*>)?.mapNotNull { entry ->
                (entry as? Map<*, *>)?.let { MealItem.fromMap(it) }
            } ?: emptyList()
        )
    }
}

data class GroceryItem(
    val name: String = "",
    val category: String = "Pantry",
    val checked: Boolean = false
) {
    fun toMap(): Map<String, Any> = mapOf(
        "name" to name,
        "category" to category,
        "checked" to checked
    )

    companion object {
        fun fromMap(map: Map<*, *>): GroceryItem = GroceryItem(
            name = map["name"] as? String ?: "",
            category = map["category"] as? String ?: "Pantry",
            checked = map["checked"] as? Boolean ?: false
        )
    }
}

@Keep
@IgnoreExtraProperties
data class MealPlanDocument(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val goalType: String = FitnessGoal.MAINTENANCE.wireValue,
    val cuisineStyle: String = "Pakistani & International",
    val budgetTier: String = "moderate",
    val targetCalories: Long = 2000L,
    val summary: String = "",
    val days: List<Map<String, Any>> = emptyList(),
    val groceryItems: List<Map<String, Any>> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedDays(): List<MealDay> = days.map { MealDay.fromMap(it) }
    fun parsedGrocery(): List<GroceryItem> = groceryItems.map { GroceryItem.fromMap(it) }
}

@Keep
@IgnoreExtraProperties
data class CoachMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sender: String = "user",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class ExerciseCategory(val label: String) {
    ALL("All"),
    STRENGTH("Strength"),
    CORE("Core"),
    CARDIO("Cardio"),
    MOBILITY("Mobility")
}

enum class ExerciseAnimationType {
    SQUATS,
    PUSH_UPS,
    WALL_PUSH_UPS,
    LUNGES,
    PLANKS,
    GLUTE_BRIDGES,
    STRETCHING,
    JUMPING_JACKS,
    ARM_RAISES,
    HIGH_KNEES
}

data class ExerciseDefinition(
    val id: String,
    val name: String,
    val category: ExerciseCategory,
    val difficulty: String,
    val targetedMuscles: String,
    val correctPosture: String,
    val steps: List<String>,
    val setsReps: String,
    val restSeconds: Int,
    val commonMistakes: List<String>,
    val safetyInstructions: String,
    val animationType: ExerciseAnimationType,
    val recommendedGoals: List<FitnessGoal>
)

data class WellnessHabit(
    val id: String,
    val title: String,
    val subtitle: String
)
