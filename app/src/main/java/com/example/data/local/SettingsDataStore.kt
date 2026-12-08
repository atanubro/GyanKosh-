package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.UserRole
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.quizSettingsDataStore by preferencesDataStore(name = "quizarena_settings")

data class AppSettings(
    val darkTheme: Boolean = true,
    val uiLanguage: String = "en",
    val questionLanguage: String = "en",
    val sfxEnabled: Boolean = true,
    val bgMusicEnabled: Boolean = true,
    val role: UserRole = UserRole.PARTICIPANT,
    val autoCloudSync: Boolean = true
)

class SettingsDataStore(private val context: Context) {
    private object Keys {
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val UI_LANGUAGE = stringPreferencesKey("ui_language")
        val QUESTION_LANGUAGE = stringPreferencesKey("question_language")
        val SFX_ENABLED = booleanPreferencesKey("sfx_enabled")
        val BG_MUSIC_ENABLED = booleanPreferencesKey("bg_music_enabled")
        val ROLE = stringPreferencesKey("user_role")
        val AUTO_CLOUD_SYNC = booleanPreferencesKey("auto_cloud_sync")
    }

    val settingsFlow: Flow<AppSettings> = context.quizSettingsDataStore.data.map { prefs ->
        AppSettings(
            darkTheme = prefs[Keys.DARK_THEME] ?: true,
            uiLanguage = prefs[Keys.UI_LANGUAGE] ?: "en",
            questionLanguage = prefs[Keys.QUESTION_LANGUAGE] ?: "en",
            sfxEnabled = prefs[Keys.SFX_ENABLED] ?: true,
            bgMusicEnabled = prefs[Keys.BG_MUSIC_ENABLED] ?: true,
            role = UserRole.fromName(prefs[Keys.ROLE]),
            autoCloudSync = prefs[Keys.AUTO_CLOUD_SYNC] ?: true
        )
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.quizSettingsDataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setUiLanguage(code: String) {
        context.quizSettingsDataStore.edit { it[Keys.UI_LANGUAGE] = code }
    }

    suspend fun setQuestionLanguage(code: String) {
        context.quizSettingsDataStore.edit { it[Keys.QUESTION_LANGUAGE] = code }
    }

    suspend fun setSfxEnabled(enabled: Boolean) {
        context.quizSettingsDataStore.edit { it[Keys.SFX_ENABLED] = enabled }
    }

    suspend fun setBgMusicEnabled(enabled: Boolean) {
        context.quizSettingsDataStore.edit { it[Keys.BG_MUSIC_ENABLED] = enabled }
    }

    suspend fun setRole(role: UserRole) {
        context.quizSettingsDataStore.edit { it[Keys.ROLE] = role.name }
    }

    suspend fun setAutoCloudSync(enabled: Boolean) {
        context.quizSettingsDataStore.edit { it[Keys.AUTO_CLOUD_SYNC] = enabled }
    }
}
