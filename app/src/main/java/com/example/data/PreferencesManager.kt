package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.studyPrefsDataStore by preferencesDataStore(name = "ai_study_guru_prefs")

class PreferencesManager(private val context: Context) {
    private object Keys {
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val PREFERRED_LANGUAGE = stringPreferencesKey("preferred_language")
    }

    val onboardingDone: Flow<Boolean> = context.studyPrefsDataStore.data.map { prefs ->
        prefs[Keys.ONBOARDING_DONE] ?: false
    }

    val darkMode: Flow<Boolean> = context.studyPrefsDataStore.data.map { prefs ->
        prefs[Keys.DARK_MODE] ?: false
    }

    val preferredLanguage: Flow<AppLanguage> = context.studyPrefsDataStore.data.map { prefs ->
        AppLanguage.fromRaw(prefs[Keys.PREFERRED_LANGUAGE])
    }

    suspend fun setOnboardingDone(done: Boolean) {
        context.studyPrefsDataStore.edit { it[Keys.ONBOARDING_DONE] = done }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.studyPrefsDataStore.edit { it[Keys.DARK_MODE] = enabled }
    }

    suspend fun setPreferredLanguage(language: AppLanguage) {
        context.studyPrefsDataStore.edit { it[Keys.PREFERRED_LANGUAGE] = language.name }
    }
}
