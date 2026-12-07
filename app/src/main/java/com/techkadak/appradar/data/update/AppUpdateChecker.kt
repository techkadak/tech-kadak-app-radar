package com.techkadak.appradar.data.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.google.gson.Gson
import com.techkadak.appradar.BuildConfig
import com.techkadak.appradar.data.local.PreferencesStore
import com.techkadak.appradar.data.remote.GitHubApiService
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

/** UI state for the in-app update flow. */
sealed interface AppUpdateState {
    data object Idle : AppUpdateState
    data object Checking : AppUpdateState
    data class Available(
        val latestVersion: String,
        val releaseNotes: String,
        val apkUrl: String,
        val apkSizeBytes: Long
    ) : AppUpdateState

    data object UpToDate : AppUpdateState
    data class Downloading(
        val progress: Float,
        val bytesDone: Long,
        val bytesTotal: Long
    ) : AppUpdateState

    data object ReadyToInstall : AppUpdateState
    data class Error(val message: String) : AppUpdateState
}

/** Persisted copy of the last successfully discovered update. */
data class LastKnownUpdate(
    val version: String = "",
    val notes: String = "",
    val url: String = "",
    val size: Long = 0L
)

/**
 * Checks GitHub Releases for a newer TechKadak build, downloads the new APK,
 * and hands it to Android's official system package installer for user confirmation.
 * The last discovered update is persisted so the UI can still show it even if
 * later network checks fail (e.g. GitHub API rate limits).
 */
