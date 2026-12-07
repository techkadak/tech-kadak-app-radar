package com.techkadak.appradar.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

object AppCategories {
    val ALL: List<String> = listOf(
        "AI Applications",
        "AI Tools",
        "Productivity",
        "Android Customization",
        "Privacy & Security",
        "Open Source",
        "Gaming Tools",
        "Photography",
        "Video Editing",
        "Audio Tools",
        "File Managers",
        "Browsers",
        "Communication",
        "Education",
        "Developer Tools",
        "Termux Tools",
        "Automation",
        "Personalization",
        "Offline Applications",
        "Hidden Gems"
    )
}

enum class ThemePreset(val id: String, val displayName: String, val subtitle: String) {
    TECH_KADAK_NEON("neon", "TECH KADAK Neon", "Signature black & electric neon lime"),
    PURE_BLACK_AMOLED("amoled", "Pure Black AMOLED", "True #000000 battery-saving OLED dark"),
    DARK_GLASS("dark_glass", "Dark Glass", "Frosted obsidian panels with subtle lime glow"),
    LIGHT_PREMIUM("light_premium", "Light Premium", "Crisp white cards with high-contrast accents"),
    MIDNIGHT_PURPLE("midnight_purple", "Midnight Purple", "Deep indigo twilight with violet highlights"),
    OCEAN_BLUE("ocean_blue", "Ocean Blue", "Abyssal navy with electric cyan accents"),
    CYBERPUNK_PULSE("cyberpunk_pulse", "Cyberpunk Pulse", "Neon magenta & cyan on deep noir"),
    RETRO_SUNSET("retro_sunset", "Retro Sunset", "Warm orange-pink gradients, cozy light"),
    FOREST_CALM("forest_calm", "Forest Calm", "Soft natural greens, relaxed dark"),
    ROSE_QUARTZ("rose_quartz", "Rose Quartz", "Gentle blush pink with soft contrast"),
    CUSTOM("custom", "Custom Theme", "Your own accent, surface, cards & corners")
}

enum class CardStyle(val id: String, val label: String) {
    ELEVATED("elevated", "Elevated Depth"),
    OUTLINED("outlined", "Neon Outlined"),
    FLAT("flat", "Minimal Flat"),
    GLASS("glass", "Frosted Glass")
}

data class ThemeConfig(
    val preset: ThemePreset = ThemePreset.TECH_KADAK_NEON,
    val customAccentHex: Long = 0xFF7CFF00,
    val customBackgroundHex: Long = 0xFF060806,
    val customCardStyle: CardStyle = CardStyle.OUTLINED,
    val cornerRadiusDp: Int = 18,
    val customDarkMode: Boolean = true
)

data class NotificationPrefs(
    val daily10Enabled: Boolean = true,
    val newReleasesEnabled: Boolean = true,
    val catalogUpdatesEnabled: Boolean = true,
    val savedAppUpdatesEnabled: Boolean = true,
    val aiRecsEnabled: Boolean = false,
    val featuredAppsEnabled: Boolean = false
)

data class PrivacyPrefs(
    val analyticsOptIn: Boolean = false,
    val crashReportsOptIn: Boolean = true,
    val personalizeFromHistory: Boolean = true
)

@Entity(tableName = "apps")
data class AppEntry(
    @PrimaryKey val id: String,
    val name: String,
    val packageName: String,
    val developer: String,
    val repoFullName: String,
    val iconUrl: String,
    val shortDescription: String,
    val description: String,
    val category: String,
    val tagsJson: String = "[]",
    val sourceType: String = "GitHub",
    val license: String = "Open Source",
    val version: String = "1.0.0",
    val releaseDate: String = "",
    val updatedAt: String = "",
    val apkSizeBytes: Long = 0L,
    val apkFileName: String = "",
    val apkDownloadUrl: String = "",
    val sha256: String = "",
    val minAndroidSdk: Int = 24,
    val githubStars: Int = 0,
    val officialWebsite: String = "",
    val githubUrl: String = "",
    val fdroidUrl: String = "",
    val screenshotsJson: String = "[]",
    val permissionsJson: String = "[]",
    val changelog: String = "",
    val featuresJson: String = "[]",
    val prosJson: String = "[]",
    val consJson: String = "[]",
    val isFeatured: Boolean = false,
    val isEditorChoice: Boolean = false,
    val isOfflineCapable: Boolean = false,
    val isFree: Boolean = true,
    val averageRating: Float = 0f,
    val reviewCount: Int = 0
)

