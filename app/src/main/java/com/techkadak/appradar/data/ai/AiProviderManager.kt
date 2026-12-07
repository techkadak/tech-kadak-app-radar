package com.techkadak.appradar.data.ai

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.TimeUnit

data class AiProviderConfig(
    val id: String = "",
    val name: String = "",
    val type: String = "openai", // openai | gemini | custom
    val baseUrl: String = "",
    val apiKeyEnc: String = "",
    val model: String = "",
    val temperature: Double = 0.7,
    val maxTokens: Int = 1024,
    val timeoutSec: Int = 60
)

data class AiTestResult(
    val ok: Boolean,
    val message: String,
    val latencyMs: Long = 0L
)

/**
 * Manages user-defined AI providers (OpenAI-compatible & Gemini).
 * API keys are encrypted at rest via [KeystoreHelper] and never exposed
 * after saving. Real HTTP requests are used for chat completion, model
 * listing and connectivity tests.
 */
class AiProviderManager {

    private val gson = Gson()
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    private val _providers = MutableStateFlow<List<AiProviderConfig>>(emptyList())
    val providers: StateFlow<List<AiProviderConfig>> = _providers.asStateFlow()

    private val _defaultId = MutableStateFlow("")
    val defaultProviderId: StateFlow<String> = _defaultId.asStateFlow()

    private var storage: (() -> Pair<List<AiProviderConfig>, String>)? = null
    private var persist: ((List<AiProviderConfig>, String) -> Unit)? = null

    /** Attach DataStore-backed storage (called once from the ViewModel). */
    suspend fun attachStorage(
        load: suspend () -> Pair<List<AiProviderConfig>, String>,
        save: suspend (List<AiProviderConfig>, String) -> Unit
    ) {
        storage = { runBlocking { load() } }
        persist = { list, def -> runBlocking { save(list, def) } }
        val (list, def) = load()
        _providers.value = list
        _defaultId.value = def
    }

    fun clientFor(config: AiProviderConfig): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(config.timeoutSec.toLong().coerceAtLeast(15L), TimeUnit.SECONDS)
        .writeTimeout(config.timeoutSec.toLong().coerceAtLeast(15L), TimeUnit.SECONDS)
        .build()

    fun encryptedKey(rawKey: String): String = KeystoreHelper.encrypt(rawKey) ?: ""

    fun plainKey(config: AiProviderConfig): String? =
        config.apiKeyEnc.takeIf { it.isNotBlank() }?.let { KeystoreHelper.decrypt(it) }

    suspend fun saveProvider(config: AiProviderConfig) = withContext(Dispatchers.Default) {
        val list = _providers.value.toMutableList()
        val idx = list.indexOfFirst { it.id == config.id }
        if (idx >= 0) list[idx] = config else list.add(config)
        if (_defaultId.value.isBlank()) _defaultId.value = config.id
        _providers.value = list
        persist?.invoke(list, _defaultId.value)
    }

    suspend fun deleteProvider(id: String) = withContext(Dispatchers.Default) {
        val list = _providers.value.filterNot { it.id == id }
        _providers.value = list
        if (_defaultId.value == id) _defaultId.value = list.firstOrNull()?.id ?: ""
        persist?.invoke(list, _defaultId.value)
    }

    suspend fun setDefaultProvider(id: String) = withContext(Dispatchers.Default) {
        if (_providers.value.any { it.id == id }) {
            _defaultId.value = id
            persist?.invoke(_providers.value, id)
        }
    }

