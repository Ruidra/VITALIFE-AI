package com.example.core

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "vitalife_prefs")

enum class AppLanguage(val code: String) {
    EN("en"),
    BN("bn");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: EN
    }
}

enum class ThemeMode(val key: String) {
    SYSTEM("system"),
    DARK("dark"),
    LIGHT("light");

    companion object {
        fun fromKey(key: String?): ThemeMode =
            entries.firstOrNull { it.key == key } ?: DARK
    }
}

class PreferencesStore(private val context: Context) {
    private val keyLanguage = stringPreferencesKey("language_code")
    private val keyTheme = stringPreferencesKey("theme_mode")
    private val keyAiUsageDate = stringPreferencesKey("ai_usage_date")
    private val keyAiUsageCount = intPreferencesKey("ai_usage_count")

    val languageFlow: Flow<AppLanguage> = context.dataStore.data.map { prefs ->
        AppLanguage.fromCode(prefs[keyLanguage])
    }

    val themeModeFlow: Flow<ThemeMode> = context.dataStore.data.map { prefs ->
        ThemeMode.fromKey(prefs[keyTheme])
    }

    val dailyAiUsageFlow: Flow<Pair<String, Int>> = context.dataStore.data.map { prefs ->
        (prefs[keyAiUsageDate] ?: "") to (prefs[keyAiUsageCount] ?: 0)
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[keyLanguage] = language.code }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[keyTheme] = mode.key }
    }

    suspend fun incrementDailyAiUsage(dateKey: String) {
        context.dataStore.edit { prefs ->
            val currentDate = prefs[keyAiUsageDate] ?: ""
            val currentCount = if (currentDate == dateKey) (prefs[keyAiUsageCount] ?: 0) else 0
            prefs[keyAiUsageDate] = dateKey
            prefs[keyAiUsageCount] = currentCount + 1
        }
    }

    suspend fun clearAll() {
        context.dataStore.edit { it.clear() }
    }
}
