package com.example.flactis.core

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.flactis.commands.PersonalityMode
import com.example.flactis.themes.AnimationLevel
import com.example.flactis.themes.BackgroundStyle
import com.example.flactis.themes.ButtonStyle
import com.example.flactis.themes.CardStyle
import com.example.flactis.themes.CustomThemeRecord
import com.example.flactis.themes.FontChoice
import com.example.flactis.themes.IconStyle
import com.example.flactis.themes.OrbAppearance
import com.example.flactis.themes.ThemeAppearanceMode
import com.example.flactis.themes.ThemeJsonLoader
import com.example.flactis.themes.WaveformStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.flactisDataStore: DataStore<Preferences> by preferencesDataStore(name = "flactis_prefs")

enum class VoiceGender(val label: String) {
    FEMALE("Female"),
    MALE("Male")
}

enum class FlactisLanguage(val code: String, val label: String) {
    ENGLISH("en-US", "English"),
    URDU("ur-PK", "Urdu (اردو)"),
    AUTO("auto", "Both / Automatic")
}

enum class SttEngineMode(val label: String, val subtitle: String) {
    AUTO_HYBRID("Hybrid Auto", "HF Backend for English accent + Android STT for Urdu/Offline"),
    ANDROID_NATIVE("Android On-Device / System", "Native Android SpeechRecognizer (English + Urdu)"),
    HF_BACKEND("Hugging Face Personal STT", "Wav2Vec2ForCTC English Accent Backend Proxy")
}

enum class TtsEngineMode(val label: String) {
    ANDROID_NATIVE("Android Native TTS"),
    FISH_AUDIO("Fish Audio API (Optional)")
}

data class FlactisSettingsState(
    val themeId: String = "holographic_blue",
    val customPrimaryHex: String = "",
    val customSecondaryHex: String = "",
    val appearanceMode: ThemeAppearanceMode = ThemeAppearanceMode.THEME_DEFAULT,
    val orbAppearance: OrbAppearance = OrbAppearance.HOLOGRAM_RINGS,
    val buttonStyle: ButtonStyle = ButtonStyle.GLASS_GLOW,
    val cardStyle: CardStyle = CardStyle.GLASS_BLUR,
    val iconStyle: IconStyle = IconStyle.NEON_GLOW,
    val waveformStyle: WaveformStyle = WaveformStyle.DUAL_TONE_WAVE,
    val fontChoice: FontChoice = FontChoice.SPACE_GROTESK,
    val animationLevel: AnimationLevel = AnimationLevel.HIGH,
    val backgroundOverride: BackgroundStyle? = null,
    val surfaceAlpha: Float = 0.80f,
    val glowIntensity: Float = 0.70f,
    val borderRadiusDp: Float = 20f,
    val fontScale: Float = 1.0f,
    val animationSpeedMultiplier: Float = 1.0f,
    val customThemesJson: String = "[]",
    val activationBarEnabled: Boolean = true,
    val language: FlactisLanguage = FlactisLanguage.ENGLISH,
    val autoDetectLanguage: Boolean = true,
    val personalityMode: PersonalityMode = PersonalityMode.FRIENDLY,
    val sttEngineMode: SttEngineMode = SttEngineMode.AUTO_HYBRID,
    val hfBackendUrl: String = "",
    val ttsEngineMode: TtsEngineMode = TtsEngineMode.ANDROID_NATIVE,
    val fishAudioModel: String = "s3-pro",
    val fishAudioVoiceId: String = "",
    val fishAudioSpeed: Float = 1.0f,
    val fishAudioVolume: Float = 0.90f,
    val voiceGender: VoiceGender = VoiceGender.FEMALE,
    val speechRate: Float = 1.0f,
    val speechPitch: Float = 1.0f,
    val speakResponsesAloud: Boolean = true,
    val voiceSensitivity: Float = 0.75f,
    val audioFeedback: Boolean = true,
    val hapticVibration: Boolean = true,
    val continuousListening: Boolean = false,
    val continuousConversationMode: Boolean = false,
    val saveConversationHistory: Boolean = true,
    val onboardingCompleted: Boolean = false,
    val customWakePhrases: List<String> = listOf("Hey Flactis", "Hi Flactis"),
    val floatingBubbleEnabled: Boolean = false,
    val notificationReaderEnabled: Boolean = false,
    val notificationPrivacyMode: Boolean = true,
    val readSensitiveNotifications: Boolean = false,
    val allowedNotificationPackages: Set<String> = emptySet(),
    val mutedNotificationPackages: Set<String> = emptySet(),
    val pinHash: String = "",
    val pinSalt: String = "",
    val pinEnabled: Boolean = false,
    val lockSettingsWithPin: Boolean = false,
    val voiceVerificationEnabled: Boolean = false,
    val enrolledVoicePhrase: String = "Flactis unlock command core",
    val guestModeEnabled: Boolean = false,
    val guestAllowedActions: Set<String> = setOf("OPEN_APP", "FLASHLIGHT", "TIME_DATE", "WEATHER_SHORTCUT", "MEDIA_PLAYBACK", "SEARCH_WEB"),
    val confirmSensitiveCommands: Boolean = true,
    val filesTreeUri: String = "",
    val musicTreeUri: String = "",
    val customRoutinesJson: String = "[]"
)

