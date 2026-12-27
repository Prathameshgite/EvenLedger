package com.evenledger.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.evenledger.app.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "evenledger_prefs")

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val useDynamicColor: Boolean = false,
    val defaultCurrencyCode: String = "INR",
    val proUnlocked: Boolean = false,
    val freePdfExportsUsed: Int = 0,
    val sampleDataPromptDismissed: Boolean = false
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("use_dynamic_color")
        val DEFAULT_CURRENCY = stringPreferencesKey("default_currency")
        val PRO_UNLOCKED = booleanPreferencesKey("pro_unlocked")
        val FREE_PDF_EXPORTS_USED = intPreferencesKey("free_pdf_exports_used")
        val SAMPLE_PROMPT_DISMISSED = booleanPreferencesKey("sample_prompt_dismissed")
    }

    val preferences: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val themeMode = prefs[Keys.THEME_MODE]?.let { raw ->
            runCatching { ThemeMode.valueOf(raw) }.getOrNull()
        } ?: ThemeMode.SYSTEM

        UserPreferences(
            themeMode = themeMode,
            useDynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: false,
            defaultCurrencyCode = prefs[Keys.DEFAULT_CURRENCY] ?: "INR",
            proUnlocked = prefs[Keys.PRO_UNLOCKED] ?: false,
            freePdfExportsUsed = prefs[Keys.FREE_PDF_EXPORTS_USED] ?: 0,
            sampleDataPromptDismissed = prefs[Keys.SAMPLE_PROMPT_DISMISSED] ?: false
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setUseDynamicColor(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    }

    suspend fun setDefaultCurrency(code: String) {
        context.dataStore.edit { it[Keys.DEFAULT_CURRENCY] = code.uppercase() }
    }

    suspend fun setProUnlocked(unlocked: Boolean) {
        context.dataStore.edit { it[Keys.PRO_UNLOCKED] = unlocked }
    }

    suspend fun incrementFreePdfExportsUsed() {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.FREE_PDF_EXPORTS_USED] ?: 0
            prefs[Keys.FREE_PDF_EXPORTS_USED] = current + 1
        }
    }

    suspend fun setSampleDataPromptDismissed(dismissed: Boolean) {
        context.dataStore.edit { it[Keys.SAMPLE_PROMPT_DISMISSED] = dismissed }
    }
}