@Entity(tableName = "daily_collections")
data class DailyCollectionEntity(
    @PrimaryKey val date: String,
    val title: String,
    val publishedAt: String,
    val timezone: String,
    val appIdsJson: String
)

@Entity(tableName = "downloads")
data class DownloadRecord(
    @PrimaryKey val id: String,
    val appId: String,
    val appName: String,
    val packageName: String,
    val version: String,
    val fileName: String,
    val downloadUrl: String,
    val localPath: String,
    val totalBytes: Long,
    val downloadedBytes: Long,
    val expectedSha256: String = "",
    val actualSha256: String = "",
    val sha256Verified: Boolean? = null,
    val status: String, // QUEUED, DOWNLOADING, PAUSED, COMPLETED, FAILED, CANCELED, INSTALL_PROMPTED
    val errorMessage: String = "",
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "reviews")
data class ReviewEntity(
    @PrimaryKey val id: String,
    val appId: String,
    val authorId: String,
    val authorName: String,
    val rating: Int,
    val comment: String,
    val helpfulCount: Int = 0,
    val reported: Boolean = false,
    val syncedToCloud: Boolean = false,
    val createdAt: String,
    val updatedAt: String
)

@Entity(tableName = "search_history")
data class SearchHistoryEntity(
    @PrimaryKey val query: String,
    val timestampMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "saved_apps")
data class SavedAppEntity(
    @PrimaryKey val appId: String,
    val savedAtMs: Long = System.currentTimeMillis()
)

data class UserProfile(
    val isSignedIn: Boolean = false,
    val uid: String = "",
    val displayName: String = "Guest Explorer",
    val email: String = "",
    val provider: String = "guest" // guest, email, google
)

data class InstalledAppComparison(
    val app: AppEntry,
    val installedVersion: String?,
    val isInstalled: Boolean,
    val hasUpdate: Boolean
)

data class GitHubReleaseInfo(
    val repoFullName: String,
    val tagName: String,
    val releaseName: String,
    val publishedAt: String,
    val body: String,
    val apkName: String,
    val apkUrl: String,
    val apkSizeBytes: Long,
    val htmlUrl: String
)

data class AiRecommendationItem(
    val app: AppEntry,
    val reason: String,
    val matchScore: Int
)

data class AiQueryResult(
    val query: String,
    val summary: String,
    val sourceMode: String, // "backend_ai" or "local_catalog_fallback"
    val items: List<AiRecommendationItem>,
    val note: String = ""
)

data class CatalogUpdateInfo(
    val currentVersion: String,
    val latestVersion: String,
    val hasUpdate: Boolean,
    val summary: String = ""
)

data class AdminSession(
    val token: String = "",
    val email: String = "",
    val role: String = "",
    val isAuthenticated: Boolean = false
)

data class AdminMetrics(
    val registeredUsers: Int = 0,
    val dailyActiveUsers: Int = 0,
    val catalogApps: Int = 0,
    val publishedToday: Int = 0,
    val appPageViews: Int = 0,
    val downloadRequests: Int = 0,
    val reviewCount: Int = 0,
    val aiRequests: Int = 0,
    val backendStatus: String = "unknown",
    val databaseDriver: String = "unknown"
)

data class AdminAiConfig(
    val enabled: Boolean = false,
    val providerName: String = "OpenAI-Compatible",
    val providerType: String = "openai_compatible", // openai_compatible | gemini
    val baseUrl: String = "https://api.openai.com/v1",
    val hasApiKey: Boolean = false,
    val modelName: String = "",
    val customHeadersJson: String = "{}",
    val temperature: Float = 0.4f,
    val maxTokens: Int = 700,
    val systemPrompt: String = "You are TechKadak App Radar AI. Recommend ONLY verified Android apps from the provided catalog with clear reasons, honest limitations, and official sources.",
    val connectionStatus: String = "Not configured",
    val availableModels: List<String> = emptyList()
)

data class ModerationReportItem(
    val id: String,
    val targetType: String,
    val targetId: String,
    val reason: String,
    val status: String,
    val createdAt: String
)
