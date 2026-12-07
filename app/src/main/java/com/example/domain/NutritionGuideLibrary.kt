package com.example.domain

enum class NutritionGuideCategory(val label: String) {
    WEIGHT_GAIN("Weight Gain"),
    WEIGHT_LOSS("Weight Loss"),
    HEALTHY_EATING("Healthy Swaps"),
    NUTRITION_BASICS("Nutrition Basics")
}

data class NutritionTipCard(
    val title: String,
    val summary: String,
    val bulletPoints: List<String>,
    val sampleIdeas: List<String>
)

object NutritionGuideLibrary {

    val guidanceByCategory: Map<NutritionGuideCategory, List<NutritionTipCard>> = mapOf(
        NutritionGuideCategory.WEIGHT_GAIN to listOf(
            NutritionTipCard(
                title = "Gentle, Nutrient-Dense Surplus",
                summary = "Aim for a steady +250 to +400 kcal above daily maintenance rather than heavy fried foods, supporting lean mass and steady energy.",
                bulletPoints = listOf(
                    "Eat 3 balanced meals plus 1–2 calorie-rich whole-food snacks daily.",
                    "Pair extra calories with progressive bodyweight or resistance strength exercises.",
                    "Include healthy fats like olive oil, almonds, walnuts, peanut butter, and avocado."
                ),
                sampleIdeas = listOf(
                    "Banana-oat lassi or smoothie with milk, yogurt & nut butter",
                    "2 boiled or scrambled eggs with whole-wheat paratha & yogurt",
                    "Grilled chicken tikka or paneer bowl with brown rice & roasted chickpeas"
                )
            ),
            NutritionTipCard(
                title = "Protein & Recovery Timing",
                summary = "Distributing protein evenly across breakfast, lunch, and dinner helps muscles recover and build steadily.",
                bulletPoints = listOf(
                    "Target a palm-sized protein source at every main meal (chicken, fish, eggs, lentils, dairy, tofu).",
                    "Add a light evening snack such as Greek yogurt with dates or roasted nuts if hungry."
                ),
                sampleIdeas = listOf(
                    "Daal mash with chapati, cucumber salad & dahi",
                    "Cottage cheese (paneer) wrap with mint chutney"
                )
            )
        ),
        NutritionGuideCategory.WEIGHT_LOSS to listOf(
            NutritionTipCard(
                title = "Sustainable Deficit Without Crash Diets",
                summary = "Avoid extreme restriction (<1,200 kcal/day). A moderate 300–450 kcal deficit preserves energy, mood, and lean muscle.",
                bulletPoints = listOf(
                    "Fill half your plate with high-fiber non-starchy vegetables first for natural fullness.",
                    "Prioritize lean proteins and legumes (daal, chana, chicken breast, fish, eggs) to stay satisfied longer.",
                    "Drink a glass of water 15 minutes before meals and limit sugary beverages."
                ),
                sampleIdeas = listOf(
                    "Spiced chickpea (chana) chaat with tomatoes, cucumber & lemon",
                    "Grilled fish or chicken breast with sautéed greens & 1 small roti",
                    "Vegetable omelette with oats & fresh berries"
                )
            ),
            NutritionTipCard(
                title = "Daily Movement & Consistency",
                summary = "Combine balanced meals with regular daily steps and 3–4 short studio sessions per week.",
                bulletPoints = listOf(
                    "Start with low-impact exercises like wall push-ups, squats, and brisk 15-minute walks.",
                    "Track weekly trends instead of reacting to normal day-to-day water fluctuations."
                ),
                sampleIdeas = listOf(
                    "Post-dinner 15-minute walk for digestion and blood-sugar balance",
                    "Herbal or green tea after lunch instead of sweetened drinks"
                )
            )
        ),
        NutritionGuideCategory.HEALTHY_EATING to listOf(
            NutritionTipCard(
                title = "Smart Everyday Food Swaps",
                summary = "Small swaps preserve flavor and cultural favorites while boosting fiber, protein, and micronutrients.",
                bulletPoints = listOf(
                    "Swap deep-fried snacks for roasted makhana, chana, or cucumber-yogurt raita.",
                    "Choose whole-wheat chakki atta or brown rice over refined white flour when available.",
                    "Grill, bake, or air-fry proteins with turmeric, cumin, garlic, and herbs."
                ),
                sampleIdeas = listOf(
                    "Baked samosa or spiced air-fried chickpeas instead of deep-fried pakoras",
                    "Homemade mint-yogurt lassi with less sugar instead of packaged sodas",
                    "Whole-grain roti + palak paneer + fresh salad"
                )
            ),
            NutritionTipCard(
                title = "The Balanced Plate Formula",
                summary = "An easy visual guide you can apply anywhere without counting every gram.",
                bulletPoints = listOf(
                    "1/2 plate: colorful vegetables and fresh salads for fiber and vitamins.",
                    "1/4 plate: lean protein (chicken, fish, eggs, lentils, beans, tofu, dairy).",
                    "1/4 plate: whole-grain carbs (whole-wheat roti, brown rice, oats, quinoa)."
                ),
                sampleIdeas = listOf(
                    "Daal chawal paired with generous kachumber salad and yogurt",
                    "Grilled chicken bowl with roasted zucchini, peppers & brown rice"
                )
            )
        ),
        NutritionGuideCategory.NUTRITION_BASICS to listOf(
            NutritionTipCard(
                title = "Macronutrients & Hydration",
                summary = "Every body thrives on a combination of protein, complex carbohydrates, healthy fats, fiber, and steady hydration.",
                bulletPoints = listOf(
                    "Protein supports muscle tissue, immunity, and fullness.",
                    "Complex carbs (oats, legumes, whole wheat, fruit) fuel brain and workout energy.",
                    "Healthy unsaturated fats aid hormone health and vitamin absorption.",
                    "Hydration goal: roughly 7–9 glasses of water daily, adjusted for heat and exercise."
                ),
                sampleIdeas = listOf(
                    "Carry a reusable water bottle and log glasses in Daily Wellness",
                    "Aim for at least 2 servings of colorful fruits and 3 servings of vegetables daily"
                )
            ),
            NutritionTipCard(
                title = "Important Wellness Screening Note",
                summary = "General nutrition tips support everyday wellbeing and are not a substitute for personalized medical care.",
                bulletPoints = listOf(
                    "BMI is a general screening indicator, not a medical diagnosis.",
                    "Children, teenagers under 20, pregnant individuals, and anyone managing a medical condition should consult a qualified healthcare professional or registered dietitian."
                ),
                sampleIdeas = listOf(
                    "Create a free Vitaly account anytime if you want AI-personalized 7-day plans tailored to allergies and goals."
                )
            )
        )
    )
}