class FlactisPreferences(private val context: Context) {

    private object Keys {
        val THEME_ID = stringPreferencesKey("theme_id")
        val CUSTOM_PRIMARY = stringPreferencesKey("custom_primary_hex")
        val CUSTOM_SECONDARY = stringPreferencesKey("custom_secondary_hex")
        val APPEARANCE_MODE = stringPreferencesKey("appearance_mode")
        val ORB_APPEARANCE = stringPreferencesKey("orb_appearance")
        val BUTTON_STYLE = stringPreferencesKey("button_style")
        val CARD_STYLE = stringPreferencesKey("card_style")
        val ICON_STYLE = stringPreferencesKey("icon_style")
        val WAVEFORM_STYLE = stringPreferencesKey("waveform_style")
        val FONT_CHOICE = stringPreferencesKey("font_choice")
        val ANIMATION_LEVEL = stringPreferencesKey("animation_level")
        val BACKGROUND_OVERRIDE = stringPreferencesKey("background_override")
        val SURFACE_ALPHA = floatPreferencesKey("surface_alpha")
        val GLOW_INTENSITY = floatPreferencesKey("glow_intensity")
        val BORDER_RADIUS = floatPreferencesKey("border_radius_dp")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val ANIM_SPEED = floatPreferencesKey("anim_speed_mult")
        val CUSTOM_THEMES_JSON = stringPreferencesKey("custom_themes_json")
        val ACTIVATION_BAR = booleanPreferencesKey("activation_bar_enabled")
        val LANGUAGE = stringPreferencesKey("language_code")
        val AUTO_DETECT_LANG = booleanPreferencesKey("auto_detect_lang")
        val PERSONALITY_MODE = stringPreferencesKey("personality_mode")
        val STT_ENGINE_MODE = stringPreferencesKey("stt_engine_mode")
        val HF_BACKEND_URL = stringPreferencesKey("hf_backend_url")
        val TTS_ENGINE_MODE = stringPreferencesKey("tts_engine_mode")
        val FISH_MODEL = stringPreferencesKey("fish_audio_model")
        val FISH_VOICE_ID = stringPreferencesKey("fish_audio_voice_id")
        val FISH_SPEED = floatPreferencesKey("fish_audio_speed")
        val FISH_VOLUME = floatPreferencesKey("fish_audio_volume")
        val VOICE_GENDER = stringPreferencesKey("voice_gender")
        val SPEECH_RATE = floatPreferencesKey("speech_rate")
        val SPEECH_PITCH = floatPreferencesKey("speech_pitch")
        val SPEAK_RESPONSES = booleanPreferencesKey("speak_responses")
        val VOICE_SENSITIVITY = floatPreferencesKey("voice_sensitivity")
        val AUDIO_FEEDBACK = booleanPreferencesKey("audio_feedback")
        val HAPTIC_VIBRATION = booleanPreferencesKey("haptic_vibration")
        val CONTINUOUS_LISTENING = booleanPreferencesKey("continuous_listening")
        val CONTINUOUS_CONVERSATION = booleanPreferencesKey("continuous_conversation_mode")
        val SAVE_HISTORY = booleanPreferencesKey("save_conversation_history")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val WAKE_PHRASES = stringPreferencesKey("wake_phrases_csv")
        val FLOATING_BUBBLE = booleanPreferencesKey("floating_bubble_enabled")
        val NOTIF_READER = booleanPreferencesKey("notif_reader_enabled")
        val NOTIF_PRIVACY = booleanPreferencesKey("notif_privacy_mode")
        val NOTIF_SENSITIVE = booleanPreferencesKey("notif_read_sensitive")
        val NOTIF_ALLOWED_PKGS = stringPreferencesKey("notif_allowed_pkgs")
        val NOTIF_MUTED_PKGS = stringPreferencesKey("notif_muted_pkgs")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val PIN_SALT = stringPreferencesKey("pin_salt")
        val PIN_ENABLED = booleanPreferencesKey("pin_enabled")
        val LOCK_SETTINGS = booleanPreferencesKey("lock_settings")
        val VOICE_VERIF = booleanPreferencesKey("voice_verif_enabled")
        val ENROLLED_PHRASE = stringPreferencesKey("enrolled_voice_phrase")
        val GUEST_MODE = booleanPreferencesKey("guest_mode_enabled")
        val GUEST_ALLOWED = stringPreferencesKey("guest_allowed_actions")
        val CONFIRM_SENSITIVE = booleanPreferencesKey("confirm_sensitive_commands")
        val FILES_TREE_URI = stringPreferencesKey("files_tree_uri")
        val MUSIC_TREE_URI = stringPreferencesKey("music_tree_uri")
        val CUSTOM_ROUTINES_JSON = stringPreferencesKey("custom_routines_json")
    }

