package com.example.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AppLanguage
import com.example.core.PreferencesStore
import com.example.core.ThemeMode
import com.example.core.UiState
import com.example.core.WellnessReminderScheduler
import com.example.core.unwrapFirestoreError
import com.example.data.DAILY_AI_LIMIT
import com.example.data.VitaAiService
import com.example.data.WellnessRepository
import com.example.i18n.stringsFor
import com.example.model.ActivityLog
import com.example.model.AiChatMessage
import com.example.model.BangladeshiFoodLibrary
import com.example.model.BmiCalculator
import com.example.model.BmiLog
import com.example.model.FavoriteMeal
import com.example.model.HabitItem
import com.example.model.HydrationLog
import com.example.model.MealSuggestion
import com.example.model.NotificationSettings
import com.example.model.SleepLog
import com.example.model.UserProfile
import com.example.model.WeeklyDayEntry
import com.example.model.WeeklyWellnessPlan
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class WellnessViewModel(
    private val repository: WellnessRepository,
    private val aiService: VitaAiService,
    private val prefs: PreferencesStore,
    val currentUserId: String
) : ViewModel() {

    val todayKey: String
        get() = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun last7DaysKeys(lang: AppLanguage = language.value): List<Pair<String, String>> {
        val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val labelFmt = SimpleDateFormat("EEE", Locale.US)
        val bnWeekdays = mapOf(
            Calendar.SUNDAY to "রবি",
            Calendar.MONDAY to "সোম",
            Calendar.TUESDAY to "মঙ্গল",
            Calendar.WEDNESDAY to "বুধ",
            Calendar.THURSDAY to "বৃহ",
            Calendar.FRIDAY to "শুক্র",
            Calendar.SATURDAY to "শনি"
        )
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -6)
        return (0..6).map {
            val date = cal.time
            val label = if (lang == AppLanguage.BN) {
                bnWeekdays[cal.get(Calendar.DAY_OF_WEEK)] ?: labelFmt.format(date)
            } else {
                labelFmt.format(date)
            }
            val pair = keyFmt.format(date) to label
            cal.add(Calendar.DAY_OF_YEAR, 1)
            pair
        }
    }

    val language: StateFlow<AppLanguage> = prefs.languageFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppLanguage.EN)

    val themeMode: StateFlow<ThemeMode> = prefs.themeModeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), ThemeMode.DARK)

    val dailyAiUsage: StateFlow<Int> = prefs.dailyAiUsageFlow
        .map { (date, count) -> if (date == todayKey) count else 0 }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0)

    val profileState: StateFlow<UiState<UserProfile?>> = repository.observeProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error)
            emit(UiState.Error(root.localizedMessage ?: "Failed to load wellness profile"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val bmiLogs: StateFlow<List<BmiLog>> = safeListFlow(repository.observeBmiLogs(currentUserId))
    val hydrationLogs: StateFlow<List<HydrationLog>> = safeListFlow(repository.observeHydrationLogs(currentUserId))
    val sleepLogs: StateFlow<List<SleepLog>> = safeListFlow(repository.observeSleepLogs(currentUserId))
    val activityLogs: StateFlow<List<ActivityLog>> = safeListFlow(repository.observeActivityLogs(currentUserId))
    val habits: StateFlow<List<HabitItem>> = safeListFlow(repository.observeHabits(currentUserId))
    val favoriteMeals: StateFlow<List<FavoriteMeal>> = safeListFlow(repository.observeFavoriteMeals(currentUserId))
    val weeklyPlans: StateFlow<List<WeeklyWellnessPlan>> = safeListFlow(repository.observeWeeklyPlans(currentUserId))
    val aiMessages: StateFlow<List<AiChatMessage>> = safeListFlow(repository.observeAiMessages(currentUserId))

    val notificationSettings: StateFlow<NotificationSettings> = repository.observeNotificationSettings(currentUserId)
        .map { it ?: NotificationSettings(userId = currentUserId) }
        .catch { error ->
            unwrapFirestoreError(error)
            emit(NotificationSettings(userId = currentUserId))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), NotificationSettings(userId = currentUserId))

    private fun <T> safeListFlow(source: kotlinx.coroutines.flow.Flow<List<T>>): StateFlow<List<T>> =
        source
            .catch { error ->
                unwrapFirestoreError(error)
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _aiMeals = MutableStateFlow<List<MealSuggestion>>(
        listOf(
            BangladeshiFoodLibrary.items[0],
            BangladeshiFoodLibrary.items[3],
            BangladeshiFoodLibrary.items[5],
            BangladeshiFoodLibrary.items[7]
        )
    )
    val aiMeals: StateFlow<List<MealSuggestion>> = _aiMeals.asStateFlow()

    private val _aiMealsLoading = MutableStateFlow(false)
    val aiMealsLoading: StateFlow<Boolean> = _aiMealsLoading.asStateFlow()

    private val _aiMealsError = MutableStateFlow<String?>(null)
    val aiMealsError: StateFlow<String?> = _aiMealsError.asStateFlow()

    private val _streamingAiText = MutableStateFlow<String?>(null)
    val streamingAiText: StateFlow<String?> = _streamingAiText.asStateFlow()

    private val _chatLoading = MutableStateFlow(false)
    val chatLoading: StateFlow<Boolean> = _chatLoading.asStateFlow()

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    private val _localChatMessages = MutableStateFlow<List<AiChatMessage>>(emptyList())
    val localChatMessages: StateFlow<List<AiChatMessage>> = _localChatMessages.asStateFlow()

    private val _weeklyPlanLoading = MutableStateFlow(false)
    val weeklyPlanLoading: StateFlow<Boolean> = _weeklyPlanLoading.asStateFlow()

    private val _weeklyPlanError = MutableStateFlow<String?>(null)
    val weeklyPlanError: StateFlow<String?> = _weeklyPlanError.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun setLanguage(lang: AppLanguage) {
        viewModelScope.launch {
            prefs.setLanguage(lang)
            val currentProfile = (profileState.value as? UiState.Success)?.data
            if (currentProfile != null) {
                repository.updateProfileFields(currentUserId, mapOf("language" to lang.code))
            }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            prefs.setThemeMode(mode)
            val currentProfile = (profileState.value as? UiState.Success)?.data
            if (currentProfile != null) {
                repository.updateProfileFields(currentUserId, mapOf("darkModePreference" to mode.key))
            }
        }
    }

    fun saveProfile(profile: UserProfile, isExisting: Boolean, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val lang = AppLanguage.fromCode(profile.language)
            prefs.setLanguage(lang)
            val res = repository.saveProfile(currentUserId, profile, isExisting)
            if (res.isSuccess) {
                if (profile.onboardingCompleted) {
                    repository.seedDefaultHabits(currentUserId)
                }
                onDone()
            } else {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Could not save profile"
            }
        }
    }

    fun updateAiConsent(granted: Boolean) {
        viewModelScope.launch {
            repository.updateProfileFields(currentUserId, mapOf("aiConsentGranted" to granted))
        }
    }

    fun updateSaveChatHistory(save: Boolean) {
        viewModelScope.launch {
            repository.updateProfileFields(currentUserId, mapOf("saveChatHistory" to save))
        }
    }

    fun logBmi(heightCm: Double, weightKg: Double, age: Int, unitSystem: String) {
        viewModelScope.launch {
            val result = BmiCalculator.calculate(heightCm, weightKg, age)
            val label = if (language.value == AppLanguage.BN) result.categoryBn else result.categoryEn
            val res = repository.addBmiLog(
                currentUserId,
                BmiLog(
                    userId = currentUserId,
                    weightKg = weightKg,
                    heightCm = heightCm,
                    bmiValue = result.bmiValue,
                    ageAtEntry = age,
                    categoryLabel = label,
                    unitSystem = unitSystem
                )
            )
            if (res.isSuccess) {
                _statusBanner.value = stringsFor(language.value).savedFeedback
            } else {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to save BMI log"
            }
        }
    }

    fun deleteBmiLog(logId: String) {
        viewModelScope.launch {
            repository.deleteBmiLog(currentUserId, logId)
        }
    }

    fun addHydration(amountMl: Int, drinkType: String = "Water") {
        viewModelScope.launch {
            val res = repository.addHydrationLog(currentUserId, amountMl, todayKey, drinkType)
            if (res.isSuccess) {
                _statusBanner.value = stringsFor(language.value).savedFeedback
            } else {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to log water"
            }
        }
    }

    fun deleteHydration(logId: String) {
        viewModelScope.launch {
            repository.deleteHydrationLog(currentUserId, logId)
        }
    }

    fun logSleep(bedtime: String, wakeTime: String, durationMinutes: Int, qualityRating: Int, notes: String) {
        viewModelScope.launch {
            val res = repository.addSleepLog(
                currentUserId,
                SleepLog(
                    userId = currentUserId,
                    dateKey = todayKey,
                    bedtime = bedtime,
                    wakeTime = wakeTime,
                    durationMinutes = durationMinutes,
                    qualityRating = qualityRating,
                    notes = notes
                )
            )
            if (res.isSuccess) {
                _statusBanner.value = stringsFor(language.value).savedFeedback
            } else {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to log sleep"
            }
        }
    }

    fun deleteSleepLog(logId: String) {
        viewModelScope.launch {
            repository.deleteSleepLog(currentUserId, logId)
        }
    }

    fun logActivity(type: String, title: String, durationMinutes: Int, enjoyment: Int, notes: String) {
        viewModelScope.launch {
            val res = repository.addActivityLog(
                currentUserId,
                ActivityLog(
                    userId = currentUserId,
                    dateKey = todayKey,
                    activityType = type,
                    title = title,
                    durationMinutes = durationMinutes,
                    enjoymentRating = enjoyment,
                    notes = notes
                )
            )
            if (res.isSuccess) {
                _statusBanner.value = stringsFor(language.value).savedFeedback
            } else {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to log activity"
            }
        }
    }

    fun deleteActivityLog(logId: String) {
        viewModelScope.launch {
            repository.deleteActivityLog(currentUserId, logId)
        }
    }

    fun toggleHabit(habit: HabitItem) {
        viewModelScope.launch {
            repository.toggleHabitDate(currentUserId, habit, todayKey)
        }
    }

    fun addHabit(title: String, titleBn: String, iconKey: String) {
        viewModelScope.launch {
            val res = repository.addHabit(currentUserId, title, titleBn, iconKey)
            if (res.isSuccess) {
                _statusBanner.value = stringsFor(language.value).savedFeedback
            } else {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to add habit"
            }
        }
    }

    fun deleteHabit(habitId: String) {
        viewModelScope.launch {
            repository.deleteHabit(currentUserId, habitId)
        }
    }

    fun toggleFavoriteMeal(meal: MealSuggestion) {
        viewModelScope.launch {
            val existing = favoriteMeals.value.firstOrNull { it.foodId == meal.id }
            if (existing != null) {
                repository.deleteFavoriteMeal(currentUserId, existing.id)
            } else {
                val res = repository.addFavoriteMeal(
                    currentUserId,
                    FavoriteMeal(
                        userId = currentUserId,
                        foodId = meal.id,
                        nameEn = meal.nameEn,
                        nameBn = meal.nameBn,
                        mealSlot = meal.slot,
                        vegetarian = meal.vegetarian,
                        ingredients = meal.ingredients,
                        notes = meal.substitutions
                    )
                )
                if (res.isSuccess) {
                    _statusBanner.value = stringsFor(language.value).savedFeedback
                }
            }
        }
    }

    fun saveWeeklyMealToFavorites(mealName: String, slot: String) {
        if (mealName.isBlank()) return
        viewModelScope.launch {
            val foodId = "weekly_${slot}_${mealName.hashCode()}"
            val existing = favoriteMeals.value.firstOrNull { it.foodId == foodId }
            if (existing == null) {
                val res = repository.addFavoriteMeal(
                    currentUserId,
                    FavoriteMeal(
                        userId = currentUserId,
                        foodId = foodId,
                        nameEn = mealName,
                        nameBn = mealName,
                        mealSlot = slot,
                        vegetarian = false,
                        ingredients = listOf(mealName),
                        notes = if (language.value == AppLanguage.BN) "৭ দিনের প্ল্যান থেকে সংরক্ষিত" else "Saved from 7-Day Plan"
                    )
                )
                if (res.isSuccess) {
                    _statusBanner.value = stringsFor(language.value).savedFeedback
                }
            } else {
                _statusBanner.value = stringsFor(language.value).saved
            }
        }
    }

    fun deleteFavoriteMealById(id: String) {
        viewModelScope.launch {
            repository.deleteFavoriteMeal(currentUserId, id)
        }
    }

    fun generateAiMeals(vegetarianOnly: Boolean, budgetOnly: Boolean, replaceSlot: String? = null) {
        viewModelScope.launch {
            _aiMealsLoading.value = true
            _aiMealsError.value = null
            try {
                val profile = (profileState.value as? UiState.Success)?.data
                val count = dailyAiUsage.value
                val generated = aiService.generateMealSuggestions(
                    profile = profile,
                    language = language.value,
                    vegetarianOnly = vegetarianOnly,
                    budgetOnly = budgetOnly,
                    slotFilter = replaceSlot,
                    dailyCount = count
                )
                prefs.incrementDailyAiUsage(todayKey)
                if (replaceSlot != null && generated.isNotEmpty()) {
                    val replacement = generated.first()
                    val current = _aiMeals.value.toMutableList()
                    val idx = current.indexOfFirst { it.slot == replaceSlot }
                    if (idx >= 0) {
                        current[idx] = replacement
                    } else {
                        current.add(replacement)
                    }
                    _aiMeals.value = current
                } else if (generated.isNotEmpty()) {
                    _aiMeals.value = generated
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _aiMealsError.value = e.localizedMessage ?: "Failed to generate AI meals"
            } finally {
                _aiMealsLoading.value = false
            }
        }
    }

    fun sendChatPrompt(promptText: String) {
        val clean = promptText.trim()
        if (clean.isBlank() || _chatLoading.value) return

        viewModelScope.launch {
            _chatLoading.value = true
            _chatError.value = null
            _streamingAiText.value = ""

            val profile = (profileState.value as? UiState.Success)?.data
            val lang = language.value
            val saveHistory = profile?.saveChatHistory == true
            val historySnapshot = if (saveHistory) aiMessages.value else _localChatMessages.value

            val userMsg = AiChatMessage(
                id = "local_u_${System.currentTimeMillis()}",
                userId = currentUserId,
                role = "user",
                content = clean,
                language = lang.code
            )
            if (saveHistory) {
                repository.addAiMessage(currentUserId, "user", clean, lang.code)
            } else {
                _localChatMessages.value = _localChatMessages.value + userMsg
            }

            try {
                var finalReply = ""
                aiService.streamChatReply(
                    prompt = clean,
                    history = historySnapshot,
                    profile = profile,
                    language = lang,
                    dailyCount = dailyAiUsage.value
                ).collect { partial ->
                    finalReply = partial
                    _streamingAiText.value = partial
                }
                prefs.incrementDailyAiUsage(todayKey)

                if (finalReply.isNotBlank()) {
                    if (saveHistory) {
                        repository.addAiMessage(currentUserId, "model", finalReply, lang.code)
                    } else {
                        val aiMsg = AiChatMessage(
                            id = "local_m_${System.currentTimeMillis()}",
                            userId = currentUserId,
                            role = "model",
                            content = finalReply,
                            language = lang.code
                        )
                        _localChatMessages.value = _localChatMessages.value + aiMsg
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _chatError.value = e.localizedMessage ?: "VITA AI encountered an error"
            } finally {
                _streamingAiText.value = null
                _chatLoading.value = false
            }
        }
    }

    fun clearChatHistory() {
        viewModelScope.launch {
            _localChatMessages.value = emptyList()
            _chatError.value = null
            repository.clearAiMessages(currentUserId)
        }
    }

    fun generateWeeklyPlan() {
        viewModelScope.launch {
            _weeklyPlanLoading.value = true
            _weeklyPlanError.value = null
            try {
                val profile = (profileState.value as? UiState.Success)?.data
                val (plan, _) = aiService.generateWeeklyPlan(
                    profile = profile,
                    language = language.value,
                    dailyCount = dailyAiUsage.value
                )
                prefs.incrementDailyAiUsage(todayKey)
                val saveRes = repository.saveWeeklyPlan(currentUserId, plan)
                if (saveRes.isFailure) {
                    _weeklyPlanError.value = saveRes.exceptionOrNull()?.localizedMessage ?: "Failed to save weekly plan"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _weeklyPlanError.value = e.localizedMessage ?: "Failed to generate weekly plan"
            } finally {
                _weeklyPlanLoading.value = false
            }
        }
    }

    fun updateWeeklyDayEntry(plan: WeeklyWellnessPlan, dayIndex: Int, updated: WeeklyDayEntry) {
        viewModelScope.launch {
            val entries = parseWeeklyDays(plan.daysJson).toMutableList()
            if (dayIndex in entries.indices) {
                entries[dayIndex] = updated
                val jsonArr = JSONArray()
                entries.forEach { d ->
                    jsonArr.put(JSONObject().apply {
                        put("dayName", d.dayName)
                        put("breakfast", d.breakfast)
                        put("lunch", d.lunch)
                        put("dinner", d.dinner)
                        put("snack", d.snack)
                        put("activityIdea", d.activityIdea)
                        put("habitFocus", d.habitFocus)
                    })
                }
                repository.saveWeeklyPlan(currentUserId, plan.copy(daysJson = jsonArr.toString()))
            }
        }
    }

    fun parseWeeklyDays(daysJson: String): List<WeeklyDayEntry> = try {
        val arr = JSONArray(daysJson)
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            WeeklyDayEntry(
                dayName = o.optString("dayName", "Day ${i + 1}"),
                breakfast = o.optString("breakfast"),
                lunch = o.optString("lunch"),
                dinner = o.optString("dinner"),
                snack = o.optString("snack"),
                activityIdea = o.optString("activityIdea"),
                habitFocus = o.optString("habitFocus")
            )
        }
    } catch (_: Exception) {
        emptyList()
    }

    fun deleteWeeklyPlan(planId: String) {
        viewModelScope.launch {
            repository.deleteWeeklyPlan(currentUserId, planId)
        }
    }

    fun updateNotificationSettings(settings: NotificationSettings, context: Context? = null) {
        viewModelScope.launch {
            val res = repository.saveNotificationSettings(currentUserId, settings)
            if (context != null && res.isSuccess) {
                WellnessReminderScheduler.syncReminders(context.applicationContext, settings, language.value)
            }
        }
    }

    fun deleteAccountData(onDeleted: () -> Unit) {
        viewModelScope.launch {
            val res = repository.deleteAllUserData(currentUserId)
            if (res.isSuccess) {
                prefs.clearAll()
                onDeleted()
            } else {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to delete cloud data"
            }
        }
    }

    fun remainingDailyAiQuota(): Int = (DAILY_AI_LIMIT - dailyAiUsage.value).coerceAtLeast(0)
}
