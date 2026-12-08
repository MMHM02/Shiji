package com.shiji.app.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import android.content.Context
import com.shiji.core.common.i18n.AppLanguage
import com.shiji.core.common.i18n.AppLocale
import com.shiji.core.ai.usage.AiUsageTracker
import com.shiji.core.data.dao.HealthMetricDao
import com.shiji.core.data.dao.UserGoalDao
import com.shiji.core.data.datastore.UserPreferences
import com.shiji.core.data.datastore.HabitPlan
import com.shiji.core.data.entity.CachedFoodItemEntity
import com.shiji.core.data.entity.FoodRecordEntity
import com.shiji.core.data.entity.HealthMetricEntity
import com.shiji.core.data.entity.UserGoalEntity
import com.shiji.core.data.repository.FoodRepositoryImpl
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class MainViewModel @Inject constructor(
    private val foodRepository: FoodRepositoryImpl,
    private val userGoalDao: UserGoalDao,
    private val healthMetricDao: HealthMetricDao,
    private val userPreferences: UserPreferences,
    private val savedStateHandle: SavedStateHandle,
    private val aiUsageTracker: AiUsageTracker
) : ViewModel() {

    // ---------- date ----------
    val currentDate = savedStateHandle.getStateFlow("selectedDate", LocalDate.now())
    fun setDate(date: LocalDate) { savedStateHandle["selectedDate"] = date }

    internal fun homeLayout(owner: String?, desktop: String = "home") = userPreferences.homeLayout(owner, desktop)

    internal suspend fun saveHomeLayout(owner: String?, layout: String, desktop: String = "home") =
        userPreferences.setHomeLayout(owner, layout, desktop)

    internal fun habits(owner: String?) = userPreferences.habits(owner)
    internal suspend fun saveHabit(owner: String?, plan: HabitPlan) = userPreferences.saveHabit(owner, plan)
    internal suspend fun deleteHabit(owner: String?, id: String) = userPreferences.deleteHabit(owner, id)
    internal suspend fun setHabitCompleted(owner: String?, id: String, date: LocalDate, done: Boolean) =
        userPreferences.setHabitCompleted(owner, id, date, done)

    // ---------- food ----------
    val currentDateRecords: StateFlow<List<FoodRecordEntity>> = currentDate
        .flatMapLatest { foodRepository.getRecordsByDate(it.toString()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val weekRecords: StateFlow<List<FoodRecordEntity>> =
        foodRepository.getRecordsByDateRange(
            LocalDate.now().minusDays(6).toString(), LocalDate.now().toString()
        ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val cachedFoods: StateFlow<List<CachedFoodItemEntity>> =
        foodRepository.getAllCachedFoods()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun saveRecords(records: List<FoodRecordEntity>) {
        if (records.isEmpty()) return
        viewModelScope.launch { records.forEach { foodRepository.saveRecord(it) } }
    }

    fun deleteRecord(id: Long) = viewModelScope.launch { foodRepository.deleteRecord(id) }
    fun addCachedFood(food: CachedFoodItemEntity) = viewModelScope.launch { foodRepository.addToCache(food) }
    fun deleteCachedFood(id: Long) = viewModelScope.launch { foodRepository.deleteCachedFood(id) }

    // ---------- goals ----------
    val userGoal: StateFlow<UserGoalEntity?> = userGoalDao.getGoal()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    fun saveGoal(goal: UserGoalEntity) = viewModelScope.launch { userGoalDao.upsert(goal) }

    val exercises = currentDate.flatMapLatest { date ->
        healthMetricDao.getByTypeAndDateRange("EXERCISE_KCAL", date.toString(), date.toString())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun saveExercise(date: LocalDate, existing: HealthMetricEntity?, kcal: Int) {
        if (kcal <= 0) return
        viewModelScope.launch {
            if (existing == null) {
                healthMetricDao.insert(HealthMetricEntity(metricType = "EXERCISE_KCAL",
                    value = kcal.toDouble(), unit = "kcal", recordDate = date.toString(),
                    recordTime = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))))
            } else {
                healthMetricDao.update(existing.copy(value = kcal.toDouble()))
            }
        }
    }

    fun deleteExercise(id: Long) {
        viewModelScope.launch { healthMetricDao.deleteById(id) }
    }

    // ---------- water (daily total, persisted, with customizable goal) ----------
    val waterMl: StateFlow<Int> = currentDate
        .flatMapLatest { healthMetricDao.observeDailyWater(it.toString()) }
        .map { it?.toInt() ?: 0 }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val exerciseGoal = userPreferences.exerciseGoal.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000),
        UserPreferences.DEFAULT_EXERCISE_GOAL)

    fun setExerciseGoal(kcal: Int) {
        viewModelScope.launch { userPreferences.setExerciseGoal(kcal) }
    }

    private val _waterGoal = MutableStateFlow(2000)
    val waterGoal: StateFlow<Int> = _waterGoal.asStateFlow()

    init {
        viewModelScope.launch {
            _waterGoal.value = userPreferences.waterGoal.first()
        }
    }

    fun addWater(ml: Int) {
        viewModelScope.launch {
            val today = currentDate.value.toString()
            val time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))
            val current = healthMetricDao.getByTypeAndDate("WATER", today)
            val newTotal = (current?.value?.toInt() ?: 0) + ml
            healthMetricDao.insert(HealthMetricEntity(
                id = current?.id ?: 0,
                metricType = "WATER", value = newTotal.toDouble(), unit = "ml",
                recordDate = today, recordTime = time
            ))
        }
    }

    fun setWaterGoal(ml: Int) {
        viewModelScope.launch {
            userPreferences.setWaterGoal(ml)
            _waterGoal.value = ml
        }
    }

    // ---------- weight ----------
    fun saveWeight(kg: Double) {
        viewModelScope.launch {
            val today = LocalDate.now().toString()
            val time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))
            healthMetricDao.insert(HealthMetricEntity(
                metricType = "WEIGHT", value = kg, unit = "kg",
                recordDate = today, recordTime = time
            ))
            val goal = userGoalDao.getGoal().first() ?: UserGoalEntity()
            userGoalDao.upsert(goal.copy(currentWeightKg = kg, updatedAt = System.currentTimeMillis()))
        }
    }

    fun weightHistoryFlow(startDate: String, endDate: String): Flow<List<HealthMetricEntity>> =
        healthMetricDao.getByTypeAndDateRange("WEIGHT", startDate, endDate)

    val recentWeightHistory = healthMetricDao.getByType("WEIGHT")
        .map { it.take(30).reversed() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val latestWeight: StateFlow<Double?> = healthMetricDao.getByType("WEIGHT")
        .map { it.firstOrNull()?.value }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // ---------- preferences ----------
    val isDarkTheme: StateFlow<Boolean?> = userPreferences.isDarkTheme
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val onboardingDone: StateFlow<Boolean?> = userPreferences.isOnboardingDone
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val userName: StateFlow<String> = userPreferences.userName
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "Shawn")
    val userAvatar: StateFlow<String> = userPreferences.userAvatar
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "👤")
    val storedAppLanguageTag: StateFlow<String?> = userPreferences.appLanguage
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val appLanguage: StateFlow<AppLanguage> = userPreferences.appLanguage
        .map { tag -> tag?.let { AppLanguage.fromTag(it) } ?: AppLocale.language }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppLocale.language)

    fun setAppLanguage(context: Context, language: AppLanguage) {
        AppLocale.setLanguage(context.applicationContext, language)
        viewModelScope.launch { userPreferences.setAppLanguage(language.tag) }
    }

    fun setDarkTheme(enabled: Boolean) = viewModelScope.launch { userPreferences.setDarkTheme(enabled) }
    fun completeOnboarding() = viewModelScope.launch { userPreferences.setOnboardingDone() }
    fun updateProfile(name: String, avatar: String) = viewModelScope.launch {
        userPreferences.updateProfile(name, avatar)
    }

    // ---------- AI usage ----------
    val aiUsageSummary: StateFlow<AiUsageTracker.UsageSummary> = aiUsageTracker.monthlySummary
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000),
            AiUsageTracker.UsageSummary(0, 0, 0, 0, emptyMap()))

    val datesWithRecords = foodRepository.getDistinctDatesWithRecords()
        .map { dates -> dates.mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())
}
