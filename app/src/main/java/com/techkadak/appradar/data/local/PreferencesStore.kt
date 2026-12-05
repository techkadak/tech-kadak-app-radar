package com.techkadak.appradar.data.local

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.techkadak.appradar.BuildConfig
import com.techkadak.appradar.data.model.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "techkadak_appradar_prefs")

class PreferencesStore(private val context: Context) {

    private object Keys {
        val THEME_PRESET = stringPreferencesKey("theme_preset")
        val CUSTOM_ACCENT = longPreferencesKey("custom_accent_hex")
        val CUSTOM_BG = longPreferencesKey("custom_bg_hex")
        val CUSTOM_CARD_STYLE = stringPreferencesKey("custom_card_style")
        val CORNER_RADIUS = intPreferencesKey("corner_radius_dp")
        val CUSTOM_DARK_MODE = booleanPreferencesKey("custom_dark_mode")

        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val FOLLOW_POPUP_DISMISSED = booleanPreferencesKey("follow_popup_dismissed")
        val DISMISSED_CATALOG_VERSION = stringPreferencesKey("dismissed_catalog_version")
        val CATALOG_VERSION = stringPreferencesKey("catalog_version")

        val NOTIF_DAILY10 = booleanPreferencesKey("notif_daily10")
        val NOTIF_RELEASES = booleanPreferencesKey("notif_releases")
        val NOTIF_CATALOG = booleanPreferencesKey("notif_catalog")
        val NOTIF_SAVED = booleanPreferencesKey("notif_saved")
        val NOTIF_AI = booleanPreferencesKey("notif_ai")
        val NOTIF_FEATURED = booleanPreferencesKey("notif_featured")

        val PRIV_ANALYTICS = booleanPreferencesKey("priv_analytics")
        val PRIV_CRASH = booleanPreferencesKey("priv_crash")
        val PRIV_PERSONALIZE = booleanPreferencesKey("priv_personalize")

        val BACKEND_URL = stringPreferencesKey("backend_url")
        val USER_SIGNED_IN = booleanPreferencesKey("user_signed_in")
        val USER_UID = stringPreferencesKey("user_uid")
        val USER_NAME = stringPreferencesKey("user_name")
        val USER_EMAIL = stringPreferencesKey("user_email")
        val USER_PROVIDER = stringPreferencesKey("user_provider")

        val ADMIN_TOKEN = stringPreferencesKey("admin_token")
        val ADMIN_EMAIL = stringPreferencesKey("admin_email")
        val ADMIN_ROLE = stringPreferencesKey("admin_role")
    }

    val themeConfig: Flow<ThemeConfig> = context.dataStore.data.map { p ->
        val presetId = p[Keys.THEME_PRESET] ?: ThemePreset.TECH_KADAK_NEON.id
        val preset = ThemePreset.entries.find { it.id == presetId } ?: ThemePreset.TECH_KADAK_NEON
        val cardId = p[Keys.CUSTOM_CARD_STYLE] ?: CardStyle.OUTLINED.id
        val cardStyle = CardStyle.entries.find { it.id == cardId } ?: CardStyle.OUTLINED
        ThemeConfig(
            preset = preset,
            customAccentHex = p[Keys.CUSTOM_ACCENT] ?: 0xFF7CFF00,
            customBackgroundHex = p[Keys.CUSTOM_BG] ?: 0xFF060806,
            customCardStyle = cardStyle,
            cornerRadiusDp = p[Keys.CORNER_RADIUS] ?: 18,
            customDarkMode = p[Keys.CUSTOM_DARK_MODE] ?: true
        )
    }

    val onboardingDone: Flow<Boolean> = context.dataStore.data.map { it[Keys.ONBOARDING_DONE] ?: false }
    val followPopupDismissed: Flow<Boolean> = context.dataStore.data.map { it[Keys.FOLLOW_POPUP_DISMISSED] ?: false }
    val dismissedCatalogVersion: Flow<String> = context.dataStore.data.map { it[Keys.DISMISSED_CATALOG_VERSION] ?: "" }
    val catalogVersion: Flow<String> = context.dataStore.data.map { it[Keys.CATALOG_VERSION] ?: "2026.12.05.1" }
    val backendBaseUrl: Flow<String> = context.dataStore.data.map { it[Keys.BACKEND_URL] ?: BuildConfig.DEFAULT_API_BASE }

    val notificationPrefs: Flow<NotificationPrefs> = context.dataStore.data.map { p ->
        NotificationPrefs(
            daily10Enabled = p[Keys.NOTIF_DAILY10] ?: true,
            newReleasesEnabled = p[Keys.NOTIF_RELEASES] ?: true,
            catalogUpdatesEnabled = p[Keys.NOTIF_CATALOG] ?: true,
            savedAppUpdatesEnabled = p[Keys.NOTIF_SAVED] ?: true,
            aiRecsEnabled = p[Keys.NOTIF_AI] ?: false,
            featuredAppsEnabled = p[Keys.NOTIF_FEATURED] ?: false
        )
    }

