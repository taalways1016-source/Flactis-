package com.example.flactis.speech

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.example.flactis.commands.PersonalityResponder
import com.example.flactis.core.FlactisLanguage
import com.example.flactis.core.VoiceGender
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

data class TtsStatus(
    val isReady: Boolean = false,
    val isSpeaking: Boolean = false,
    val englishOfflineAvailable: Boolean = false,
    val urduAvailable: Boolean = false,
    val availableVoiceCount: Int = 0,
    val engineSummary: String = "Initializing TTS..."
)

class FlactisTtsManager(context: Context) {
    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null
    private var onUtteranceDoneCallback: (() -> Unit)? = null

    private val _status = MutableStateFlow(TtsStatus())
    val status: StateFlow<TtsStatus> = _status.asStateFlow()

    init {
        tts = TextToSpeech(appContext) { initCode ->
            if (initCode == TextToSpeech.SUCCESS) {
                val engine = tts
                if (engine != null) {
                    val enCheck = engine.isLanguageAvailable(Locale.US)
                    val urCheck = engine.isLanguageAvailable(Locale.forLanguageTag("ur-PK"))
                    val voicesCount = runCatching { engine.voices?.size ?: 0 }.getOrDefault(0)
                    engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            _status.value = _status.value.copy(isSpeaking = true)
                        }

                        override fun onDone(utteranceId: String?) {
                            _status.value = _status.value.copy(isSpeaking = false)
                            onUtteranceDoneCallback?.invoke()
                            onUtteranceDoneCallback = null
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            _status.value = _status.value.copy(isSpeaking = false)
                            onUtteranceDoneCallback?.invoke()
                            onUtteranceDoneCallback = null
                        }
                    })
                    _status.value = TtsStatus(
                        isReady = true,
                        isSpeaking = false,
                        englishOfflineAvailable = enCheck >= TextToSpeech.LANG_AVAILABLE,
                        urduAvailable = urCheck >= TextToSpeech.LANG_AVAILABLE,
                        availableVoiceCount = voicesCount,
                        engineSummary = "TTS ready • EN=${enCheck >= 0} • UR=${urCheck >= 0} • Voices=$voicesCount"
                    )
                }
            } else {
                _status.value = TtsStatus(
                    isReady = false,
                    engineSummary = "Android TextToSpeech engine unavailable on this device."
                )
            }
        }
    }

    fun speak(
        text: String,
        language: FlactisLanguage,
        gender: VoiceGender,
        rate: Float,
        pitch: Float,
        queueMode: Int = TextToSpeech.QUEUE_FLUSH,
        onDone: (() -> Unit)? = null
    ) {
        val engine = tts ?: return
        if (!_status.value.isReady || text.isBlank()) {
            onDone?.invoke()
            return
        }

        val resolvedLang = when (language) {
            FlactisLanguage.ENGLISH -> FlactisLanguage.ENGLISH
            FlactisLanguage.URDU -> FlactisLanguage.URDU
            FlactisLanguage.AUTO -> {
                if (PersonalityResponder.containsUrduScript(text)) FlactisLanguage.URDU else FlactisLanguage.ENGLISH
            }
        }

        val targetLocale = when (resolvedLang) {
            FlactisLanguage.URDU -> {
                val ur = Locale.forLanguageTag("ur-PK")
                if (engine.isLanguageAvailable(ur) >= TextToSpeech.LANG_AVAILABLE) ur else Locale.US
            }
            else -> Locale.US
        }
        engine.language = targetLocale

        val matchingVoice = runCatching {
            engine.voices?.firstOrNull { v ->
                v.locale.language == targetLocale.language &&
                    !v.isNetworkConnectionRequired &&
                    ((gender == VoiceGender.FEMALE && v.name.contains("female", ignoreCase = true)) ||
                        (gender == VoiceGender.MALE && v.name.contains("male", ignoreCase = true)))
            }
        }.getOrNull()

        if (matchingVoice != null) {
            engine.voice = matchingVoice
            engine.setPitch(pitch.coerceIn(0.5f, 2.0f))
        } else {
            val genderPitchOffset = if (gender == VoiceGender.MALE) 0.82f else 1.06f
            engine.setPitch((pitch * genderPitchOffset).coerceIn(0.5f, 2.0f))
        }

        onUtteranceDoneCallback = onDone
        engine.setSpeechRate(rate.coerceIn(0.5f, 2.0f))
        engine.speak(text, queueMode, null, UUID.randomUUID().toString())
    }

    fun stop() {
        onUtteranceDoneCallback = null
        tts?.stop()
        _status.value = _status.value.copy(isSpeaking = false)
    }

    fun shutdown() {
        onUtteranceDoneCallback = null
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
