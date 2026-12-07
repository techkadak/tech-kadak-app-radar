package com.techkadak.appradar

import com.techkadak.appradar.data.model.AppCategories
import com.techkadak.appradar.data.model.AppEntry
import com.techkadak.appradar.data.model.ThemePreset
import com.techkadak.appradar.data.repository.AppRadarRepository
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class AppRadarUnitTests {

    @Test
    fun all20RequiredCategoriesPresent() {
        assertEquals(24, AppCategories.ALL.size)
        assertTrue(AppCategories.ALL.contains("AI Applications"))
        assertTrue(AppCategories.ALL.contains("Termux Tools"))
        assertTrue(AppCategories.ALL.contains("Offline Applications"))
        assertTrue(AppCategories.ALL.contains("Hidden Gems"))
        assertTrue(AppCategories.ALL.contains("Game Mods"))
        assertTrue(AppCategories.ALL.contains("Mods & Tweaks"))
        assertTrue(AppCategories.ALL.contains("System Toolkit"))
        assertTrue(AppCategories.ALL.contains("Utilities"))
    }

    @Test
    fun all7ThemesDefined() {
        assertEquals(14, ThemePreset.entries.size)
        assertEquals(ThemePreset.LIQUID_GLASS, ThemePreset.entries.first())
        assertEquals(ThemePreset.CUSTOM, ThemePreset.entries.last())
    }

    @Test
    fun semanticVersionComparisonWorks() {
        assertTrue(AppRadarRepository.isNewerVersion("v2.1.0", "2.0.9"))
        assertTrue(AppRadarRepository.isNewerVersion("1.19.0", "1.18.4"))
        assertFalse(AppRadarRepository.isNewerVersion("1.5.0", "1.5.0"))
        assertFalse(AppRadarRepository.isNewerVersion("1.4.9", "1.5.0"))
    }

    @Test
    fun byteFormattingHonestAndAccurate() {
        assertEquals("Official Source", AppRadarRepository.formatBytes(0L))
        assertEquals("512 KB", AppRadarRepository.formatBytes(512 * 1024L))
        assertEquals("16.0 MB", AppRadarRepository.formatBytes(16 * 1024 * 1024L))
    }

    @Test
    fun seedCatalogJsonIsValidAndHasZeroFabricatedRatings() {
        val seedFile = File("src/main/assets/catalog_seed.json")
        assertTrue("catalog_seed.json must exist", seedFile.exists())
        val root = JSONObject(seedFile.readText())
        val apps = root.getJSONArray("apps")
        assertTrue("Expected at least 24 verified apps", apps.length() >= 24)
        for (i in 0 until apps.length()) {
            val a = apps.getJSONObject(i)
            assertTrue(a.getString("name").isNotBlank())
            assertTrue(a.getString("githubUrl").startsWith("https://github.com/"))
            assertEquals("Ratings must start honest at 0 before user reviews", 0, a.getInt("reviewCount"))
        }
        val daily = root.getJSONArray("dailyCollections")
        assertTrue("Expected Daily 10 archive", daily.length() >= 2)
        val firstDayIds = daily.getJSONObject(0).getJSONArray("appIds")
        assertEquals(10, firstDayIds.length())
    }

    @Test
    fun localAiMatcherReturnsRelevantOfflineApps() {
        val sample = listOf(
            AppEntry(
                id = "pocketpal", name = "PocketPal AI", packageName = "com.pocketpalai",
                developer = "a-ghorbani", repoFullName = "a-ghorbani/pocketpal-ai", iconUrl = "",
                shortDescription = "Run local offline AI LLMs on Android", description = "Offline LLM",
                category = "AI Applications", isOfflineCapable = true, githubStars = 10000
            ),
            AppEntry(
                id = "cromite", name = "Cromite Browser", packageName = "org.cromite.cromite",
                developer = "uazo", repoFullName = "uazo/cromite", iconUrl = "",
                shortDescription = "Privacy Chromium browser", description = "Browser",
                category = "Browsers", isOfflineCapable = false, githubStars = 8500
            )
        )
        val res = AppRadarRepository.matchCatalogLocally("suggest free offline AI apps", sample, emptyList())
        assertTrue(res.items.isNotEmpty())
        assertEquals("pocketpal", res.items.first().app.id)
    }
}