    val settingsFlow: Flow<FlactisSettingsState> = context.flactisDataStore.data.map { prefs ->
        val defaultState = FlactisSettingsState()
        FlactisSettingsState(
            themeId = ThemeJsonLoader.mapLegacyThemeId(prefs[Keys.THEME_ID] ?: defaultState.themeId),
            customPrimaryHex = prefs[Keys.CUSTOM_PRIMARY] ?: "",
            customSecondaryHex = prefs[Keys.CUSTOM_SECONDARY] ?: "",
            appearanceMode = enumValueOrDefault(prefs[Keys.APPEARANCE_MODE], defaultState.appearanceMode),
            orbAppearance = enumValueOrDefault(prefs[Keys.ORB_APPEARANCE], defaultState.orbAppearance),
            buttonStyle = enumValueOrDefault(prefs[Keys.BUTTON_STYLE], defaultState.buttonStyle),
            cardStyle = enumValueOrDefault(prefs[Keys.CARD_STYLE], defaultState.cardStyle),
            iconStyle = enumValueOrDefault(prefs[Keys.ICON_STYLE], defaultState.iconStyle),
            waveformStyle = enumValueOrDefault(prefs[Keys.WAVEFORM_STYLE], defaultState.waveformStyle),
            fontChoice = enumValueOrDefault(prefs[Keys.FONT_CHOICE], defaultState.fontChoice),
            animationLevel = enumValueOrDefault(prefs[Keys.ANIMATION_LEVEL], defaultState.animationLevel),
            backgroundOverride = prefs[Keys.BACKGROUND_OVERRIDE]?.let { name ->
                BackgroundStyle.entries.firstOrNull { it.name == name }
            },
            surfaceAlpha = prefs[Keys.SURFACE_ALPHA] ?: defaultState.surfaceAlpha,
            glowIntensity = prefs[Keys.GLOW_INTENSITY] ?: defaultState.glowIntensity,
            borderRadiusDp = prefs[Keys.BORDER_RADIUS] ?: defaultState.borderRadiusDp,
            fontScale = prefs[Keys.FONT_SCALE] ?: defaultState.fontScale,
            animationSpeedMultiplier = prefs[Keys.ANIM_SPEED] ?: defaultState.animationSpeedMultiplier,
            customThemesJson = prefs[Keys.CUSTOM_THEMES_JSON] ?: "[]",
            activationBarEnabled = prefs[Keys.ACTIVATION_BAR] ?: defaultState.activationBarEnabled,
            language = FlactisLanguage.entries.firstOrNull { it.code == prefs[Keys.LANGUAGE] }
                ?: defaultState.language,
            autoDetectLanguage = prefs[Keys.AUTO_DETECT_LANG] ?: defaultState.autoDetectLanguage,
            personalityMode = enumValueOrDefault(prefs[Keys.PERSONALITY_MODE], defaultState.personalityMode),
            sttEngineMode = enumValueOrDefault(prefs[Keys.STT_ENGINE_MODE], defaultState.sttEngineMode),
            hfBackendUrl = prefs[Keys.HF_BACKEND_URL] ?: "",
            ttsEngineMode = enumValueOrDefault(prefs[Keys.TTS_ENGINE_MODE], defaultState.ttsEngineMode),
            fishAudioModel = prefs[Keys.FISH_MODEL] ?: defaultState.fishAudioModel,
            fishAudioVoiceId = prefs[Keys.FISH_VOICE_ID] ?: "",
            fishAudioSpeed = prefs[Keys.FISH_SPEED] ?: defaultState.fishAudioSpeed,
            fishAudioVolume = prefs[Keys.FISH_VOLUME] ?: defaultState.fishAudioVolume,
            voiceGender = enumValueOrDefault(prefs[Keys.VOICE_GENDER], defaultState.voiceGender),
            speechRate = prefs[Keys.SPEECH_RATE] ?: defaultState.speechRate,
            speechPitch = prefs[Keys.SPEECH_PITCH] ?: defaultState.speechPitch,
            speakResponsesAloud = prefs[Keys.SPEAK_RESPONSES] ?: defaultState.speakResponsesAloud,
            voiceSensitivity = prefs[Keys.VOICE_SENSITIVITY] ?: defaultState.voiceSensitivity,
            audioFeedback = prefs[Keys.AUDIO_FEEDBACK] ?: defaultState.audioFeedback,
            hapticVibration = prefs[Keys.HAPTIC_VIBRATION] ?: defaultState.hapticVibration,
            continuousListening = prefs[Keys.CONTINUOUS_LISTENING] ?: defaultState.continuousListening,
            continuousConversationMode = prefs[Keys.CONTINUOUS_CONVERSATION] ?: defaultState.continuousConversationMode,
            saveConversationHistory = prefs[Keys.SAVE_HISTORY] ?: defaultState.saveConversationHistory,
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: defaultState.onboardingCompleted,
            customWakePhrases = prefs[Keys.WAKE_PHRASES]
                ?.split("|")
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                ?.ifEmpty { defaultState.customWakePhrases }
                ?: defaultState.customWakePhrases,
            floatingBubbleEnabled = prefs[Keys.FLOATING_BUBBLE] ?: defaultState.floatingBubbleEnabled,
            notificationReaderEnabled = prefs[Keys.NOTIF_READER] ?: defaultState.notificationReaderEnabled,
            notificationPrivacyMode = prefs[Keys.NOTIF_PRIVACY] ?: defaultState.notificationPrivacyMode,
            readSensitiveNotifications = prefs[Keys.NOTIF_SENSITIVE] ?: defaultState.readSensitiveNotifications,
            allowedNotificationPackages = parseSet(prefs[Keys.NOTIF_ALLOWED_PKGS]),
            mutedNotificationPackages = parseSet(prefs[Keys.NOTIF_MUTED_PKGS]),
            pinHash = prefs[Keys.PIN_HASH] ?: "",
            pinSalt = prefs[Keys.PIN_SALT] ?: "",
            pinEnabled = prefs[Keys.PIN_ENABLED] ?: false,
            lockSettingsWithPin = prefs[Keys.LOCK_SETTINGS] ?: false,
            voiceVerificationEnabled = prefs[Keys.VOICE_VERIF] ?: false,
            enrolledVoicePhrase = prefs[Keys.ENROLLED_PHRASE] ?: defaultState.enrolledVoicePhrase,
            guestModeEnabled = prefs[Keys.GUEST_MODE] ?: false,
            guestAllowedActions = prefs[Keys.GUEST_ALLOWED]?.let { parseSet(it) }
                ?: defaultState.guestAllowedActions,
            confirmSensitiveCommands = prefs[Keys.CONFIRM_SENSITIVE] ?: true,
            filesTreeUri = prefs[Keys.FILES_TREE_URI] ?: "",
            musicTreeUri = prefs[Keys.MUSIC_TREE_URI] ?: "",
            customRoutinesJson = prefs[Keys.CUSTOM_ROUTINES_JSON] ?: "[]"
        )
    }

