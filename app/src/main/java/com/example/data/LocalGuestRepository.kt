package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.model.BmiCategory
import com.example.model.DailyWellness
import com.example.model.GenderOption
import com.example.model.TrainerAvatar
import com.example.model.UnitSystem
import com.example.model.UserProfile
import com.example.model.WeightLog
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class GuestWeightRecord(
    val clientRecordId: String,
    val weightKg: Double,
    val heightCm: Double,
    val bmi: Double,
    val category: String,
    val note: String? = null,
    val recordedAtMillis: Long,
    val syncedToCloud: Boolean = false
) {
    fun toWeightLog(): WeightLog = WeightLog(
        id = clientRecordId,
        userId = "guest",
        weightKg = weightKg,
        heightCm = heightCm,
        bmi = bmi,
        category = category,
        note = note,
        recordedAt = Timestamp(Date(recordedAtMillis)),
        createdAt = Timestamp(Date(recordedAtMillis)),
        updatedAt = Timestamp(Date(recordedAtMillis))
    )

    fun toJson(): JSONObject = JSONObject().apply {
        put("clientRecordId", clientRecordId)
        put("weightKg", weightKg)
        put("heightCm", heightCm)
        put("bmi", bmi)
        put("category", category)
        put("note", note ?: JSONObject.NULL)
        put("recordedAtMillis", recordedAtMillis)
        put("syncedToCloud", syncedToCloud)
    }

    companion object {
        fun fromJson(obj: JSONObject): GuestWeightRecord? {
            val id = obj.optString("clientRecordId", "").takeIf { it.isNotBlank() } ?: return null
            return GuestWeightRecord(
                clientRecordId = id,
                weightKg = obj.optDouble("weightKg", 65.0),
                heightCm = obj.optDouble("heightCm", 170.0),
                bmi = obj.optDouble("bmi", 22.5),
                category = obj.optString("category", BmiCategory.HEALTHY.wireValue),
                note = obj.opt("note")?.takeIf { it != JSONObject.NULL }?.toString()?.takeIf { it.isNotBlank() },
                recordedAtMillis = obj.optLong("recordedAtMillis", System.currentTimeMillis()),
                syncedToCloud = obj.optBoolean("syncedToCloud", false)
            )
        }
    }
}

data class GuestWellnessRecord(
    val dateKey: String,
    val waterGlasses: Int,
    val waterGoalGlasses: Int,
    val activeMinutes: Int,
    val workoutCompleted: Boolean,
    val completedHabitIds: List<String>,
    val syncedToCloud: Boolean = false
) {
    fun toDailyWellness(): DailyWellness = DailyWellness(
        id = dateKey,
        userId = "guest",
        dateKey = dateKey,
        waterGlasses = waterGlasses.toLong(),
        waterGoalGlasses = waterGoalGlasses.toLong(),
        activeMinutes = activeMinutes.toLong(),
        workoutCompleted = workoutCompleted,
        completedHabitIds = completedHabitIds
    )

    fun toJson(): JSONObject = JSONObject().apply {
        put("dateKey", dateKey)
        put("waterGlasses", waterGlasses)
        put("waterGoalGlasses", waterGoalGlasses)
        put("activeMinutes", activeMinutes)
        put("workoutCompleted", workoutCompleted)
        put("completedHabitIds", JSONArray(completedHabitIds))
        put("syncedToCloud", syncedToCloud)
    }

    companion object {
        fun fromJson(obj: JSONObject): GuestWellnessRecord? {
            val dateKey = obj.optString("dateKey", "").takeIf { it.isNotBlank() } ?: return null
            val habitsArr = obj.optJSONArray("completedHabitIds") ?: JSONArray()
            val habits = (0 until habitsArr.length()).mapNotNull { i ->
                habitsArr.optString(i).takeIf { it.isNotBlank() }
            }
            return GuestWellnessRecord(
                dateKey = dateKey,
                waterGlasses = obj.optInt("waterGlasses", 0),
                waterGoalGlasses = obj.optInt("waterGoalGlasses", 8),
                activeMinutes = obj.optInt("activeMinutes", 0),
                workoutCompleted = obj.optBoolean("workoutCompleted", false),
                completedHabitIds = habits,
                syncedToCloud = obj.optBoolean("syncedToCloud", false)
            )
        }
    }
}

data class GuestPreferences(
    val age: Int = 26,
    val gender: String = GenderOption.PREFER_NOT_TO_SAY.wireValue,
    val heightCm: Double = 170.0,
    val currentWeightKg: Double = 65.0,
    val goalWeightKg: Double = 63.0,
    val unitSystem: String = UnitSystem.METRIC.wireValue,
    val trainerAvatar: String = TrainerAvatar.MALE.wireValue,
    val hasCustomizedMeasurements: Boolean = false
) {
    fun toGuestProfile(): UserProfile = UserProfile(
        id = "guest",
        userId = "guest",
        displayName = "Guest",
        email = null,
        age = age.toLong(),
        gender = gender,
        heightCm = heightCm,
        currentWeightKg = currentWeightKg,
        startingWeightKg = currentWeightKg,
        goalWeightKg = goalWeightKg,
        unitSystem = unitSystem,
        trainerAvatar = trainerAvatar
    )
}

