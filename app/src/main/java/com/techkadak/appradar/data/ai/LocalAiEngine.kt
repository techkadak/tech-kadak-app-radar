package com.techkadak.appradar.data.ai

import android.content.Context
import com.google.mediapipe.tasks.genai.LlmInference
import com.google.mediapipe.tasks.genai.LlmInferenceOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

/**
 * Google Gemma — free, on-device LLM via MediaPipe LLM Inference API.
 * The model (~1.5 GB Q4) is downloaded once into app storage and inference
 * runs 100% locally with no internet after that.
 */
class LocalAiEngine(private val context: Context) {

    companion object {
        // Free, openly licenced Gemma 2B 4-bit GGUF (Google Gemma license — free for use)
        const val MODEL_URL = "https://huggingface.co/bartowski/gemma-2-2b-it-GGUF/resolve/main/gemma-2-2b-it-Q4_K_M.gguf"
        const val MODEL_FILE_NAME = "gemma-2-2b-it-Q4_K_M.gguf"
        const val MIN_VALID_BYTES = 500_000_000L
    }

    val modelFile: File
        get() = File(File(context.filesDir, "models"), MODEL_FILE_NAME)

    val modelReady: Boolean
        get() = modelFile.exists() && modelFile.length() > MIN_VALID_BYTES

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    /** Downloads the model (resumable by re-running; overwrites partial file). */
    suspend fun downloadModel(onProgress: (Float) -> Unit): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val dir = modelFile.parentFile?.apply { mkdirs() } ?: error("no storage")
            val dest = File(dir, MODEL_FILE_NAME + ".part")
            val request = Request.Builder().url(MODEL_URL).build()
            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) error("Download failed (HTTP ${resp.code})")
                val body = resp.body ?: error("empty body")
                val total = body.contentLength().coerceAtLeast(1L)
                FileOutputStream(dest).use { out ->
                    val buf = ByteArray(256 * 1024)
                    var done = 0L
                    while (true) {
                        val read = body.byteStream().read(buf)
                        if (read == -1) break
                        out.write(buf, 0, read)
                        done += read
                        onProgress(done.toFloat() / total)
                    }
                }
            }
            if (dest.length() <= MIN_VALID_BYTES) error("Model file too small — download incomplete.")
            if (!dest.renameTo(modelFile)) error("Could not finalize model file")
            modelFile
        }
    }

    /** Runs prompt through Gemma on-device. Returns generated text. */
    suspend fun generateResponse(prompt: String): String = withContext(Dispatchers.Default) {
        val options = LlmInferenceOptions.builder()
            .setModelPath(modelFile.absolutePath)
            .build()
        val llm = LlmInference.createFromOptions(context, options)
        try {
            llm.generateResponse(prompt)
        } finally {
            runCatching { llm.close() }
        }
    }
}