    suspend fun updateTheme(themeId: String) {
        context.flactisDataStore.edit { it[Keys.THEME_ID] = themeId }
    }

    suspend fun updateCustomColors(primaryHex: String, secondaryHex: String) {
        context.flactisDataStore.edit {
            it[Keys.CUSTOM_PRIMARY] = primaryHex.trim()
            it[Keys.CUSTOM_SECONDARY] = secondaryHex.trim()
        }
    }

    suspend fun updateAppearanceMode(mode: ThemeAppearanceMode) {
        context.flactisDataStore.edit { it[Keys.APPEARANCE_MODE] = mode.name }
    }

    suspend fun updateOrbAppearance(orb: OrbAppearance) {
        context.flactisDataStore.edit { it[Keys.ORB_APPEARANCE] = orb.name }
    }

    suspend fun updateButtonStyle(style: ButtonStyle) {
        context.flactisDataStore.edit { it[Keys.BUTTON_STYLE] = style.name }
    }

    suspend fun updateCardStyle(style: CardStyle) {
        context.flactisDataStore.edit { it[Keys.CARD_STYLE] = style.name }
    }

    suspend fun updateIconStyle(style: IconStyle) {
        context.flactisDataStore.edit { it[Keys.ICON_STYLE] = style.name }
    }