class AppUpdateChecker(
    private val context: Context,
    private val prefs: PreferencesStore? = null
) {

    private val _state = MutableStateFlow<AppUpdateState>(AppUpdateState.Idle)
    val state: StateFlow<AppUpdateState> = _state.asStateFlow()

    private var lastDownloadedFile: File? = null

    private val gson = Gson()

    init {
        restoreLastKnownUpdate()
    }

    /** Show the persisted update immediately (no network needed). */
    private fun restoreLastKnownUpdate() {
        val prefs = prefs ?: return
        val json = runCatching { runBlocking { prefs.lastKnownUpdate.first() } }.getOrDefault("")
        if (json.isBlank()) return
        val saved = runCatching { gson.fromJson(json, LastKnownUpdate::class.java) }.getOrNull()
        if (saved != null && saved.version.isNotBlank() && isNewer(saved.version, BuildConfig.VERSION_NAME)) {
            _state.value = AppUpdateState.Available(
                latestVersion = saved.version,
                releaseNotes = saved.notes,
                apkUrl = saved.url,
                apkSizeBytes = saved.size
            )
        }
    }

    private fun persistLastKnownUpdate(available: AppUpdateState.Available) {
        val prefs = prefs ?: return
        val json = gson.toJson(
            LastKnownUpdate(available.latestVersion, available.releaseNotes, available.apkUrl, available.apkSizeBytes)
        )
        runCatching { runBlocking { prefs.setLastKnownUpdate(json) } }
    }

    private fun clearLastKnownUpdate() {
        val prefs = prefs ?: return
        runCatching { runBlocking { prefs.setLastKnownUpdate("") } }
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .followRedirects(true)
        .addInterceptor { chain ->
            val req = chain.request().newBuilder()
                .header("User-Agent", "TechKadak-AppRadar/${BuildConfig.VERSION_NAME}")
                .header("Accept", "application/vnd.github+json")
                .build()
            chain.proceed(req)
        }
        .build()

    private val githubApi: GitHubApiService = Retrofit.Builder()
        .baseUrl("https://api.github.com/")
        .client(client)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(GitHubApiService::class.java)

    /** Fetch the latest GitHub release and compare it with the installed version. */
    suspend fun checkForUpdate() {
        _state.value = AppUpdateState.Checking
        try {
            val resp = githubApi.getLatestRelease(BuildConfig.GITHUB_OWNER, BuildConfig.GITHUB_REPO)
            if (!resp.isSuccessful || resp.body() == null) {
                _state.value = AppUpdateState.Error(
                    "No published release found yet. Check again after an update is released."
                )
                restoreLastKnownUpdate()
                return
            }
            val release = resp.body()!!
            val latestTag = release.tagName.trim().removePrefix("v").removePrefix("V")
            if (isNewer(latestTag, BuildConfig.VERSION_NAME)) {
                val apk = release.assets.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }
                if (apk == null) {
                    _state.value = AppUpdateState.Error(
                        "New version v$latestTag is available but no APK is attached to the release yet."
                    )
                    return
                }
                val available = AppUpdateState.Available(
                    latestVersion = latestTag,
                    releaseNotes = release.body?.trim().orEmpty(),
                    apkUrl = apk.downloadUrl,
                    apkSizeBytes = apk.size
                )
                persistLastKnownUpdate(available)
                _state.value = available
            } else {
                clearLastKnownUpdate()
                _state.value = AppUpdateState.UpToDate
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _state.value = AppUpdateState.Error(e.message ?: "Network error while checking for updates.")
            restoreLastKnownUpdate()
        }
    }

    /** Download the latest APK, then open the system installer with user confirmation. */
    suspend fun downloadAndInstall() {
        val available = _state.value as? AppUpdateState.Available ?: return
        _state.value = AppUpdateState.Downloading(0f, 0L, available.apkSizeBytes)
        try {
            val apkFile = withContext(Dispatchers.IO) {
                val dir = File(context.filesDir, "downloads").apply { mkdirs() }
                val dest = File(dir, "techkadak-update-${available.latestVersion}.apk")
                val request = Request.Builder().url(available.apkUrl).build()
                client.newCall(request).execute().use { resp ->
                    if (!resp.isSuccessful) error("Download failed (HTTP ${resp.code})")
                    val body = resp.body ?: error("Empty download response")
                    val total = body.contentLength().coerceAtLeast(1L)
                    FileOutputStream(dest).use { out ->
                        val buf = ByteArray(64 * 1024)
                        var done = 0L
                        while (true) {
                            val read = body.byteStream().read(buf)
                            if (read == -1) break
                            out.write(buf, 0, read)
                            done += read
                            _state.value = AppUpdateState.Downloading(
                                done.toFloat() / total, done, total
                            )
                        }
                    }
                }
                dest
            }
            installApk(apkFile)
            _state.value = AppUpdateState.ReadyToInstall
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _state.value = AppUpdateState.Error(e.message ?: "Download failed.")
        }
    }

    /** Download the latest APK (without auto-installing). */
    suspend fun downloadUpdate() {
        val available = _state.value as? AppUpdateState.Available ?: return
        _state.value = AppUpdateState.Downloading(0f, 0L, available.apkSizeBytes)
        try {
            val apkFile = withContext(Dispatchers.IO) {
                val dir = File(context.filesDir, "downloads").apply { mkdirs() }
                val dest = File(dir, "techkadak-update-${available.latestVersion}.apk")
                val request = Request.Builder().url(available.apkUrl).build()
                client.newCall(request).execute().use { resp ->
                    if (!resp.isSuccessful) error("Download failed (HTTP ${resp.code})")
                    val body = resp.body ?: error("Empty download response")
                    val total = body.contentLength().coerceAtLeast(1L)
                    FileOutputStream(dest).use { out ->
                        val buf = ByteArray(64 * 1024)
                        var done = 0L
                        while (true) {
                            val read = body.byteStream().read(buf)
                            if (read == -1) break
                            out.write(buf, 0, read)
                            done += read
                            _state.value = AppUpdateState.Downloading(
                                done.toFloat() / total, done, total
                            )
                        }
                    }
                }
                dest
            }
            lastDownloadedFile = apkFile
            _state.value = AppUpdateState.ReadyToInstall
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _state.value = AppUpdateState.Error(e.message ?: "Download failed.")
        }
    }

    /** Install the already-downloaded update via Android's official installer. */
    suspend fun installUpdate() {
        val file = lastDownloadedFile
        if (file == null || !file.exists()) {
            _state.value = AppUpdateState.Error("Update file missing — download it first.")
            return
        }
        try {
            installApk(file)
        } catch (e: Exception) {
            _state.value = AppUpdateState.Error(e.message ?: "Install failed.")
        }
    }

    /** Pass the APK to Android's official installer. Never installs silently. */
    private fun installApk(file: File) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            val permIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(permIntent)
            error("Allow 'Install unknown apps' for TechKadak, then tap Download & Install again.")
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(intent)
    }

    /** Semantic version compare: "1.10.0" > "1.9.2". */
    private fun isNewer(latest: String, current: String): Boolean {
        val a = latest.split(".").mapNotNull { it.toIntOrNull() }
        val b = current.split(".").mapNotNull { it.toIntOrNull() }
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }
}
