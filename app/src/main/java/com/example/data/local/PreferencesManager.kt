package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.i18n.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "andamitra_prefs")

data class UserPrefs(
    val language: AppLanguage = AppLanguage.HINGLISH,
    val onboardingCompleted: Boolean = false,
    val farmName: String = "My Layer Farm",
    val ownerName: String = "",
    val mpin: String = "",
    val mpinEnabled: Boolean = true,
    val optionalGeminiKeyNote: String = "",
    val googleLinked: Boolean = false
)

class PreferencesManager(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val FARM_NAME = stringPreferencesKey("farm_name")
        val OWNER_NAME = stringPreferencesKey("owner_name")
        val MPIN = stringPreferencesKey("mpin")
        val MPIN_ENABLED = booleanPreferencesKey("mpin_enabled")
        val OPTIONAL_GEMINI_KEY_NOTE = stringPreferencesKey("optional_gemini_key_note")
        val GOOGLE_LINKED = booleanPreferencesKey("google_linked")
    }

    val prefsFlow: Flow<UserPrefs> = context.dataStore.data.map { prefs ->
        val langCode = prefs[Keys.LANGUAGE] ?: AppLanguage.HINGLISH.code
        val lang = AppLanguage.entries.firstOrNull { it.code == langCode } ?: AppLanguage.HINGLISH
        UserPrefs(
            language = lang,
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            farmName = prefs[Keys.FARM_NAME] ?: "My Layer Farm",
            ownerName = prefs[Keys.OWNER_NAME] ?: "",
            mpin = prefs[Keys.MPIN] ?: "",
            mpinEnabled = prefs[Keys.MPIN_ENABLED] ?: true,
            optionalGeminiKeyNote = prefs[Keys.OPTIONAL_GEMINI_KEY_NOTE] ?: "",
            googleLinked = prefs[Keys.GOOGLE_LINKED] ?: false
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setFarmProfile(farmName: String, ownerName: String) {
        context.dataStore.edit {
            it[Keys.FARM_NAME] = farmName.ifBlank { "My Layer Farm" }
            it[Keys.OWNER_NAME] = ownerName.trim()
        }
    }

    suspend fun setGoogleLinked(linked: Boolean) {
        context.dataStore.edit { it[Keys.GOOGLE_LINKED] = linked }
    }

    suspend fun setMpinAndCompleteOnboarding(mpin: String) {
        context.dataStore.edit {
            it[Keys.MPIN] = mpin
            it[Keys.MPIN_ENABLED] = true
            it[Keys.ONBOARDING_COMPLETED] = true
        }
    }

    suspend fun updateMpin(mpin: String, enabled: Boolean) {
        context.dataStore.edit {
            it[Keys.MPIN] = mpin
            it[Keys.MPIN_ENABLED] = enabled
        }
    }

    suspend fun setOptionalGeminiKeyNote(note: String) {
        context.dataStore.edit { it[Keys.OPTIONAL_GEMINI_KEY_NOTE] = note.trim() }
    }
}
