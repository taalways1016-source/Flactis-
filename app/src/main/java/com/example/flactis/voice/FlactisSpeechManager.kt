package com.example.flactis.voice

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import com.example.flactis.core.FlactisLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class SpeechState(
    val isListening: Boolean = false,
    val partialText: String = "",
    val rmsAmplitude: Float = 0f,
    val lastError: String? = null,
    val isRecognitionAvailable: Boolean = false,
    val isOnDeviceSupported: Boolean = false
)

class FlactisSpeechManager(
    private val context: Context,
    private val onFinalTranscript: (String) -> Unit,
    private val onErrorMessage: (String) -> Unit
) {
    private var speechRecognizer: SpeechRecognizer? = null
    private var lastTranscriptTimeMs: Long = 0L
    private var lastTranscriptText: String = ""

    private val _state = MutableStateFlow(
        SpeechState(
            isRecognitionAvailable = SpeechRecognizer.isRecognitionAvailable(context),
            isOnDeviceSupported = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                SpeechRecognizer.isOnDeviceRecognitionAvailable(context)
            } else {
                false
            }
        )
    )
    val state: StateFlow<SpeechState> = _state.asStateFlow()

    fun refreshCapabilities() {
        _state.value = _state.value.copy(
            isRecognitionAvailable = SpeechRecognizer.isRecognitionAvailable(context),
            isOnDeviceSupported = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                SpeechRecognizer.isOnDeviceRecognitionAvailable(context)
            } else {
                false
            }
        )
    }

    fun startListening(
        language: FlactisLanguage,
        preferOffline: Boolean = true,
        sensitivity: Float = 0.75f
    ) {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            val msg = "No Speech Recognition service is installed on this device. You can type commands directly."
            _state.value = _state.value.copy(isListening = false, lastError = msg)
            onErrorMessage(msg)
            return
        }

        stopListening()

        val resolvedLangCode = when (language) {
            FlactisLanguage.ENGLISH -> "en-US"
            FlactisLanguage.URDU -> "ur-PK"
            FlactisLanguage.AUTO -> "ur-PK" // Android Recognizer in ur-PK outputs Urdu script & handles mixed EN words when online
        }

        val recognizer = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            preferOffline &&
            SpeechRecognizer.isOnDeviceRecognitionAvailable(context) &&
            language == FlactisLanguage.ENGLISH
        ) {
            SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
        } else {
            SpeechRecognizer.createSpeechRecognizer(context)
        }

        speechRecognizer = recognizer
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                _state.value = _state.value.copy(
                    isListening = true,
                    partialText = "",
                    lastError = null
                )
            }

            override fun onBeginningOfSpeech() {}

            override fun onRmsChanged(rmsdB: Float) {
                val gain = 0.6f + sensitivity.coerceIn(0.1f, 1.0f) * 0.8f
                val normalized = (((rmsdB + 2f) / 12f) * gain).coerceIn(0f, 1f)
                _state.value = _state.value.copy(rmsAmplitude = normalized)
            }

            override fun onBufferReceived(buffer: ByteArray?) {}

            override fun onEndOfSpeech() {
                _state.value = _state.value.copy(isListening = false, rmsAmplitude = 0f)
            }

            override fun onError(error: Int) {
                val msg = mapSpeechError(error)
                _state.value = _state.value.copy(
                    isListening = false,
                    rmsAmplitude = 0f,
                    lastError = msg
                )
                onErrorMessage(msg)
            }

            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val top = matches?.firstOrNull()?.trim().orEmpty()
                _state.value = _state.value.copy(
                    isListening = false,
                    partialText = top,
                    rmsAmplitude = 0f
                )
                val now = System.currentTimeMillis()
                if (top.isNotEmpty()) {
                    // Prevent duplicated rapid final transcript emissions
                    if (top.equals(lastTranscriptText, ignoreCase = true) && now - lastTranscriptTimeMs < 1500L) {
                        return
                    }
                    lastTranscriptText = top
                    lastTranscriptTimeMs = now
                    onFinalTranscript(top)
                } else {
                    onErrorMessage("No speech detected. Please try again.")
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    .orEmpty()
                if (partial.isNotEmpty()) {
                    _state.value = _state.value.copy(partialText = partial)
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, resolvedLangCode)
            if (language == FlactisLanguage.AUTO) {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "en-US")
            }
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            if (preferOffline && language == FlactisLanguage.ENGLISH) {
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            }
        }

        _state.value = _state.value.copy(isListening = true, lastError = null)
        recognizer.startListening(intent)
    }

    fun stopListening() {
        runCatching {
            speechRecognizer?.stopListening()
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        }
        speechRecognizer = null
        _state.value = _state.value.copy(isListening = false, rmsAmplitude = 0f)
    }

    private fun mapSpeechError(code: Int): String = when (code) {
        SpeechRecognizer.ERROR_AUDIO -> "Audio recording error."
        SpeechRecognizer.ERROR_CLIENT -> "Speech client cancelled."
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required."
        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
            "Offline speech model unavailable for this language. Install offline speech pack or connect briefly."
        SpeechRecognizer.ERROR_NO_MATCH -> "Sorry, I didn't catch that. Please repeat."
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Speech recognizer is busy. Try again."
        SpeechRecognizer.ERROR_SERVER -> "Speech recognition service error."
        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Listening timed out."
        else -> "Speech recognition error ($code)."
    }
}
