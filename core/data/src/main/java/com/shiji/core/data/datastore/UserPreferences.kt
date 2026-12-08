package com.shiji.core.data.datastore

import android.content.Context
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.LocalDate

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_preferences")

class UserPreferences(private val context: Context) {

    companion object {
        val KEY_THEME_DARK = booleanPreferencesKey("theme_dark")
        val KEY_ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val KEY_API_KEY_CONFIGURED = booleanPreferencesKey("api_key_configured")
        val KEY_VISION_PROVIDER_ID = stringPreferencesKey("vision_provider_id")
        val KEY_CHAT_PROVIDER_ID = stringPreferencesKey("chat_provider_id")
        val KEY_VISION_MODEL = stringPreferencesKey("vision_model")
        val KEY_CHAT_MODEL = stringPreferencesKey("chat_model")
        val KEY_DAILY_CALORIES_TARGET = intPreferencesKey("daily_calories_target")
        val KEY_GOAL_TYPE = stringPreferencesKey("goal_type")
        val KEY_LAST_SYNC_TIMESTAMP = longPreferencesKey("last_sync_timestamp")
        val KEY_USER_NAME = stringPreferencesKey("user_name")
        val KEY_USER_AVATAR = stringPreferencesKey("user_avatar")
        const val DEFAULT_EXERCISE_GOAL = 300
        val KEY_EXERCISE_GOAL = intPreferencesKey("exercise_goal_kcal")
        val KEY_WATER_GOAL = intPreferencesKey("water_goal")
        val KEY_APP_LANGUAGE = stringPreferencesKey("app_language")
    }

    val isDarkTheme: Flow<Boolean> = context.dataStore.data.map { it[KEY_THEME_DARK] ?: false }
    val isOnboardingDone: Flow<Boolean> = context.dataStore.data.map { it[KEY_ONBOARDING_DONE] ?: false }
    val isApiKeyConfigured: Flow<Boolean> = context.dataStore.data.map { it[KEY_API_KEY_CONFIGURED] ?: false }
    val visionProviderId: Flow<String> = context.dataStore.data.map { it[KEY_VISION_PROVIDER_ID] ?: "" }
    val chatProviderId: Flow<String> = context.dataStore.data.map { it[KEY_CHAT_PROVIDER_ID] ?: "" }
    val visionModel: Flow<String> = context.dataStore.data.map { it[KEY_VISION_MODEL] ?: "" }
    val chatModel: Flow<String> = context.dataStore.data.map { it[KEY_CHAT_MODEL] ?: "" }
    val dailyCaloriesTarget: Flow<Int> = context.dataStore.data.map { it[KEY_DAILY_CALORIES_TARGET] ?: 2000 }
    val goalType: Flow<String> = context.dataStore.data.map { it[KEY_GOAL_TYPE] ?: "MAINTAIN" }
    val userName: Flow<String> = context.dataStore.data.map { it[KEY_USER_NAME] ?: "Shawn" }
    val userAvatar: Flow<String> = context.dataStore.data.map { it[KEY_USER_AVATAR] ?: "👤" }
    val appLanguage: Flow<String?> = context.dataStore.data.map { it[KEY_APP_LANGUAGE] }

    suspend fun setAppLanguage(tag: String) {
        context.dataStore.edit { it[KEY_APP_LANGUAGE] = tag }
    }

    fun homeLayout(owner: String?, desktop: String = "home"): Flow<String?> =
        context.dataStore.data.map { prefs ->
            prefs[homeLayoutKey(owner, desktop)] ?: when (desktop) {
                "home" -> prefs[homeLayoutKey(owner, desktop, 1)]?.takeUnless { it == "overview,nutrition,quick-entry,meals" }
                "health" -> prefs[homeLayoutKey(owner, desktop, 2)]?.let { previous ->
                    val replaced = setOf("medication", "lab", "history", "library")
                    (previous.split(',').filter { it.isNotBlank() && it !in replaced } + listOf("hrt-days", "medication-groups"))
                        .distinct().joinToString(",")
                }
                else -> null
            }
        }

    suspend fun setHomeLayout(owner: String?, layout: String, desktop: String = "home") {
        context.dataStore.edit { it[homeLayoutKey(owner, desktop)] = layout }
    }

    private fun homeLayoutKey(owner: String?, desktop: String, version: Int = if (desktop == "health") 3 else 2) = stringPreferencesKey(
        if (owner == null) "${desktop}_layout_v${version}_guest" else "${desktop}_layout_v${version}_account:" + owner
    )

