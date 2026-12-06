package com.example.flactis.huggingface

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class HfInferenceResponse(
    val success: Boolean,
    val transcript: String,
    val latencyMs: Int = 0,
    val message: String = ""
)

class HuggingFaceSttClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build()

    suspend fun testBackendHealth(baseUrl: String): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        val clean = baseUrl.trim().trimEnd('/')
        if (clean.isEmpty()) return@withContext false to "Enter your FLACTIS HF Backend Proxy URL (e.g. http://192.168.1.10:8080)."
        return@withContext runCatching {
            val req = Request.Builder().url("$clean/health").get().build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use false to "Backend returned HTTP ${resp.code}"
                val json = JSONObject(resp.body?.string().orEmpty())
                val arch = json.optString("architecture", "Wav2Vec2ForCTC")
                true to "Connected • $arch ready on backend proxy"
            }
        }.getOrElse {
            false to "Unreachable: ${it.localizedMessage ?: "connection failed"}"
        }
    }

    suspend fun transcribeWav(baseUrl: String, wavBytes: ByteArray): HfInferenceResponse = withContext(Dispatchers.IO) {
        val clean = baseUrl.trim().trimEnd('/')
        if (clean.isEmpty()) {
            return@withContext HfInferenceResponse(
                success = false,
                transcript = "",
                message = "Hugging Face STT Backend URL not configured."
            )
        }
        return@withContext runCatching {
            val body = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart(
                    "audio",
                    "utterance.wav",
                    wavBytes.toRequestBody("audio/wav".toMediaType())
                )
                .addFormDataPart("language", "en")
                .build()

            val req = Request.Builder()
                .url("$clean/v1/stt/transcribe")
                .post(body)
                .build()

            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@use HfInferenceResponse(false, "", message = "Backend HTTP ${resp.code}: $raw")
                }
                val json = JSONObject(raw)
                val text = json.optString("text", "").trim()
                val latency = json.optInt("latency_ms", 0)
                HfInferenceResponse(
                    success = text.isNotEmpty(),
                    transcript = text,
                    latencyMs = latency,
                    message = if (text.isNotEmpty()) "Transcribed in ${latency}ms via HF Wav2Vec2" else "No speech transcribed."
                )
            }
        }.getOrElse { err ->
            HfInferenceResponse(false, "", message = "HF Backend error: ${err.localizedMessage}")
        }
    }
}