    suspend fun fetchModels(config: AiProviderConfig, rawKey: String? = null): Result<List<String>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val key = rawKey?.takeIf { it.isNotBlank() } ?: plainKey(config) ?: error("No API key")
                val client = clientFor(config)
                val request = when (config.type) {
                    "gemini" -> Request.Builder()
                        .url(config.baseUrl.trimEnd('/') + "/models?key=" + key)
                        .get().build()
                    else -> Request.Builder()
                        .url(config.baseUrl.trimEnd('/') + "/models")
                        .header("Authorization", "Bearer $key")
                        .get().build()
                }
                client.newCall(request).execute().use { resp ->
                    if (!resp.isSuccessful) error("HTTP ${resp.code}: ${resp.body?.string()?.take(200)}")
                    val body = JSONObject(resp.body!!.string())
                    val arr = body.optJSONArray("data") ?: JSONObject()
                        .put("models", body.optJSONArray("models") ?: org.json.JSONArray())
                        .getJSONArray("models")
                    (0 until arr.length()).map { i ->
                        val m = arr.getJSONObject(i)
                        m.optString("id", m.optString("name", ""))
                    }.filter { it.isNotBlank() }
                }
            }
        }

    suspend fun testConnection(config: AiProviderConfig, rawKey: String? = null): AiTestResult =
        withContext(Dispatchers.IO) {
            val start = System.currentTimeMillis()
            try {
                val key = rawKey?.takeIf { it.isNotBlank() } ?: plainKey(config) ?: return@withContext AiTestResult(false, "No API key stored — enter a key to test.", 0)
                val client = clientFor(config)
                val request = when (config.type) {
                    "gemini" -> Request.Builder()
                        .url(config.baseUrl.trimEnd('/') + "?key=" + key)
                        .get().build()
                    else -> Request.Builder()
                        .url(config.baseUrl.trimEnd('/') + "/models")
                        .header("Authorization", "Bearer $key")
                        .get().build()
                }
                client.newCall(request).execute().use { resp ->
                    val ms = System.currentTimeMillis() - start
                    if (resp.isSuccessful) AiTestResult(true, "Connected (HTTP ${resp.code}) in ${ms}ms", ms)
                    else AiTestResult(false, "HTTP ${resp.code}: ${resp.body?.string()?.take(160)}", ms)
                }
            } catch (e: Exception) {
                AiTestResult(false, e.message ?: "Connection failed", System.currentTimeMillis() - start)
            }
        }

    /** Non-streaming chat completion. Supports OpenAI-compatible + Gemini. */
    suspend fun completeText(config: AiProviderConfig, prompt: String, rawKey: String? = null): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val key = rawKey?.takeIf { it.isNotBlank() } ?: plainKey(config) ?: error("No API key")
                val client = clientFor(config)
                val response = when (config.type) {
                    "gemini" -> {
                        val payload = JSONObject()
                            .put("contents", org.json.JSONArray()
                                .put(JSONObject().put("parts", org.json.JSONArray().put(JSONObject().put("text", prompt)))))
                            .put("generationConfig", JSONObject()
                                .put("temperature", config.temperature)
                                .put("maxOutputTokens", config.maxTokens))
                        val body = payload.toString().toRequestBody(jsonMedia)
                        val request = Request.Builder()
                            .url(config.baseUrl.trimEnd('/') + ":generateContent?key=" + key)
                            .post(body)
                            .header("Content-Type", "application/json")
                            .build()
                        client.newCall(request).execute().use { resp ->
                            if (!resp.isSuccessful) error("HTTP ${resp.code}: ${resp.body?.string()?.take(200)}")
                            val json = JSONObject(resp.body!!.string())
                            val candidates = json.optJSONArray("candidates")
                            if (candidates == null || candidates.length() == 0) error("No candidates in response")
                            val parts = candidates.getJSONObject(0).optJSONObject("content")
                                ?.optJSONArray("parts") ?: error("Malformed Gemini response")
                            parts.getJSONObject(0).optString("text", "").trim()
                        }
                    }
                    else -> {
                        val payload = JSONObject()
                            .put("model", config.model)
                            .put("messages", org.json.JSONArray()
                                .put(JSONObject().put("role", "system").put("content", "You are TechKadak AI Radar, a helpful Android app discovery assistant. Answer concisely with real apps and sources."))
                                .put(JSONObject().put("role", "user").put("content", prompt)))
                            .put("temperature", config.temperature)
                            .put("max_tokens", config.maxTokens)
                        val body = payload.toString().toRequestBody(jsonMedia)
                        val request = Request.Builder()
                            .url(config.baseUrl.trimEnd('/') + "/chat/completions")
                            .header("Authorization", "Bearer $key")
                            .header("Content-Type", "application/json")
                            .post(body)
                            .build()
                        client.newCall(request).execute().use { resp ->
                            if (!resp.isSuccessful) error("HTTP ${resp.code}: ${resp.body?.string()?.take(200)}")
                            val json = JSONObject(resp.body!!.string())
                            val choices = json.optJSONArray("choices")
                            if (choices == null || choices.length() == 0) error("No choices in response")
                            choices.getJSONObject(0).optJSONObject("message")?.optString("content", "")?.trim()
                                ?: error("Malformed response")
                        }
                    }
                }
                response.ifBlank { error("Empty AI response") }
            }
        }
}