    fun habits(owner: String?): Flow<List<HabitPlan>> =
        context.dataStore.data.map { it[habitKey(owner)] }.distinctUntilChanged().map(::decodeHabits)

    suspend fun saveHabit(owner: String?, habit: HabitPlan) = updateHabits(owner) { habits ->
        val existing = habits.indexOfFirst { it.id == habit.id }
        if (existing < 0) habits + habit
        else habits.toMutableList().apply {
            this[existing] = habit.copy(completedDates = this[existing].completedDates)
        }
    }

    suspend fun deleteHabit(owner: String?, id: String) = updateHabits(owner) { habits ->
        habits.filterNot { it.id == id }
    }

    suspend fun setHabitCompleted(owner: String?, id: String, date: LocalDate, done: Boolean) =
        updateHabits(owner) { habits ->
            habits.map { habit ->
                if (habit.id != id || date.isAfter(LocalDate.now()) || (done && !habit.includes(date))) habit
                else habit.copy(completedDates = if (done) habit.completedDates + date else habit.completedDates - date)
            }
        }

    private suspend fun updateHabits(owner: String?, transform: (List<HabitPlan>) -> List<HabitPlan>) {
        val key = habitKey(owner)
        context.dataStore.edit { prefs ->
            val current = decodeHabits(prefs[key])
            val updated = transform(current)
            if (updated != current) prefs[key] = encodeHabits(updated)
        }
    }

    private fun habitKey(owner: String?) = stringPreferencesKey(
        if (owner == null) "habit_plans_guest" else "habit_plans_account:$owner"
    )

    suspend fun setDarkTheme(enabled: Boolean) {
        context.dataStore.edit { it[KEY_THEME_DARK] = enabled }
    }

    suspend fun setOnboardingDone() {
        context.dataStore.edit { it[KEY_ONBOARDING_DONE] = true }
    }

    suspend fun setApiKeyConfigured(configured: Boolean) {
        context.dataStore.edit { it[KEY_API_KEY_CONFIGURED] = configured }
    }

    suspend fun setVisionProviderId(id: String) {
        context.dataStore.edit { it[KEY_VISION_PROVIDER_ID] = id }
    }

    suspend fun setChatProviderId(id: String) {
        context.dataStore.edit { it[KEY_CHAT_PROVIDER_ID] = id }
    }

    suspend fun setVisionModel(model: String) {
        context.dataStore.edit { it[KEY_VISION_MODEL] = model }
    }

    suspend fun setChatModel(model: String) {
        context.dataStore.edit { it[KEY_CHAT_MODEL] = model }
    }

    suspend fun setDailyCaloriesTarget(calories: Int) {
        context.dataStore.edit { it[KEY_DAILY_CALORIES_TARGET] = calories }
    }

    suspend fun setGoalType(type: String) {
        context.dataStore.edit { it[KEY_GOAL_TYPE] = type }
    }

    suspend fun updateProfile(name: String, avatar: String) {
        var replaced: String? = null
        context.dataStore.edit {
            replaced = it[KEY_USER_AVATAR]
            it[KEY_USER_NAME] = name
            it[KEY_USER_AVATAR] = avatar
        }
        replaced?.takeIf { it != avatar }?.let { old ->
            val file = File(old)
            if (file.parentFile == context.filesDir && file.name.startsWith("avatar-") && file.extension == "png") {
                withContext(Dispatchers.IO) { file.delete() }
            }
        }
    }

    val exerciseGoal: Flow<Int> = context.dataStore.data.map { it[KEY_EXERCISE_GOAL] ?: DEFAULT_EXERCISE_GOAL }

    suspend fun setExerciseGoal(kcal: Int) {
        require(kcal > 0)
        context.dataStore.edit { it[KEY_EXERCISE_GOAL] = kcal }
    }

    val waterGoal: Flow<Int> = context.dataStore.data.map { it[KEY_WATER_GOAL] ?: 2000 }

    suspend fun setWaterGoal(ml: Int) {
        context.dataStore.edit { it[KEY_WATER_GOAL] = ml }
    }

    data class MigrationPrefsSnapshot(
        val isDarkTheme: Boolean? = null,
        val userName: String? = null,
        val userAvatar: String? = null,
        val exerciseGoalKcal: Int? = null,
        val waterGoalMl: Int? = null,
        val dailyCaloriesTarget: Int? = null,
        val goalType: String? = null,
        val chatProviderId: String? = null,
        val chatModel: String? = null,
        val visionProviderId: String? = null,
        val visionModel: String? = null,
        val stringEntries: Map<String, String> = emptyMap()
    )

