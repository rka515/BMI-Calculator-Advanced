package com.example.domain

import com.example.model.ExerciseAnimationType
import com.example.model.ExerciseCategory
import com.example.model.ExerciseDefinition
import com.example.model.FitnessGoal
import com.example.model.WellnessHabit

object ExerciseLibrary {

    val allExercises: List<ExerciseDefinition> = listOf(
        ExerciseDefinition(
            id = "squats",
            name = "Bodyweight Squats",
            category = ExerciseCategory.STRENGTH,
            difficulty = "Beginner",
            targetedMuscles = "Quadriceps, Glutes, Hamstrings, Core",
            correctPosture = "Stand with feet shoulder-width apart, chest lifted, spine neutral, and knees tracking over your toes.",
            steps = listOf(
                "Stand tall with feet slightly wider than hip-width and arms extended forward for balance.",
                "Push your hips back and bend both knees as if sitting into an invisible chair.",
                "Lower until thighs are parallel to the floor (or comfortable depth) while keeping heels flat.",
                "Press through your mid-foot and heels to stand tall and squeeze your glutes at the top."
            ),
            setsReps = "3 sets × 12–15 reps",
            restSeconds = 45,
            commonMistakes = listOf(
                "Allowing knees to collapse inward toward each other.",
                "Lifting heels off the floor or rounding the lower back."
            ),
            safetyInstructions = "Keep movements controlled; stop before any knee or lower-back pain. Hold a sturdy chair if balance is unsteady.",
            animationType = ExerciseAnimationType.SQUATS,
            recommendedGoals = listOf(FitnessGoal.WEIGHT_GAIN, FitnessGoal.WEIGHT_LOSS, FitnessGoal.MAINTENANCE)
        ),
        ExerciseDefinition(
            id = "push_ups",
            name = "Classic Push-Ups",
            category = ExerciseCategory.STRENGTH,
            difficulty = "Intermediate",
            targetedMuscles = "Chest, Shoulders, Triceps, Deep Core",
            correctPosture = "Form a straight diagonal line from head to heels with wrists stacked under shoulders and core braced.",
            steps = listOf(
                "Place palms slightly wider than shoulder-width on a non-slip mat.",
                "Engage your glutes and abdominals so your hips stay level—not sagging or piked.",
                "Bend elbows at a 45-degree angle to lower your chest smoothly toward the floor.",
                "Press evenly through both palms to return to the high plank position."
            ),
            setsReps = "3 sets × 8–12 reps",
            restSeconds = 60,
            commonMistakes = listOf(
                "Letting hips sag toward the mat.",
                "Flaring elbows out to 90 degrees or dropping the head."
            ),
            safetyInstructions = "If wrists feel strained or form breaks, switch to Wall Push-Ups or drop knees gently onto a padded mat.",
            animationType = ExerciseAnimationType.PUSH_UPS,
            recommendedGoals = listOf(FitnessGoal.WEIGHT_GAIN, FitnessGoal.MAINTENANCE)
        ),
        ExerciseDefinition(
            id = "wall_push_ups",
            name = "Wall Push-Ups",
            category = ExerciseCategory.STRENGTH,
            difficulty = "Gentle / Beginner",
            targetedMuscles = "Chest, Front Shoulders, Triceps, Upper Back",
            correctPosture = "Stand an arm's length from a sturdy wall with feet hip-width apart and body straight from head to heels.",
            steps = listOf(
                "Place both hands flat on the wall at shoulder height and slightly wider than shoulders.",
                "Brace your core and keep your heels anchored on the floor.",
                "Slowly bend your elbows to bring your chest close to the wall over 2 seconds.",
                "Push smoothly back to straight arms without locking your elbows."
            ),
            setsReps = "3 sets × 12–15 reps",
            restSeconds = 30,
            commonMistakes = listOf(
                "Standing too close to the wall, reducing range of motion.",
                "Arching the lower back instead of keeping the torso straight."
            ),
            safetyInstructions = "Ideal low-impact upper-body starter. Ensure the floor is non-slip and move feet closer to reduce resistance.",
            animationType = ExerciseAnimationType.WALL_PUSH_UPS,
            recommendedGoals = listOf(FitnessGoal.WEIGHT_LOSS, FitnessGoal.MAINTENANCE)
        ),
        ExerciseDefinition(
            id = "lunges",
            name = "Forward Lunges",
            category = ExerciseCategory.STRENGTH,
            difficulty = "Beginner–Intermediate",
            targetedMuscles = "Glutes, Quadriceps, Hamstrings, Calves",
            correctPosture = "Keep torso upright, shoulders relaxed, and both knees bent near 90 degrees at the bottom of the stride.",
            steps = listOf(
                "Stand tall with feet hip-width apart and hands on hips or by your sides.",
                "Step one foot forward comfortably and lower your hips straight down.",
                "Keep the front knee aligned over the ankle while the back knee hovers above the floor.",
                "Drive firmly through the front heel to step back to the starting stance."
            ),
            setsReps = "3 sets × 10 reps per leg",
            restSeconds = 45,
            commonMistakes = listOf(
                "Stepping on a tightrope (feet too narrow laterally), causing wobble.",
                "Leaning the torso far forward over the front knee."
            ),
            safetyInstructions = "Shorten the stride or hold a wall for stability if knees feel sensitive.",
            animationType = ExerciseAnimationType.LUNGES,
            recommendedGoals = listOf(FitnessGoal.WEIGHT_GAIN, FitnessGoal.WEIGHT_LOSS, FitnessGoal.MAINTENANCE)
        ),
        ExerciseDefinition(
            id = "planks",
            name = "Forearm Plank Hold",
            category = ExerciseCategory.CORE,
            difficulty = "Beginner–Intermediate",
            targetedMuscles = "Transverse Abdominis, Obliques, Lower Back, Shoulders",
            correctPosture = "Elbows directly beneath shoulders, forearms parallel, gaze down at hands, and spine completely neutral.",
            steps = listOf(
                "Rest on your forearms and toes with legs extended straight behind you.",
                "Gently tuck your pelvis and tighten your core as if preparing for a light tap.",
                "Breathe steadily through your nose while keeping your neck long.",
                "Hold cleanly without letting your lower back dip."
            ),
            setsReps = "3 sets × 25–45 sec hold",
            restSeconds = 40,
            commonMistakes = listOf(
                "Holding your breath or hiking your hips high into the air.",
                "Shrugging shoulders up toward the ears."
            ),
            safetyInstructions = "End the set as soon as your lower back begins to sag; build duration gradually by 5 seconds each week.",
            animationType = ExerciseAnimationType.PLANKS,
            recommendedGoals = listOf(FitnessGoal.WEIGHT_LOSS, FitnessGoal.WEIGHT_GAIN, FitnessGoal.MAINTENANCE)
        ),
        ExerciseDefinition(
            id = "glute_bridges",
            name = "Glute Bridges",
            category = ExerciseCategory.CORE,
            difficulty = "Beginner",
            targetedMuscles = "Gluteus Maximus, Hamstrings, Lower Back Stabilizers",
            correctPosture = "Lie on your back with knees bent, feet flat hip-width apart, and lift hips until shoulders, hips, and knees align.",
            steps = listOf(
                "Lie flat on your back with arms resting beside your hips, palms down.",
                "Place feet hip-width apart about a foot from your glutes.",
                "Exhale and press through your heels to lift your hips smoothly upward.",
                "Pause for 2 seconds squeezing your glutes at the top, then lower slowly."
            ),
            setsReps = "3 sets × 15 reps",
            restSeconds = 30,
            commonMistakes = listOf(
                "Over-arching the lower back at the top instead of engaging glutes.",
                "Pushing through toes rather than heels."
            ),
            safetyInstructions = "Keep your neck relaxed on the mat and avoid turning your head side-to-side during lifts.",
            animationType = ExerciseAnimationType.GLUTE_BRIDGES,
            recommendedGoals = listOf(FitnessGoal.WEIGHT_GAIN, FitnessGoal.WEIGHT_LOSS, FitnessGoal.MAINTENANCE)
        ),
        ExerciseDefinition(
            id = "stretching",
            name = "Side Reach & Spine Stretch",
            category = ExerciseCategory.MOBILITY,
            difficulty = "All Levels",
            targetedMuscles = "Obliques, Lats, Shoulders, Thoracic Spine",
            correctPosture = "Stand tall with feet planted evenly, lengthen upward through the crown of your head before bending laterally.",
            steps = listOf(
                "Stand with feet slightly wider than hip-width for a grounded base.",
                "Inhale and sweep your right arm overhead toward the left side.",
                "Keep both hips facing forward and breathe deeply into your ribcage.",
                "Return smoothly to center and repeat gently on the opposite side."
            ),
            setsReps = "2 sets × 6 slow reaches per side",
            restSeconds = 20,
            commonMistakes = listOf(
                "Collapsing the chest forward instead of staying open sideways.",
                "Bouncing forcefully at the end of the stretch."
            ),
            safetyInstructions = "Move smoothly into gentle tension—never force a stretch to the point of sharp pain.",
            animationType = ExerciseAnimationType.STRETCHING,
            recommendedGoals = listOf(FitnessGoal.WEIGHT_LOSS, FitnessGoal.WEIGHT_GAIN, FitnessGoal.MAINTENANCE)
        ),
        ExerciseDefinition(
            id = "jumping_jacks",
            name = "Cardio Jumping Jacks",
            category = ExerciseCategory.CARDIO,
            difficulty = "Beginner–Intermediate",
            targetedMuscles = "Full Body Cardio, Calves, Shoulders, Hip Abductors",
            correctPosture = "Land softly on the balls of your feet with relaxed knees and sweep arms smoothly overhead.",
            steps = listOf(
                "Start standing tall with feet together and arms resting at your sides.",
                "Lightly jump your feet wider than hip-width while sweeping arms overhead.",
                "Keep your core lightly braced and shoulders away from your ears.",
                "Hop smoothly back to the start position in an even rhythm."
            ),
            setsReps = "3 sets × 30–45 seconds",
            restSeconds = 30,
            commonMistakes = listOf(
                "Landing with locked, stiff knees.",
                "Hunching shoulders during the overhead reach."
            ),
            safetyInstructions = "For a zero-impact version, step one foot out at a time while raising both arms overhead.",
            animationType = ExerciseAnimationType.JUMPING_JACKS,
            recommendedGoals = listOf(FitnessGoal.WEIGHT_LOSS, FitnessGoal.MAINTENANCE)
        ),
        ExerciseDefinition(
            id = "arm_raises",
            name = "Beginner Arm & Shoulder Raises",
            category = ExerciseCategory.STRENGTH,
            difficulty = "Beginner",
            targetedMuscles = "Deltoids, Upper Back, Posture Stabilizers",
            correctPosture = "Stand tall with ribs stacked over hips, soft knees, and raise arms smoothly to shoulder height.",
            steps = listOf(
                "Stand with feet hip-width apart and arms relaxed at your sides.",
                "Exhale and raise both arms out to the sides until level with your shoulders.",
                "Pause briefly with thumbs pointing slightly upward.",
                "Lower slowly over 2–3 seconds with full muscular control."
            ),
            setsReps = "3 sets × 12–15 reps",
            restSeconds = 30,
            commonMistakes = listOf(
                "Swinging the torso for momentum.",
                "Raising arms higher than shoulder height while shrugging."
            ),
            safetyInstructions = "Great beginner strength exercise; perform without weights first or hold light water bottles once comfortable.",
            animationType = ExerciseAnimationType.ARM_RAISES,
            recommendedGoals = listOf(FitnessGoal.WEIGHT_GAIN, FitnessGoal.MAINTENANCE)
        ),
        ExerciseDefinition(
            id = "high_knees",
            name = "Rhythmic High Knees",
            category = ExerciseCategory.CARDIO,
            difficulty = "Beginner–Intermediate",
            targetedMuscles = "Hip Flexors, Core, Quads, Cardiovascular Endurance",
            correctPosture = "Stay tall through your torso without leaning backward as each knee drives up toward hip height.",
            steps = listOf(
                "Stand tall with elbows bent at 90 degrees near your sides.",
                "Drive one knee up toward waist level while pumping the opposite arm.",
                "Alternate legs smoothly at a steady pace you can breathe through.",
                "Maintain light, quiet footfalls throughout the interval."
            ),
            setsReps = "3 sets × 30 seconds",
            restSeconds = 35,
            commonMistakes = listOf(
                "Leaning backward to lift the knees higher.",
                "Holding breath during faster intervals."
            ),
            safetyInstructions = "March at a brisk pace without jumping if you prefer low-impact cardio.",
            animationType = ExerciseAnimationType.HIGH_KNEES,
            recommendedGoals = listOf(FitnessGoal.WEIGHT_LOSS, FitnessGoal.MAINTENANCE)
        )
    )

    val defaultHabits: List<WellnessHabit> = listOf(
        WellnessHabit("hydration", "Morning Hydration", "Start with 1–2 glasses of water"),
        WellnessHabit("steps", "15-Min Walk", "Light outdoor or indoor movement"),
        WellnessHabit("protein", "Balanced Protein", "Include protein in main meals"),
        WellnessHabit("stretch", "Posture Stretch", "2 minutes of neck & back release"),
        WellnessHabit("sleep", "Wind-Down Routine", "Screen-free rest before bedtime")
    )
}
