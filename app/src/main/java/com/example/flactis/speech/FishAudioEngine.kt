package com.example.flactis.speech

import android.content.Context
import android.media.MediaPlayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

data class FishAudioStatus(
    val isConnected: Boolean = false,
    val isSpeaking: Boolean = false,
    val lastStatus: String = "Disabled (using Android Native TTS)",
    val lastLatencyMs: Int = 0
)

class FishAudioEngine(context: Context) {
    private val appContext = context.applicationContext
    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private var player: MediaPlayer? = null

    private val _status = MutableStateFlow(FishAudioStatus())
    val status: StateFlow<FishAudioStatus> = _status.asStateFlow()

    suspend fun testConnection(
        backendProxyUrl: String,
        directApiKey: String,
        model: String,
        voiceId: String
    ): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        val cleanProxy = backendProxyUrl.trim().trimEnd('/')
        if (cleanProxy.isNotEmpty()) {
            val ok = runCatching {
                val req = Request.Builder().url("$cleanProxy/health").get().build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) false to "Proxy HTTP ${resp.code}"
                    else {
                        val json = JSONObject(resp.body?.string().orEmpty())
                        val fishReady = json.optBoolean("fish_audio_configured", false)
                        if (fishReady) true to "Connected via Secure Backend Proxy (FISH_API_KEY protected)"
                        else false to "Backend connected, but FISH_API_KEY is not set on server."
                    }
                }
            }.getOrElse { false to "Proxy unreachable: ${it.localizedMessage}" }
            _status.value = _status.value.copy(isConnected = ok.first, lastStatus = ok.second)
            return@withContext ok
        }

        if (directApiKey.isBlank()) {
            val msg = "No Backend Proxy URL or API key provided. Native TTS active."
            _status.value = _status.value.copy(isConnected = false, lastStatus = msg)
            return@withContext false to msg
        }

        // Verify direct Fish Audio API v1/tts
        val result = synthesizeBytesDirect(
            text = "FLACTIS Fish Audio connection check.",
            apiKey = directApiKey,
            model = model,
            voiceId = voiceId,
            speed = 1.0f
        )
        return@withContext if (result.first != null) {
            val msg = "Fish Audio API connected ($model)."
            _status.value = _status.value.copy(isConnected = true, lastStatus = msg)
            true to msg
        } else {
            val msg = result.second
            _status.value = _status.value.copy(isConnected = false, lastStatus = msg)
            false to msg
        }
    }

    suspend fun speak(
        text: String,
        backendProxyUrl: String,
        directApiKey: String,
        model: String,
        voiceId: String,
        speed: Float,
        volume: Float,
        onComplete: () -> Unit
    ): Boolean = withContext(Dispatchers.IO) {
        val start = System.currentTimeMillis()
        val cleanProxy = backendProxyUrl.trim().trimEnd('/')

        val (audioBytes, errMsg) = if (cleanProxy.isNotEmpty()) {
            synthesizeBytesViaProxy(cleanProxy, text, model, voiceId, speed)
        } else if (directApiKey.isNotBlank()) {
            synthesizeBytesDirect(text, directApiKey, model, voiceId, speed)
        } else {
            null to "Fish Audio not configured."
        }

        if (audioBytes == null || audioBytes.isEmpty()) {
            _status.value = _status.value.copy(isConnected = false, isSpeaking = false, lastStatus = errMsg)
            return@withContext false
        }

        val latency = (System.currentTimeMillis() - start).toInt()
        val tmpFile = File(appContext.cacheDir, "fish_tts_latest.mp3")
        tmpFile.writeBytes(audioBytes)

        withContext(Dispatchers.Main) {
            stop()
            runCatching {
                player = MediaPlayer().apply {
                    setDataSource(tmpFile.absolutePath)
                    setVolume(volume.coerceIn(0f, 1f), volume.coerceIn(0f, 1f))
                    setOnCompletionListener {
                        _status.value = _status.value.copy(isSpeaking = false)
                        onComplete()
                    }
                    setOnErrorListener { _, _, _ ->
                        _status.value = _status.value.copy(isSpeaking = false)
                        onComplete()
                        true
                    }
                    prepare()
                    start()
                }
                _status.value = FishAudioStatus(
                    isConnected = true,
                    isSpeaking = true,
                    lastStatus = "Playing via Fish Audio ($model, ${latency}ms)",
                    lastLatencyMs = latency
                )
            }.onFailure {
                _status.value = _status.value.copy(isSpeaking = false, lastStatus = "MediaPlayer error: ${it.localizedMessage}")
            }
        }
        true
    }

    private fun synthesizeBytesViaProxy(
        proxyBaseUrl: String,
        text: String,
        model: String,
        voiceId: String,
        speed: Float
    ): Pair<ByteArray?, String> {
        val payload = JSONObject().apply {
            put("text", text)
            put("model", model)
            put("speed", speed.toDouble())
            if (voiceId.isNotBlank()) put("reference_id", voiceId)
        }
        val req = Request.Builder()
            .url("$proxyBaseUrl/v1/tts/fish")
            .post(payload.toString().toRequestBody("application/json".toMediaType()))
            .build()

        return runCatching {
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) null to "Proxy HTTP ${resp.code}"
                else (resp.body?.bytes()) to "OK"
            }
        }.getOrElse { null to "Proxy error: ${it.localizedMessage}" }
    }

    private fun synthesizeBytesDirect(
        text: String,
        apiKey: String,
        model: String,
        voiceId: String,
        speed: Float
    ): Pair<ByteArray?, String> {
        val payload = JSONObject().apply {
            put("text", text)
            put("format", "mp3")
            put("prosody", JSONObject().put("speed", speed.toDouble()))
            if (voiceId.isNotBlank()) put("reference_id", voiceId)
        }
        val req = Request.Builder()
            .url("https://api.fish.audio/v1/tts")
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("Content-Type", "application/json")
            .addHeader("model", model.ifBlank { "s3-pro" })
            .post(payload.toString().toRequestBody("application/json".toMediaType()))
            .build()

        return runCatching {
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    val err = resp.body?.string().orEmpty().take(180)
                    val hint = when (resp.code) {
                        401 -> "Invalid or expired Fish Audio API key."
                        402 -> "Fish Audio account credit exhausted."
                        400, 404, 422 -> "Fish Audio rejected model '$model' or voice ID: $err"
                        else -> "Fish Audio HTTP ${resp.code}: $err"
                    }
                    null to hint
                } else {
                    resp.body?.bytes() to "OK"
                }
            }
        }.getOrElse { null to "Fish Audio network error: ${it.localizedMessage}" }
    }

    fun stop() {
        runCatching {
            player?.stop()
            player?.release()
        }
        player = null
        _status.value = _status.value.copy(isSpeaking = false)
    }
}