    suspend fun exportMigrationSnapshot(): MigrationPrefsSnapshot {
        val prefs = context.dataStore.data.first()
        val extraStrings = prefs.asMap().entries.mapNotNull { (key, value) ->
            val name = key.name
            val isLayoutOrHabit = name.startsWith("home_layout_") ||
                name.startsWith("health_layout_") ||
                name.startsWith("habit_plans_") ||
                name == KEY_APP_LANGUAGE.name
            if (isLayoutOrHabit && value is String) name to value else null
        }.toMap()
        return MigrationPrefsSnapshot(
            isDarkTheme = prefs[KEY_THEME_DARK],
            userName = prefs[KEY_USER_NAME],
            userAvatar = prefs[KEY_USER_AVATAR],
            exerciseGoalKcal = prefs[KEY_EXERCISE_GOAL],
            waterGoalMl = prefs[KEY_WATER_GOAL],
            dailyCaloriesTarget = prefs[KEY_DAILY_CALORIES_TARGET],
            goalType = prefs[KEY_GOAL_TYPE],
            chatProviderId = prefs[KEY_CHAT_PROVIDER_ID],
            chatModel = prefs[KEY_CHAT_MODEL],
            visionProviderId = prefs[KEY_VISION_PROVIDER_ID],
            visionModel = prefs[KEY_VISION_MODEL],
            stringEntries = extraStrings
        )
    }

    suspend fun restoreMigrationSnapshot(
        snapshot: MigrationPrefsSnapshot,
        restoredAvatarPath: String? = null,
        markOnboardingDone: Boolean = true,
        activeOwner: String? = null
    ) {
        context.dataStore.edit { prefs ->
            snapshot.isDarkTheme?.let { prefs[KEY_THEME_DARK] = it }
            snapshot.userName?.takeIf { it.isNotBlank() }?.let { prefs[KEY_USER_NAME] = it }
            val avatarToStore = restoredAvatarPath ?: snapshot.userAvatar?.takeUnless { it.startsWith("/") || it.startsWith("file://") }
            if (!avatarToStore.isNullOrBlank()) prefs[KEY_USER_AVATAR] = avatarToStore
            snapshot.exerciseGoalKcal?.takeIf { it > 0 }?.let { prefs[KEY_EXERCISE_GOAL] = it }
            snapshot.waterGoalMl?.takeIf { it > 0 }?.let { prefs[KEY_WATER_GOAL] = it }
            snapshot.dailyCaloriesTarget?.takeIf { it > 0 }?.let { prefs[KEY_DAILY_CALORIES_TARGET] = it }
            snapshot.goalType?.takeIf { it.isNotBlank() }?.let { prefs[KEY_GOAL_TYPE] = it }
            if (markOnboardingDone) prefs[KEY_ONBOARDING_DONE] = true
            snapshot.stringEntries.forEach { (keyName, value) ->
                if (keyName.startsWith("home_layout_") ||
                    keyName.startsWith("health_layout_") ||
                    keyName.startsWith("habit_plans_") ||
                    keyName == KEY_APP_LANGUAGE.name
                ) {
                    prefs[stringPreferencesKey(keyName)] = value
                }
            }
            // Ensure habits & layouts remain visible for the active session even across guest/account transitions.
            val activeHabitKey = habitKey(activeOwner)
            if (prefs[activeHabitKey].isNullOrBlank()) {
                val fallbackHabits = snapshot.stringEntries.entries
                    .firstOrNull { it.key.startsWith("habit_plans_") && it.value.isNotBlank() }?.value
                if (fallbackHabits != null) prefs[activeHabitKey] = fallbackHabits
            }
            for (desktop in listOf("home", "health")) {
                val activeLayoutKey = homeLayoutKey(activeOwner, desktop)
                val prefix = "${desktop}_layout_"
                if (prefs[activeLayoutKey].isNullOrBlank()) {
                    val fallbackLayout = snapshot.stringEntries.entries
                        .firstOrNull { it.key.startsWith(prefix) && it.value.isNotBlank() }?.value
                    if (fallbackLayout != null) prefs[activeLayoutKey] = fallbackLayout
                }
            }
        }
    }
}