    suspend fun updateWaveformStyle(style: WaveformStyle) {
        context.flactisDataStore.edit { it[Keys.WAVEFORM_STYLE] = style.name }
    }

    suspend fun updateFontChoice(choice: FontChoice) {
        context.flactisDataStore.edit { it[Keys.FONT_CHOICE] = choice.name }
    }

    suspend fun updateAnimationLevel(level: AnimationLevel) {
        context.flactisDataStore.edit { it[Keys.ANIMATION_LEVEL] = level.name }
    }

    suspend fun updateBackgroundOverride(style: BackgroundStyle?) {
        context.flactisDataStore.edit {
            if (style == null) it.remove(Keys.BACKGROUND_OVERRIDE)
            else it[Keys.BACKGROUND_OVERRIDE] = style.name
        }
    }

    suspend fun updateThemeSliders(
        surfaceAlpha: Float,
        glowIntensity: Float,
        borderRadiusDp: Float,
        fontScale: Float,
        animSpeed: Float
    ) {
        context.flactisDataStore.edit {
            it[Keys.SURFACE_ALPHA] = surfaceAlpha.coerceIn(0.35f, 0.98f)
            it[Keys.GLOW_INTENSITY] = glowIntensity.coerceIn(0f, 1f)
            it[Keys.BORDER_RADIUS] = borderRadiusDp.coerceIn(6f, 32f)
            it[Keys.FONT_SCALE] = fontScale.coerceIn(0.85f, 1.3f)
            it[Keys.ANIM_SPEED] = animSpeed.coerceIn(0.5f, 2.0f)
        }
    }

