package com.techkadak.appradar.data.calx

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.MessageDigest

private val Context.calxDataStore by preferencesDataStore(name = "calx_prefs")

data class CalxHistoryEntry(
    val id: Long = System.currentTimeMillis(),
    val expression: String = "",
    val result: String = "",
    val mode: String = "basic", // basic | scientific | programmer
    val favourite: Boolean = false,
    val note: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

data class CalxThemePrefs(
    val useDark: Boolean = true,
    val accentHex: Long = 0xFF00CBA5,
    val backgroundHex: Long = 0xFF191B25
)

data class VaultMeta(
    val id: String = "",
    val name: String = "",
    val type: String = "image", // image | video | note
    val sizeBytes: Long = 0L,
    val createdAt: Long = System.currentTimeMillis(),
    val album: String = "default"
)

object CalxPrefs {
    private val gson = Gson()

    private object Keys {
        val HISTORY = stringPreferencesKey("calx_history")
        val THEME_DARK = booleanPreferencesKey("calx_theme_dark")
        val THEME_ACCENT = longPreferencesKey("calx_theme_accent")
        val THEME_BG = longPreferencesKey("calx_theme_bg")
        val PIN_HASH = stringPreferencesKey("calx_pin_hash")
        val PIN_SALT = stringPreferencesKey("calx_pin_salt")
        val VAULT_READY = booleanPreferencesKey("calx_vault_ready")
        val VAULT_META = stringPreferencesKey("calx_vault_meta")
        val NOTES = stringPreferencesKey("calx_notes")
        val VAULT_AUTOLOCK_SEC = longPreferencesKey("calx_vault_autolock_sec")
    }

    fun hashPin(pin: String, salt: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        val input = "$pin::$salt"
        return md.digest(input.toByteArray()).joinToString("") { "%02x".format(it) }
    }

    fun newSalt(): String = (0 until 16).map { ('a'..'z').random() }.joinToString("")

    val history: Flow<List<CalxHistoryEntry>> = calxDataStore.data.map { p ->
        val raw = p[Keys.HISTORY] ?: "[]"
        try {
            val type = object : TypeToken<List<CalxHistoryEntry>>() {}.type
            gson.fromJson<List<CalxHistoryEntry>>(raw, type) ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun saveHistory(entries: List<CalxHistoryEntry>) {
        calxDataStore.edit { it[Keys.HISTORY] = gson.toJson(entries) }
    }

    val theme: Flow<CalxThemePrefs> = calxDataStore.data.map { p ->
        CalxThemePrefs(
            useDark = p[Keys.THEME_DARK] ?: true,
            accentHex = p[Keys.THEME_ACCENT] ?: 0xFF00CBA5,
            backgroundHex = p[Keys.THEME_BG] ?: 0xFF191B25
        )
    }

    suspend fun saveTheme(t: CalxThemePrefs) {
        calxDataStore.edit { p ->
            p[Keys.THEME_DARK] = t.useDark
            p[Keys.THEME_ACCENT] = t.accentHex
            p[Keys.THEME_BG] = t.backgroundHex
        }
    }

    val pinConfigured: Flow<Boolean> = calxDataStore.data.map { p ->
        !(p[Keys.PIN_HASH].isNullOrBlank())
    }

    val vaultReady: Flow<Boolean> = calxDataStore.data.map { it[Keys.VAULT_READY] ?: false }

    suspend fun configurePin(pin: String) {
        val salt = newSalt()
        calxDataStore.edit { p ->
            p[Keys.PIN_SALT] = salt
            p[Keys.PIN_HASH] = hashPin(pin, salt)
            p[Keys.VAULT_READY] = true
        }
    }

    suspend fun verifyPin(pin: String): Boolean {
        val salt = calxDataStore.data.first()[Keys.PIN_SALT] ?: return false
        val hash = calxDataStore.data.first()[Keys.PIN_HASH] ?: return false
        return hashPin(pin, salt) == hash
    }

    val vaultMeta: Flow<List<VaultMeta>> = calxDataStore.data.map { p ->
        val raw = p[Keys.VAULT_META] ?: "[]"
        try {
            val type = object : TypeToken<List<VaultMeta>>() {}.type
            gson.fromJson<List<VaultMeta>>(raw, type) ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    val notes: Flow<String> = calxDataStore.data.map { it[Keys.NOTES] ?: "" }

    suspend fun saveNotes(text: String) {
        calxDataStore.edit { it[Keys.NOTES] = text }
    }

    suspend fun saveVaultMeta(list: List<VaultMeta>) {
        calxDataStore.edit { it[Keys.VAULT_META] = gson.toJson(list) }
    }

    val autolockSec: Flow<Long> = calxDataStore.data.map { it[Keys.VAULT_AUTOLOCK_SEC] ?: 60L }

    suspend fun setAutolockSec(sec: Long) {
        calxDataStore.edit { it[Keys.VAULT_AUTOLOCK_SEC] = sec }
    }
}
