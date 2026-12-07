package com.example.domain

import com.example.model.BmiCategory
import com.example.model.BmiResult
import kotlin.math.roundToInt

object BmiCalculator {

    fun calculate(
        weightKg: Double,
        heightCm: Double,
        ageYears: Int,
        isPregnantContext: Boolean = false
    ): BmiResult {
        val safeWeight = weightKg.coerceIn(15.0, 350.0)
        val safeHeightCm = heightCm.coerceIn(50.0, 260.0)
        val heightMeters = safeHeightCm / 100.0
        val rawBmi = safeWeight / (heightMeters * heightMeters)
        val roundedBmi = (rawBmi * 10.0).roundToInt() / 10.0

        val minHealthyKg = ((18.5 * heightMeters * heightMeters) * 10.0).roundToInt() / 10.0
        val maxHealthyKg = ((24.9 * heightMeters * heightMeters) * 10.0).roundToInt() / 10.0

        val isYouth = ageYears < 20
        val category = when {
            isYouth -> BmiCategory.YOUTH_SCREENING
            roundedBmi < 18.5 -> BmiCategory.UNDERWEIGHT
            roundedBmi < 25.0 -> BmiCategory.HEALTHY
            roundedBmi < 30.0 -> BmiCategory.OVERWEIGHT
            else -> BmiCategory.OBESITY
        }

        val explanation = when (category) {
            BmiCategory.YOUTH_SCREENING ->
                "For children and teens under 20, BMI is evaluated using age- and sex-specific growth percentiles rather than adult cutoffs."
            BmiCategory.UNDERWEIGHT ->
                "Your BMI is below 18.5. Prioritizing nutrient-dense meals and progressive strength training can support healthy weight and energy."
            BmiCategory.HEALTHY ->
                "Your BMI sits within the 18.5–24.9 adult healthy range. Keep supporting your vitality with balanced meals, hydration, and regular movement."
            BmiCategory.OVERWEIGHT ->
                "Your BMI is in the 25.0–29.9 range. Steady daily movement and balanced portions can help shift body composition sustainably."
            BmiCategory.OBESITY ->
                "Your BMI is 30.0 or above. Gentle, low-impact movement, whole-food nutrition, and guidance from a healthcare professional can support safe progress."
        }

        val nextStep = when (category) {
            BmiCategory.YOUTH_SCREENING ->
                "Review growth-chart percentiles with a pediatrician or qualified healthcare provider, and focus on playful activity and balanced family meals."
            BmiCategory.UNDERWEIGHT ->
                "Explore the Healthy Weight Gain meal plan and beginner strength moves in the Exercise Studio."
            BmiCategory.HEALTHY ->
                "Log your reading to track trends, maintain 3–4 weekly workouts, and explore the Balanced Maintenance diet plan."
            BmiCategory.OVERWEIGHT ->
                "Try a gentle Sustainable Weight Loss 7-day plan and start with low-impact exercises like squats, lunges, and wall push-ups."
            BmiCategory.OBESITY ->
                "Begin with joint-friendly movements like wall push-ups, glute bridges, and stretching, and ask AI Coach for a gradual nutrition routine."
        }

        val disclaimer = buildString {
            append("BMI is a general screening measure, not a medical diagnosis—it does not directly measure body fat or muscle mass.")
            if (isYouth || isPregnantContext) {
                append(" Adult BMI categories do not apply to children, teenagers, or during pregnancy.")
            } else {
                append(" Adult classifications do not apply to children, teenagers, or pregnancy.")
            }
        }

        return BmiResult(
            bmi = roundedBmi,
            category = category,
            isYouth = isYouth,
            healthyWeightMinKg = minHealthyKg,
            healthyWeightMaxKg = maxHealthyKg,
            explanation = explanation,
            nextStep = nextStep,
            screeningDisclaimer = disclaimer
        )
    }

    fun lbsToKg(lbs: Double): Double = lbs * 0.45359237
    fun kgToLbs(kg: Double): Double = kg / 0.45359237
    fun feetInchesToCm(feet: Int, inches: Double): Double = ((feet * 12.0) + inches) * 2.54
    fun cmToFeetInches(cm: Double): Pair<Int, Int> {
        val totalInches = (cm / 2.54).roundToInt()
        return (totalInches / 12) to (totalInches % 12)
    }
}
