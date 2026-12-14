package com.example.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ThemePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.focusDataStore by preferencesDataStore(name = "focusflow_prefs")

class ThemePreferencesRepository(private val context: Context) {
    private val themeKey = stringPreferencesKey("theme_preference")
    private val localDailyGoalKey = longPreferencesKey("local_daily_goal_minutes")
    private val localNotepadKey = stringPreferencesKey("local_notepad_text")

    val themePreference: Flow<ThemePreference> = context.focusDataStore.data.map { prefs ->
        val raw = prefs[themeKey]
        ThemePreference.entries.firstOrNull { it.name == raw } ?: ThemePreference.SYSTEM
    }

    val localDailyGoalMinutes: Flow<Long> = context.focusDataStore.data.map { prefs ->
        (prefs[localDailyGoalKey] ?: 120L).coerceIn(10L, 720L)
    }

    val localNotepadText: Flow<String> = context.focusDataStore.data.map { prefs ->
        prefs[localNotepadKey] ?: ""
    }

    suspend fun setThemePreference(preference: ThemePreference) {
        context.focusDataStore.edit { prefs ->
            prefs[themeKey] = preference.name
        }
    }

    suspend fun setLocalDailyGoalMinutes(minutes: Long) {
        context.focusDataStore.edit { prefs ->
            prefs[localDailyGoalKey] = minutes.coerceIn(10L, 720L)
        }
    }

    suspend fun setLocalNotepadText(text: String) {
        context.focusDataStore.edit { prefs ->
            prefs[localNotepadKey] = text.take(4000)
        }
    }
}