data class GuestImportSummary(
    val unsyncedWeightLogCount: Int,
    val unsyncedWellnessDayCount: Int,
    val totalLocalWeightLogCount: Int
) {
    val hasUnsyncedRecords: Boolean
        get() = unsyncedWeightLogCount > 0 || unsyncedWellnessDayCount > 0
}

class LocalGuestRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _weightRecords = MutableStateFlow(readWeightRecords())
    val weightRecords: StateFlow<List<GuestWeightRecord>> = _weightRecords.asStateFlow()

    private val _wellnessRecords = MutableStateFlow(readWellnessRecords())
    val wellnessRecords: StateFlow<Map<String, GuestWellnessRecord>> = _wellnessRecords.asStateFlow()

    private val _preferences = MutableStateFlow(readPreferences())
    val preferences: StateFlow<GuestPreferences> = _preferences.asStateFlow()

    val guestProfileFlow: Flow<UserProfile> = _preferences.map { it.toGuestProfile() }

    val weightLogsFlow: Flow<List<WeightLog>> = _weightRecords.map { records ->
        records.sortedByDescending { it.recordedAtMillis }.map { it.toWeightLog() }
    }

    fun observeDailyWellness(dateKey: String = todayDateKey()): Flow<DailyWellness?> =
        _wellnessRecords.map { map -> map[dateKey]?.toDailyWellness() }

    fun todayDateKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun saveGuestBmiReading(
        weightKg: Double,
        heightCm: Double,
        ageYears: Int,
        gender: GenderOption,
        unitSystem: UnitSystem,
        bmi: Double,
        category: BmiCategory,
        note: String?
    ): GuestWeightRecord {
        val safeWeight = weightKg.coerceIn(15.0, 350.0)
        val safeHeight = heightCm.coerceIn(50.0, 260.0)
        val safeAge = ageYears.coerceIn(5, 120)
        val record = GuestWeightRecord(
            clientRecordId = "guest_${UUID.randomUUID()}",
            weightKg = safeWeight,
            heightCm = safeHeight,
            bmi = bmi.coerceIn(5.0, 100.0),
            category = category.wireValue,
            note = note?.trim()?.takeIf { it.isNotEmpty() }?.take(200),
            recordedAtMillis = System.currentTimeMillis(),
            syncedToCloud = false
        )
        val updated = (_weightRecords.value + record).sortedByDescending { it.recordedAtMillis }
        persistWeightRecords(updated)

        val updatedPrefs = _preferences.value.copy(
            age = safeAge,
            gender = gender.wireValue,
            heightCm = safeHeight,
            currentWeightKg = safeWeight,
            unitSystem = unitSystem.wireValue,
            hasCustomizedMeasurements = true
        )
        persistPreferences(updatedPrefs)
        return record
    }

    fun deleteGuestWeightLog(clientRecordId: String) {
        val updated = _weightRecords.value.filterNot { it.clientRecordId == clientRecordId }
        persistWeightRecords(updated)
    }

    fun upsertGuestDailyWellness(
        dateKey: String,
        waterGlasses: Int,
        waterGoalGlasses: Int,
        activeMinutes: Int,
        workoutCompleted: Boolean,
        completedHabitIds: List<String>
    ) {
        val record = GuestWellnessRecord(
            dateKey = dateKey,
            waterGlasses = waterGlasses.coerceIn(0, 30),
            waterGoalGlasses = waterGoalGlasses.coerceIn(1, 20),
            activeMinutes = activeMinutes.coerceIn(0, 600),
            workoutCompleted = workoutCompleted,
            completedHabitIds = completedHabitIds.distinct().take(10),
            syncedToCloud = false
        )
        val updated = _wellnessRecords.value.toMutableMap().apply {
            put(dateKey, record)
        }
        persistWellnessRecords(updated)
    }

    fun updateGuestTrainerAvatar(avatar: TrainerAvatar) {
        persistPreferences(_preferences.value.copy(trainerAvatar = avatar.wireValue))
    }

    fun updateGuestBasicPrefs(
        age: Int? = null,
        gender: GenderOption? = null,
        heightCm: Double? = null,
        currentWeightKg: Double? = null,
        unitSystem: UnitSystem? = null
    ) {
        val cur = _preferences.value
        persistPreferences(
            cur.copy(
                age = age?.coerceIn(5, 120) ?: cur.age,
                gender = gender?.wireValue ?: cur.gender,
                heightCm = heightCm?.coerceIn(50.0, 260.0) ?: cur.heightCm,
                currentWeightKg = currentWeightKg?.coerceIn(15.0, 350.0) ?: cur.currentWeightKg,
                unitSystem = unitSystem?.wireValue ?: cur.unitSystem,
                hasCustomizedMeasurements = true
            )
        )
    }

    fun getUnsyncedWeightRecords(): List<GuestWeightRecord> =
        _weightRecords.value.filter { !it.syncedToCloud }

    fun getUnsyncedWellnessRecords(): List<GuestWellnessRecord> =
        _wellnessRecords.value.values.filter { !it.syncedToCloud }

    fun getImportSummary(): GuestImportSummary = GuestImportSummary(
        unsyncedWeightLogCount = getUnsyncedWeightRecords().size,
        unsyncedWellnessDayCount = getUnsyncedWellnessRecords().size,
        totalLocalWeightLogCount = _weightRecords.value.size
    )

    fun markRecordsSynced(syncedLogIds: Set<String>, syncedDateKeys: Set<String>) {
        if (syncedLogIds.isNotEmpty()) {
            val updatedLogs = _weightRecords.value.map { rec ->
                if (rec.clientRecordId in syncedLogIds) rec.copy(syncedToCloud = true) else rec
            }
            persistWeightRecords(updatedLogs)
        }
        if (syncedDateKeys.isNotEmpty()) {
            val updatedWellness = _wellnessRecords.value.mapValues { (key, rec) ->
                if (key in syncedDateKeys) rec.copy(syncedToCloud = true) else rec
            }
            persistWellnessRecords(updatedWellness)
        }
    }

    private fun readWeightRecords(): List<GuestWeightRecord> {
        val raw = prefs.getString(KEY_WEIGHT_LOGS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                arr.optJSONObject(i)?.let { GuestWeightRecord.fromJson(it) }
            }.sortedByDescending { it.recordedAtMillis }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun persistWeightRecords(records: List<GuestWeightRecord>) {
        val arr = JSONArray().apply {
            records.forEach { put(it.toJson()) }
        }
        prefs.edit().putString(KEY_WEIGHT_LOGS, arr.toString()).commit()
        _weightRecords.value = records
    }

    private fun readWellnessRecords(): Map<String, GuestWellnessRecord> {
        val raw = prefs.getString(KEY_WELLNESS_MAP, null) ?: return emptyMap()
        return try {
            val obj = JSONObject(raw)
            buildMap {
                obj.keys().forEach { key ->
                    obj.optJSONObject(key)?.let { json ->
                        GuestWellnessRecord.fromJson(json)?.let { put(key, it) }
                    }
                }
            }
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun persistWellnessRecords(records: Map<String, GuestWellnessRecord>) {
        val obj = JSONObject().apply {
            records.forEach { (key, value) -> put(key, value.toJson()) }
        }
        prefs.edit().putString(KEY_WELLNESS_MAP, obj.toString()).commit()
        _wellnessRecords.value = records
    }

    private fun readPreferences(): GuestPreferences {
        val raw = prefs.getString(KEY_PREFS, null) ?: return GuestPreferences()
        return try {
            val obj = JSONObject(raw)
            GuestPreferences(
                age = obj.optInt("age", 26),
                gender = obj.optString("gender", GenderOption.PREFER_NOT_TO_SAY.wireValue),
                heightCm = obj.optDouble("heightCm", 170.0),
                currentWeightKg = obj.optDouble("currentWeightKg", 65.0),
                goalWeightKg = obj.optDouble("goalWeightKg", 63.0),
                unitSystem = obj.optString("unitSystem", UnitSystem.METRIC.wireValue),
                trainerAvatar = obj.optString("trainerAvatar", TrainerAvatar.MALE.wireValue),
                hasCustomizedMeasurements = obj.optBoolean("hasCustomizedMeasurements", false)
            )
        } catch (_: Exception) {
            GuestPreferences()
        }
    }

    private fun persistPreferences(value: GuestPreferences) {
        val obj = JSONObject().apply {
            put("age", value.age)
            put("gender", value.gender)
            put("heightCm", value.heightCm)
            put("currentWeightKg", value.currentWeightKg)
            put("goalWeightKg", value.goalWeightKg)
            put("unitSystem", value.unitSystem)
            put("trainerAvatar", value.trainerAvatar)
            put("hasCustomizedMeasurements", value.hasCustomizedMeasurements)
        }
        prefs.edit().putString(KEY_PREFS, obj.toString()).commit()
        _preferences.value = value
    }

    private companion object {
        const val PREFS_NAME = "vitaly_guest_local_store"
        const val KEY_WEIGHT_LOGS = "guest_weight_logs_v1"
        const val KEY_WELLNESS_MAP = "guest_wellness_map_v1"
        const val KEY_PREFS = "guest_preferences_v1"
    }
}
