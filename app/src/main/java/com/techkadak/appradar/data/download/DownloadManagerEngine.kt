package com.techkadak.appradar.data.download

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.techkadak.appradar.data.local.DownloadDao
import com.techkadak.appradar.data.model.AppEntry
import com.techkadak.appradar.data.model.DownloadRecord
import kotlinx.coroutines.*
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class DownloadManagerEngine(
    private val context: Context,
    private val downloadDao: DownloadDao
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val client = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val activeJobs = ConcurrentHashMap<String, Job>()
    private val pauseFlags = ConcurrentHashMap<String, Boolean>()

    private fun downloadsDir(): File {
        val dir = File(context.getExternalFilesDir(null) ?: context.filesDir, "downloads")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun startDownload(app: AppEntry, overrideUrl: String? = null, overrideFileName: String? = null, overrideSize: Long? = null): String {
        val url = (overrideUrl?.takeIf { it.isNotBlank() } ?: app.apkDownloadUrl).trim()
        val id = "${app.id}_${app.version.replace(Regex("[^a-zA-Z0-9._-]"), "_")}"
        val safeFile = (overrideFileName?.takeIf { it.isNotBlank() }
            ?: app.apkFileName.takeIf { it.isNotBlank() }
            ?: "${app.id}-${app.version}.apk").replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val destFile = File(downloadsDir(), safeFile)

        if (url.isBlank() || !url.startsWith("https://")) {
            scope.launch {
                downloadDao.upsert(
                    DownloadRecord(
                        id = id,
                        appId = app.id,
                        appName = app.name,
                        packageName = app.packageName,
                        version = app.version,
                        fileName = safeFile,
                        downloadUrl = url,
                        localPath = destFile.absolutePath,
                        totalBytes = overrideSize ?: app.apkSizeBytes,
                        downloadedBytes = 0L,
                        expectedSha256 = app.sha256,
                        status = "FAILED",
                        errorMessage = "No direct HTTPS APK asset found — open Official Source or GitHub Release page."
                    )
                )
            }
            return id
        }

        pauseFlags[id] = false
        activeJobs[id]?.cancel()
        val job = scope.launch {
            runDownloadLoop(
                id = id,
                app = app,
                url = url,
                destFile = destFile,
                expectedSize = overrideSize ?: app.apkSizeBytes
            )
        }
        activeJobs[id] = job
        return id
    }

    fun pauseDownload(id: String) {
        pauseFlags[id] = true
        activeJobs[id]?.cancel()
        activeJobs.remove(id)
        scope.launch {
            val existing = downloadDao.getById(id) ?: return@launch
            if (existing.status == "DOWNLOADING" || existing.status == "QUEUED") {
                downloadDao.upsert(existing.copy(status = "PAUSED", updatedAtEpochMs = System.currentTimeMillis()))
            }
        }
    }

    fun resumeDownload(id: String) {
        pauseFlags[id] = false
        scope.launch {
            val existing = downloadDao.getById(id) ?: return@launch
            val destFile = File(existing.localPath)
            val appStub = AppEntry(
                id = existing.appId,
                name = existing.appName,
                packageName = existing.packageName,
                developer = "",
                repoFullName = "",
                iconUrl = "",
                shortDescription = "",
                description = "",
                category = "",
                version = existing.version,
                apkSizeBytes = existing.totalBytes,
                apkFileName = existing.fileName,
                apkDownloadUrl = existing.downloadUrl,
                sha256 = existing.expectedSha256
            )
            activeJobs[id]?.cancel()
            activeJobs[id] = scope.launch {
                runDownloadLoop(id, appStub, existing.downloadUrl, destFile, existing.totalBytes)
            }
        }
    }

    fun cancelDownload(id: String) {
        pauseFlags[id] = false
        activeJobs[id]?.cancel()
        activeJobs.remove(id)
        scope.launch {
            val existing = downloadDao.getById(id) ?: return@launch
            runCatching { File(existing.localPath).delete() }
            downloadDao.upsert(
                existing.copy(
                    status = "CANCELED",
                    downloadedBytes = 0L,
                    errorMessage = "Canceled by user",
                    updatedAtEpochMs = System.currentTimeMillis()
                )
            )
        }
    }

    fun retryDownload(id: String) {
        scope.launch {
            val existing = downloadDao.getById(id) ?: return@launch
            runCatching { File(existing.localPath).delete() }
            resumeDownload(id)
        }
    }

    private suspend fun runDownloadLoop(
        id: String,
        app: AppEntry,
        url: String,
        destFile: File,
        expectedSize: Long
    ) {
        val existingBytes = if (destFile.exists()) destFile.length() else 0L
        var record = DownloadRecord(
            id = id,
            appId = app.id,
            appName = app.name,
            packageName = app.packageName,
            version = app.version,
            fileName = destFile.name,
            downloadUrl = url,
            localPath = destFile.absolutePath,
            totalBytes = expectedSize,
            downloadedBytes = existingBytes,
            expectedSha256 = app.sha256,
            status = "DOWNLOADING",
            updatedAtEpochMs = System.currentTimeMillis()
        )
        downloadDao.upsert(record)

        try {
            val reqBuilder = Request.Builder()
                .url(url)
                .header("User-Agent", "TechKadak-AppRadar/1.0")
            if (existingBytes > 0L) {
                reqBuilder.header("Range", "bytes=$existingBytes-")
            }

            client.newCall(reqBuilder.build()).execute().use { resp ->
                if (!resp.isSuccessful && resp.code != 206) {
                    throw IllegalStateException("Server returned HTTP ${resp.code}")
                }
                val isResumed = resp.code == 206
                val append = isResumed && existingBytes > 0L
                val body = resp.body ?: throw IllegalStateException("Empty download stream")
                val contentLen = body.contentLength()
                val total = when {
                    isResumed && contentLen > 0 -> existingBytes + contentLen
                    contentLen > 0 -> contentLen
                    else -> expectedSize
                }

                var downloaded = if (append) existingBytes else 0L
                var lastEmit = 0L

                body.byteStream().use { input ->
                    FileOutputStream(destFile, append).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            if (pauseFlags[id] == true) {
                                downloadDao.upsert(
                                    record.copy(
                                        totalBytes = total,
                                        downloadedBytes = downloaded,
                                        status = "PAUSED",
                                        updatedAtEpochMs = System.currentTimeMillis()
                                    )
                                )
                                return
                            }
                            if (!currentCoroutineContext().isActive) return
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            val now = System.currentTimeMillis()
                            if (now - lastEmit > 350L) {
                                lastEmit = now
                                record = record.copy(
                                    totalBytes = total,
                                    downloadedBytes = downloaded,
                                    status = "DOWNLOADING",
                                    updatedAtEpochMs = now
                                )
                                downloadDao.upsert(record)
                            }
                        }
                        output.flush()
                    }
                }

                val sha = computeSha256(destFile)
                val verified = if (app.sha256.isNotBlank()) sha.equals(app.sha256, ignoreCase = true) else null
                downloadDao.upsert(
                    record.copy(
                        totalBytes = destFile.length(),
                        downloadedBytes = destFile.length(),
                        actualSha256 = sha,
                        sha256Verified = verified,
                        status = if (verified == false) "FAILED" else "COMPLETED",
                        errorMessage = if (verified == false) "SHA-256 checksum mismatch! File blocked for safety." else "",
                        updatedAtEpochMs = System.currentTimeMillis()
                    )
                )
            }
        } catch (ce: CancellationException) {
            if (pauseFlags[id] != true) throw ce
        } catch (e: Exception) {
            downloadDao.upsert(
                record.copy(
                    status = "FAILED",
                    errorMessage = e.message ?: "Download failed",
                    updatedAtEpochMs = System.currentTimeMillis()
                )
            )
        } finally {
            activeJobs.remove(id)
        }
    }

    /**
     * Passes downloaded APK to Android's official system package installer with user confirmation.
     * Never performs silent installs or bypasses Android security checks.
     */
    fun launchSystemInstaller(record: DownloadRecord): Result<String> = runCatching {
        val file = File(record.localPath)
        if (!file.exists()) error("Downloaded APK file not found on storage.")
        if (record.sha256Verified == false) error("Checksum verification failed; installation blocked.")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            val permIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(permIntent)
            return@runCatching "Allow 'Install unknown apps' for TechKadak in Android Settings, then tap Install again."
        }

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(intent)
        scope.launch {
            downloadDao.upsert(record.copy(status = "INSTALL_PROMPTED", updatedAtEpochMs = System.currentTimeMillis()))
        }
        "Opened Android's official package installer for your confirmation."
    }

    companion object {
        fun computeSha256(file: File): String {
            val md = MessageDigest.getInstance("SHA-256")
            file.inputStream().use { fis ->
                val buf = ByteArray(16 * 1024)
                var n = fis.read(buf)
                while (n > 0) {
                    md.update(buf, 0, n)
                    n = fis.read(buf)
                }
            }
            return md.digest().joinToString("") { "%02x".format(it) }
        }
    }
}