    suspend fun saveCustomThemes(records: List<CustomThemeRecord>) {
        context.flactisDataStore.edit {
            it[Keys.CUSTOM_THEMES_JSON] = CustomThemeRecord.toJsonArrayString(records)
        }
    }

    suspend fun resetThemeCustomization() {
        context.flactisDataStore.edit {
            it[Keys.THEME_ID] = "holographic_blue"
            it[Keys.CUSTOM_PRIMARY] = ""
            it[Keys.CUSTOM_SECONDARY] = ""
            it[Keys.APPEARANCE_MODE] = ThemeAppearanceMode.THEME_DEFAULT.name
            it[Keys.ORB_APPEARANCE] = OrbAppearance.HOLOGRAM_RINGS.name
            it[Keys.BUTTON_STYLE] = ButtonStyle.GLASS_GLOW.name
            it[Keys.CARD_STYLE] = CardStyle.GLASS_BLUR.name
            it[Keys.ICON_STYLE] = IconStyle.NEON_GLOW.name
            it[Keys.WAVEFORM_STYLE] = WaveformStyle.DUAL_TONE_WAVE.name
            it[Keys.FONT_CHOICE] = FontChoice.SPACE_GROTESK.name
            it[Keys.ANIMATION_LEVEL] = AnimationLevel.HIGH.name
            it.remove(Keys.BACKGROUND_OVERRIDE)
            it[Keys.SURFACE_ALPHA] = 0.80f
            it[Keys.GLOW_INTENSITY] = 0.70f
            it[Keys.BORDER_RADIUS] = 20f
            it[Keys.FONT_SCALE] = 1.0f
            it[Keys.ANIM_SPEED] = 1.0f
        }
    }

    suspend fun updateActivationBarEnabled(enabled: Boolean) {
        context.flactisDataStore.edit { it[Keys.ACTIVATION_BAR] = enabled }
    }

