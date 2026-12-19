package com.hingoli.hub.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "app_settings")

enum class AppLanguage(val code: String, val displayName: String) {
    ENGLISH("en", "ENGLISH"),
    MARATHI("mr", "मराठी")
}

enum class ThemeMode {
    LIGHT, DARK, SYSTEM
}

enum class AppUserMode(val code: String) {
    GENERAL("general"),
    ADMIN("admin")
}

enum class AdminProviderRole(
    val code: String,
    val titleMr: String,
    val titleEn: String,
    val subtitleMr: String,
    val subtitleEn: String
) {
    BUSINESS("business", "व्यवसाय / ट्रॅव्हल्स (Business)", "Business / Agency", "टूर्स अँड ट्रॅव्हल्स, कंपन्या व डीलर्स", "Travel agencies & registered companies"),
    SERVICE("service", "सेवा तज्ञ (Service)", "Service Provider", "इलेक्ट्रिशियन, प्लंबर, AC, डॉक्टर व कारागीर", "Electricians, plumbers & technicians"),
    SHOP("shop", "दुकान / विक्रेता (Shop)", "Shop Seller", "किराणा, मोबाईल, इलेक्ट्रॉनिक्स व उत्पादने", "Product inventory & online orders"),
    AUTO("auto", "ऑटो चालक (Auto Driver)", "Auto Driver", "शहरातील प्रवासी ऑटो राईड विनंत्या", "City auto rickshaw rides"),
    CAR("car", "कार चालक (Car Driver)", "Car Driver", "लोकल कॅब व आउटस्टेशन भाडे", "Local & outstation cab rides")
}

@Singleton
class SettingsManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        private val LANGUAGE_KEY = stringPreferencesKey("app_language")
        private val DARK_MODE_KEY = booleanPreferencesKey("dark_mode")
        private val USE_SYSTEM_THEME_KEY = booleanPreferencesKey("use_system_theme")
        private val USER_MODE_KEY = stringPreferencesKey("app_user_mode")
        private val ADMIN_ROLE_KEY = stringPreferencesKey("admin_provider_role")
    }
    
    val languageFlow: Flow<AppLanguage> = context.settingsDataStore.data.map { preferences ->
        val code = preferences[LANGUAGE_KEY] ?: AppLanguage.MARATHI.code  // Default to Marathi
        AppLanguage.entries.find { it.code == code } ?: AppLanguage.MARATHI
    }
    
    val isDarkModeFlow: Flow<Boolean> = context.settingsDataStore.data.map { preferences ->
        preferences[DARK_MODE_KEY] ?: false
    }
    
    val useSystemThemeFlow: Flow<Boolean> = context.settingsDataStore.data.map { preferences ->
        preferences[USE_SYSTEM_THEME_KEY] ?: true
    }

    val isAdminModeFlow: Flow<Boolean> = context.settingsDataStore.data.map { preferences ->
        (preferences[USER_MODE_KEY] ?: AppUserMode.GENERAL.code) == AppUserMode.ADMIN.code
    }

    val adminRoleFlow: Flow<AdminProviderRole> = context.settingsDataStore.data.map { preferences ->
        val code = preferences[ADMIN_ROLE_KEY] ?: AdminProviderRole.BUSINESS.code
        AdminProviderRole.entries.find { it.code == code } ?: AdminProviderRole.BUSINESS
    }
    
    suspend fun setLanguage(language: AppLanguage) {
        context.settingsDataStore.edit { preferences ->
            preferences[LANGUAGE_KEY] = language.code
        }
    }
    
    suspend fun setDarkMode(enabled: Boolean) {
        context.settingsDataStore.edit { preferences ->
            preferences[DARK_MODE_KEY] = enabled
            preferences[USE_SYSTEM_THEME_KEY] = false
        }
    }
    
    suspend fun setUseSystemTheme(enabled: Boolean) {
        context.settingsDataStore.edit { preferences ->
            preferences[USE_SYSTEM_THEME_KEY] = enabled
        }
    }

    suspend fun setAdminMode(enabled: Boolean) {
        context.settingsDataStore.edit { preferences ->
            preferences[USER_MODE_KEY] = if (enabled) AppUserMode.ADMIN.code else AppUserMode.GENERAL.code
        }
    }

    suspend fun setAdminProviderRole(role: AdminProviderRole) {
        context.settingsDataStore.edit { preferences ->
            preferences[ADMIN_ROLE_KEY] = role.code
        }
    }
}
