package com.example.data

import android.content.Context
import com.example.R
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.model.BmiCategory
import com.example.model.CoachMessage
import com.example.model.DailyWellness
import com.example.model.FitnessGoal
import com.example.model.GroceryItem
import com.example.model.MealDay
import com.example.model.MealPlanDocument
import com.example.model.UserProfile
import com.example.model.WeightLog
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

open class VitalyRepository(
    private val dbProvider: () -> FirebaseFirestore,
    private val authProvider: () -> FirebaseAuth = { Firebase.auth }
) {
    constructor(db: FirebaseFirestore, auth: FirebaseAuth = Firebase.auth) : this(
        dbProvider = { db },
        authProvider = { auth }
    )

    constructor(context: Context) : this(
        dbProvider = {
            FirebaseFirestore.getInstance(
                context.applicationContext.getString(R.string.firestore_database_id)
            )
        }
    )

    private val db: FirebaseFirestore get() = dbProvider()
    private val auth: FirebaseAuth get() = authProvider()

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Vitaly data.")
    }

    fun todayDateKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun <T> Flow<T>.logFirestoreErrors(
        uid: String,
        operationType: OperationType,
        path: String
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }

    open fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user profile observation." }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .logFirestoreErrors(uid, OperationType.GET, path)
        )
    }

    open fun observeWeightLogs(userId: String): Flow<List<WeightLog>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user weight log observation." }
        val path = "users/$uid/weight_logs"
        emitAll(
            db.collection("users").document(uid).collection("weight_logs")
                .orderBy("recordedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        WeightLog::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    open fun observeDailyWellness(userId: String, dateKey: String = todayDateKey()): Flow<DailyWellness?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user daily wellness observation." }
        val path = "users/$uid/daily_wellness/$dateKey"
        emitAll(
            db.collection("users").document(uid)
                .collection("daily_wellness").document(dateKey)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            DailyWellness::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .logFirestoreErrors(uid, OperationType.GET, path)
        )
    }

    open fun observeMealPlans(userId: String): Flow<List<MealPlanDocument>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user meal plan observation." }
        val path = "users/$uid/meal_plans"
        emitAll(
            db.collection("users").document(uid).collection("meal_plans")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        MealPlanDocument::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    open fun observeCoachMessages(userId: String): Flow<List<CoachMessage>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user coach message observation." }
        val path = "users/$uid/coach_messages"
        emitAll(
            db.collection("users").document(uid).collection("coach_messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CoachMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    open suspend fun ensureUserProfile(
        displayName: String,
        email: String?
    ): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                val initialProfile = UserProfile(
                    userId = uid,
                    displayName = displayName.ifBlank { "Friend" }.take(60),
                    email = email?.take(120)
                )
                docRef.set(initialProfile.toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    open suspend fun updateProfileFields(fields: Map<String, Any?>): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val payload = buildMap<String, Any> {
                fields.forEach { (key, value) ->
                    if (value != null) put(key, value)
                }
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    open suspend fun logBmiWeightEntry(
        weightKg: Double,
        heightCm: Double,
        bmi: Double,
        category: BmiCategory,
        note: String?,
        isFirstEntry: Boolean
    ): Result<Unit> {
        var docPath = "users/unknown/weight_logs"
        return try {
            val uid = requireUserId()
            val safeWeight = weightKg.coerceIn(15.0, 350.0)
            val safeHeight = heightCm.coerceIn(50.0, 260.0)
            val safeBmi = bmi.coerceIn(5.0, 100.0)
            val docRef = db.collection("users").document(uid).collection("weight_logs").document()
            docPath = docRef.path
            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "weightKg" to safeWeight,
                "heightCm" to safeHeight,
                "bmi" to safeBmi,
                "category" to category.wireValue,
                "note" to note?.trim()?.takeIf { it.isNotEmpty() }?.take(200),
                "recordedAt" to FieldValue.serverTimestamp(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            docRef.set(payload).await()

            val profileUpdates = mutableMapOf<String, Any>(
                "currentWeightKg" to safeWeight,
                "heightCm" to safeHeight,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isFirstEntry) {
                profileUpdates["startingWeightKg"] = safeWeight
            }
            db.collection("users").document(uid).update(profileUpdates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    open suspend fun deleteWeightLog(logId: String): Result<Unit> {
        var docPath = "users/unknown/weight_logs/$logId"
        return try {
            val uid = requireUserId()
            require(logId.isNotBlank()) { "Log ID must not be blank." }
            val docRef = db.collection("users").document(uid).collection("weight_logs").document(logId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    open suspend fun upsertDailyWellness(
        dateKey: String,
        waterGlasses: Int,
        waterGoalGlasses: Int,
        activeMinutes: Int,
        workoutCompleted: Boolean,
        completedHabitIds: List<String>
    ): Result<Unit> {
        var docPath = "users/unknown/daily_wellness/$dateKey"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("daily_wellness").document(dateKey)
            docPath = docRef.path
            val existing = docRef.get().await()
            val safeHabits = completedHabitIds.distinct().take(10)
            if (!existing.exists()) {
                val createPayload = mapOf(
                    "userId" to uid,
                    "dateKey" to dateKey,
                    "waterGlasses" to waterGlasses.coerceIn(0, 30).toLong(),
                    "waterGoalGlasses" to waterGoalGlasses.coerceIn(1, 20).toLong(),
                    "activeMinutes" to activeMinutes.coerceIn(0, 600).toLong(),
                    "workoutCompleted" to workoutCompleted,
                    "completedHabitIds" to safeHabits,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createPayload).await()
            } else {
                val updatePayload = mapOf(
                    "waterGlasses" to waterGlasses.coerceIn(0, 30).toLong(),
                    "waterGoalGlasses" to waterGoalGlasses.coerceIn(1, 20).toLong(),
                    "activeMinutes" to activeMinutes.coerceIn(0, 600).toLong(),
                    "workoutCompleted" to workoutCompleted,
                    "completedHabitIds" to safeHabits,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    open suspend fun saveMealPlan(
        title: String,
        goal: FitnessGoal,
        cuisineStyle: String,
        budgetTier: String,
        targetCalories: Int,
        summary: String,
        days: List<MealDay>,
        groceryItems: List<GroceryItem>
    ): Result<String> {
        var docPath = "users/unknown/meal_plans"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("meal_plans").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "title" to title.trim().ifBlank { "Vitaly 7-Day Plan" }.take(120),
                "goalType" to goal.wireValue,
                "cuisineStyle" to cuisineStyle.trim().ifBlank { "Pakistani & International" }.take(80),
                "budgetTier" to budgetTier.lowercase().takeIf { it in setOf("budget", "moderate", "flexible") }.orEmpty().ifBlank { "moderate" },
                "targetCalories" to targetCalories.coerceIn(1000, 5000).toLong(),
                "summary" to summary.trim().ifBlank { "Balanced 7-day nutrition plan." }.take(600),
                "days" to days.take(7).map { it.toMap() },
                "groceryItems" to groceryItems.take(80).map { it.toMap() },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    open suspend fun updateMealPlan(
        planId: String,
        days: List<MealDay>,
        groceryItems: List<GroceryItem>
    ): Result<Unit> {
        var docPath = "users/unknown/meal_plans/$planId"
        return try {
            val uid = requireUserId()
            require(planId.isNotBlank()) { "Meal plan ID must not be blank." }
            val docRef = db.collection("users").document(uid).collection("meal_plans").document(planId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "days" to days.take(7).map { it.toMap() },
                    "groceryItems" to groceryItems.take(80).map { it.toMap() },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    open suspend fun deleteMealPlan(planId: String): Result<Unit> {
        var docPath = "users/unknown/meal_plans/$planId"
        return try {
            val uid = requireUserId()
            require(planId.isNotBlank()) { "Meal plan ID must not be blank." }
            val docRef = db.collection("users").document(uid).collection("meal_plans").document(planId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    open suspend fun addCoachMessage(sender: String, text: String): Result<Unit> {
        var docPath = "users/unknown/coach_messages"
        return try {
            val uid = requireUserId()
            val safeSender = if (sender == "user") "user" else "assistant"
            val safeText = text.trim().take(8000)
            require(safeText.isNotEmpty()) { "Message cannot be empty." }
            val docRef = db.collection("users").document(uid).collection("coach_messages").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "sender" to safeSender,
                    "text" to safeText,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    open suspend fun clearCoachMessages(messageIds: List<String>): Result<Unit> {
        var docPath = "users/unknown/coach_messages"
        return try {
            val uid = requireUserId()
            val batch = db.batch()
            val colRef = db.collection("users").document(uid).collection("coach_messages")
            docPath = colRef.path
            messageIds.filter { it.isNotBlank() }.forEach { id ->
                batch.delete(colRef.document(id))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    open suspend fun importGuestData(
        weightRecords: List<GuestWeightRecord>,
        wellnessRecords: List<GuestWellnessRecord>,
        guestPrefs: GuestPreferences
    ): Result<Pair<Set<String>, Set<String>>> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            val userDoc = db.collection("users").document(uid)
            docPath = userDoc.path
            val importedLogIds = mutableSetOf<String>()
            val importedDateKeys = mutableSetOf<String>()

            // Deduplicate weight logs using deterministic clientRecordId as Firestore document ID
            for (rec in weightRecords) {
                val safeId = rec.clientRecordId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128)
                if (safeId.isBlank()) continue
                val logRef = userDoc.collection("weight_logs").document(safeId)
                docPath = logRef.path
                val existing = logRef.get().await()
                if (!existing.exists()) {
                    val payload = buildMap<String, Any> {
                        put("userId", uid)
                        put("weightKg", rec.weightKg.coerceIn(15.0, 350.0))
                        put("heightCm", rec.heightCm.coerceIn(50.0, 260.0))
                        put("bmi", rec.bmi.coerceIn(5.0, 100.0))
                        put("category", rec.category)
                        rec.note?.trim()?.takeIf { it.isNotEmpty() }?.take(200)?.let { put("note", it) }
                        put("recordedAt", FieldValue.serverTimestamp())
                        put("createdAt", FieldValue.serverTimestamp())
                        put("updatedAt", FieldValue.serverTimestamp())
                    }
                    logRef.set(payload).await()
                }
                importedLogIds += rec.clientRecordId
            }

            // Merge daily wellness records non-destructively (max values + habit union)
            for (w in wellnessRecords) {
                if (!Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$").matches(w.dateKey)) continue
                val wRef = userDoc.collection("daily_wellness").document(w.dateKey)
                docPath = wRef.path
                val existing = wRef.get().await()
                if (!existing.exists()) {
                    wRef.set(
                        mapOf(
                            "userId" to uid,
                            "dateKey" to w.dateKey,
                            "waterGlasses" to w.waterGlasses.coerceIn(0, 30).toLong(),
                            "waterGoalGlasses" to w.waterGoalGlasses.coerceIn(1, 20).toLong(),
                            "activeMinutes" to w.activeMinutes.coerceIn(0, 600).toLong(),
                            "workoutCompleted" to w.workoutCompleted,
                            "completedHabitIds" to w.completedHabitIds.distinct().take(10),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    val cloud = existing.toObject(DailyWellness::class.java)
                    val mergedWater = maxOf(w.waterGlasses.toLong(), cloud?.waterGlasses ?: 0L).coerceIn(0L, 30L)
                    val mergedGoal = maxOf(w.waterGoalGlasses.toLong(), cloud?.waterGoalGlasses ?: 8L).coerceIn(1L, 20L)
                    val mergedMinutes = maxOf(w.activeMinutes.toLong(), cloud?.activeMinutes ?: 0L).coerceIn(0L, 600L)
                    val mergedWorkout = w.workoutCompleted || (cloud?.workoutCompleted ?: false)
                    val mergedHabits = ((cloud?.completedHabitIds ?: emptyList()) + w.completedHabitIds)
                        .distinct()
                        .take(10)
                    wRef.update(
                        mapOf(
                            "waterGlasses" to mergedWater,
                            "waterGoalGlasses" to mergedGoal,
                            "activeMinutes" to mergedMinutes,
                            "workoutCompleted" to mergedWorkout,
                            "completedHabitIds" to mergedHabits,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                importedDateKeys += w.dateKey
            }

            // Sync latest measurements if guest customized them
            if (guestPrefs.hasCustomizedMeasurements) {
                val updates = mutableMapOf<String, Any>(
                    "age" to guestPrefs.age.coerceIn(5, 120).toLong(),
                    "gender" to guestPrefs.gender,
                    "heightCm" to guestPrefs.heightCm.coerceIn(50.0, 260.0),
                    "currentWeightKg" to guestPrefs.currentWeightKg.coerceIn(15.0, 350.0),
                    "unitSystem" to guestPrefs.unitSystem,
                    "trainerAvatar" to guestPrefs.trainerAvatar,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docPath = userDoc.path
                userDoc.update(updates).await()
            }

            Result.success(importedLogIds to importedDateKeys)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }
}