    val privacyPrefs: Flow<PrivacyPrefs> = context.dataStore.data.map { p ->
        PrivacyPrefs(
            analyticsOptIn = p[Keys.PRIV_ANALYTICS] ?: false,
            crashReportsOptIn = p[Keys.PRIV_CRASH] ?: true,
            personalizeFromHistory = p[Keys.PRIV_PERSONALIZE] ?: true
        )
    }

    val userProfile: Flow<UserProfile> = context.dataStore.data.map { p ->
        UserProfile(
            isSignedIn = p[Keys.USER_SIGNED_IN] ?: false,
            uid = p[Keys.USER_UID] ?: "",
            displayName = p[Keys.USER_NAME] ?: "Guest Explorer",
            email = p[Keys.USER_EMAIL] ?: "",
            provider = p[Keys.USER_PROVIDER] ?: "guest"
        )
    }

    val adminSession: Flow<AdminSession> = context.dataStore.data.map { p ->
        val token = p[Keys.ADMIN_TOKEN] ?: ""
        AdminSession(
            token = token,
            email = p[Keys.ADMIN_EMAIL] ?: "",
            role = p[Keys.ADMIN_ROLE] ?: "",
            isAuthenticated = token.isNotBlank()
        )
    }

    suspend fun saveThemeConfig(config: ThemeConfig) {
        context.dataStore.edit { p ->
            p[Keys.THEME_PRESET] = config.preset.id
            p[Keys.CUSTOM_ACCENT] = config.customAccentHex
            p[Keys.CUSTOM_BG] = config.customBackgroundHex
            p[Keys.CUSTOM_CARD_STYLE] = config.customCardStyle.id
            p[Keys.CORNER_RADIUS] = config.cornerRadiusDp.coerceIn(6, 28)
            p[Keys.CUSTOM_DARK_MODE] = config.customDarkMode
        }
    }

    suspend fun setOnboardingDone(done: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_DONE] = done }
    }

    suspend fun setFollowPopupDismissed(dismissed: Boolean) {
        context.dataStore.edit { it[Keys.FOLLOW_POPUP_DISMISSED] = dismissed }
    }

    suspend fun setDismissedCatalogVersion(version: String) {
        context.dataStore.edit { it[Keys.DISMISSED_CATALOG_VERSION] = version }
    }

    suspend fun setCatalogVersion(version: String) {
        context.dataStore.edit { it[Keys.CATALOG_VERSION] = version }
    }

    suspend fun saveNotificationPrefs(prefs: NotificationPrefs) {
        context.dataStore.edit { p ->
            p[Keys.NOTIF_DAILY10] = prefs.daily10Enabled
            p[Keys.NOTIF_RELEASES] = prefs.newReleasesEnabled
            p[Keys.NOTIF_CATALOG] = prefs.catalogUpdatesEnabled
            p[Keys.NOTIF_SAVED] = prefs.savedAppUpdatesEnabled
            p[Keys.NOTIF_AI] = prefs.aiRecsEnabled
            p[Keys.NOTIF_FEATURED] = prefs.featuredAppsEnabled
        }
    }

    suspend fun savePrivacyPrefs(prefs: PrivacyPrefs) {
        context.dataStore.edit { p ->
            p[Keys.PRIV_ANALYTICS] = prefs.analyticsOptIn
            p[Keys.PRIV_CRASH] = prefs.crashReportsOptIn
            p[Keys.PRIV_PERSONALIZE] = prefs.personalizeFromHistory
        }
    }

    suspend fun setBackendUrl(url: String) {
        context.dataStore.edit { it[Keys.BACKEND_URL] = url.trim().trimEnd('/') }
    }

    suspend fun saveUserProfile(profile: UserProfile) {
        context.dataStore.edit { p ->
            p[Keys.USER_SIGNED_IN] = profile.isSignedIn
            p[Keys.USER_UID] = profile.uid
            p[Keys.USER_NAME] = profile.displayName
            p[Keys.USER_EMAIL] = profile.email
            p[Keys.USER_PROVIDER] = profile.provider
        }
    }

    suspend fun saveAdminSession(session: AdminSession) {
        context.dataStore.edit { p ->
            p[Keys.ADMIN_TOKEN] = session.token
            p[Keys.ADMIN_EMAIL] = session.email
            p[Keys.ADMIN_ROLE] = session.role
        }
    }

    suspend fun clearAllUserData() {
        context.dataStore.edit { p ->
            p[Keys.USER_SIGNED_IN] = false
            p[Keys.USER_UID] = ""
            p[Keys.USER_NAME] = "Guest Explorer"
            p[Keys.USER_EMAIL] = ""
            p[Keys.USER_PROVIDER] = "guest"
            p[Keys.ADMIN_TOKEN] = ""
            p[Keys.ADMIN_EMAIL] = ""
            p[Keys.ADMIN_ROLE] = ""
        }
    }
}