    suspend fun updateLanguage(language: FlactisLanguage) {
        context.flactisDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun updateAutoDetectLanguage(enabled: Boolean) {
        context.flactisDataStore.edit { it[Keys.AUTO_DETECT_LANG] = enabled }
    }

    suspend fun updatePersonalityMode(mode: PersonalityMode) {
        context.flactisDataStore.edit { it[Keys.PERSONALITY_MODE] = mode.name }
    }

    suspend fun updateSttSettings(mode: SttEngineMode, hfBackendUrl: String) {
        context.flactisDataStore.edit {
            it[Keys.STT_ENGINE_MODE] = mode.name
            it[Keys.HF_BACKEND_URL] = hfBackendUrl.trim()
        }
    }

    suspend fun updateFishAudioSettings(
        ttsMode: TtsEngineMode,
        model: String,
        voiceId: String,
        speed: Float,
        volume: Float
    ) {
        context.flactisDataStore.edit {
            it[Keys.TTS_ENGINE_MODE] = ttsMode.name
            it[Keys.FISH_MODEL] = model.trim().ifBlank { "s3-pro" }
            it[Keys.FISH_VOICE_ID] = voiceId.trim()
            it[Keys.FISH_SPEED] = speed.coerceIn(0.5f, 2.0f)
            it[Keys.FISH_VOLUME] = volume.coerceIn(0f, 1f)
        }
    }

    suspend fun updateVoiceSettings(gender: VoiceGender, rate: Float, pitch: Float, speakAloud: Boolean) {
        context.flactisDataStore.edit {
            it[Keys.VOICE_GENDER] = gender.name
            it[Keys.SPEECH_RATE] = rate.coerceIn(0.5f, 2.0f)
            it[Keys.SPEECH_PITCH] = pitch.coerceIn(0.5f, 2.0f)
            it[Keys.SPEAK_RESPONSES] = speakAloud
        }
    }

    suspend fun updateInteractionToggles(
        sensitivity: Float,
        audioFeedback: Boolean,
        haptic: Boolean,
        continuousConversation: Boolean
    ) {
        context.flactisDataStore.edit {
            it[Keys.VOICE_SENSITIVITY] = sensitivity.coerceIn(0.1f, 1.0f)
            it[Keys.AUDIO_FEEDBACK] = audioFeedback
            it[Keys.HAPTIC_VIBRATION] = haptic
            it[Keys.CONTINUOUS_CONVERSATION] = continuousConversation
        }
    }

    suspend fun updateSaveHistory(save: Boolean) {
        context.flactisDataStore.edit { it[Keys.SAVE_HISTORY] = save }
    }

    suspend fun markOnboardingCompleted(completed: Boolean) {
        context.flactisDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun updateContinuousListening(enabled: Boolean) {
        context.flactisDataStore.edit { it[Keys.CONTINUOUS_LISTENING] = enabled }
    }

    suspend fun updateWakePhrases(phrases: List<String>) {
        context.flactisDataStore.edit {
            it[Keys.WAKE_PHRASES] = phrases.joinToString("|")
        }
    }

    suspend fun updateFloatingBubble(enabled: Boolean) {
        context.flactisDataStore.edit { it[Keys.FLOATING_BUBBLE] = enabled }
    }

    suspend fun updateNotificationSettings(
        readerEnabled: Boolean,
        privacyMode: Boolean,
        readSensitive: Boolean
    ) {
        context.flactisDataStore.edit {
            it[Keys.NOTIF_READER] = readerEnabled
            it[Keys.NOTIF_PRIVACY] = privacyMode
            it[Keys.NOTIF_SENSITIVE] = readSensitive
        }
    }

    suspend fun updateNotificationPackageRules(allowed: Set<String>, muted: Set<String>) {
        context.flactisDataStore.edit {
            it[Keys.NOTIF_ALLOWED_PKGS] = allowed.joinToString("|")
            it[Keys.NOTIF_MUTED_PKGS] = muted.joinToString("|")
        }
    }

    suspend fun savePin(hash: String, salt: String, enabled: Boolean) {
        context.flactisDataStore.edit {
            it[Keys.PIN_HASH] = hash
            it[Keys.PIN_SALT] = salt
            it[Keys.PIN_ENABLED] = enabled
        }
    }

    suspend fun updateSecurityToggles(
        lockSettings: Boolean,
        voiceVerification: Boolean,
        enrolledPhrase: String,
        guestMode: Boolean,
        guestAllowedActions: Set<String>,
        confirmSensitive: Boolean
    ) {
        context.flactisDataStore.edit {
            it[Keys.LOCK_SETTINGS] = lockSettings
            it[Keys.VOICE_VERIF] = voiceVerification
            it[Keys.ENROLLED_PHRASE] = enrolledPhrase
            it[Keys.GUEST_MODE] = guestMode
            it[Keys.GUEST_ALLOWED] = guestAllowedActions.joinToString("|")
            it[Keys.CONFIRM_SENSITIVE] = confirmSensitive
        }
    }

    suspend fun updateFilesTreeUri(uri: String) {
        context.flactisDataStore.edit { it[Keys.FILES_TREE_URI] = uri }
    }

    suspend fun updateMusicTreeUri(uri: String) {
        context.flactisDataStore.edit { it[Keys.MUSIC_TREE_URI] = uri }
    }

    suspend fun saveCustomRoutinesJson(json: String) {
        context.flactisDataStore.edit { it[Keys.CUSTOM_ROUTINES_JSON] = json }
    }

    suspend fun clearAllPreferences() {
        context.flactisDataStore.edit { it.clear() }
    }

    private fun parseSet(raw: String?): Set<String> {
        if (raw.isNullOrBlank()) return emptySet()
        return raw.split("|").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
    }

    private inline fun <reified T : Enum<T>> enumValueOrDefault(name: String?, default: T): T {
        if (name == null) return default
        return enumValues<T>().firstOrNull { it.name == name } ?: default
    }
}
