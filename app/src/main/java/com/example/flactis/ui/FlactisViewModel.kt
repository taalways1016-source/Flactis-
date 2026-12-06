package com.example.flactis.ui

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.CountDownTimer
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.flactis.accessibility.FlactisAccessibilityService
import com.example.flactis.applications.InstalledAppInfo
import com.example.flactis.applications.InstalledAppsManager
import com.example.flactis.browser.BrowserControlManager
import com.example.flactis.calls.CallsContactsManager
import com.example.flactis.calls.FlactisContact
import com.example.flactis.calls.RecentCallEntry
import com.example.flactis.commands.CommandExecutionResult
import com.example.flactis.commands.CommandPipelineTrace
import com.example.flactis.commands.FlactisCommandExecutor
import com.example.flactis.commands.PendingCommandConfirmation
import com.example.flactis.commands.PersonalityMode
import com.example.flactis.commands.RoutinesRegistry
import com.example.flactis.commands.RuleBasedCommandEngine
import com.example.flactis.commands.SmartRoutine
import com.example.flactis.core.FlactisLanguage
import com.example.flactis.core.FlactisPreferences
import com.example.flactis.core.FlactisSettingsState
import com.example.flactis.core.SttEngineMode
import com.example.flactis.core.TtsEngineMode
import com.example.flactis.core.VoiceGender
import com.example.flactis.files.CameraMediaManager
import com.example.flactis.files.FileCategory
import com.example.flactis.files.FilesGalleryManager
import com.example.flactis.files.ManagedFileItem
import com.example.flactis.floating.FlactisOverlayService
import com.example.flactis.floating.FloatingAssistantState
import com.example.flactis.huggingface.AudioWavRecorder
import com.example.flactis.huggingface.BucketFileEntry
import com.example.flactis.huggingface.BucketInspectionReport
import com.example.flactis.huggingface.DeviceHardwareStatus
import com.example.flactis.huggingface.HuggingFaceBucketManager
import com.example.flactis.huggingface.HuggingFaceSttClient
import com.example.flactis.huggingface.ModelDownloadState
import com.example.flactis.memory.CommandHistoryEntity
import com.example.flactis.memory.FlactisDatabase
import com.example.flactis.memory.FrequentIntentStat
import com.example.flactis.memory.MemoryCategory
import com.example.flactis.memory.MemoryEntry
import com.example.flactis.memory.MemoryRepository
import com.example.flactis.memory.ReminderEntity
import com.example.flactis.messaging.MessagingManager
import com.example.flactis.music.MusicManager
import com.example.flactis.music.MusicPlaybackState
import com.example.flactis.notifications.CapturedNotification
import com.example.flactis.notifications.FlactisNotificationListenerService
import com.example.flactis.reminders.ReminderScheduler
import com.example.flactis.security.FlactisSecurityManager
import com.example.flactis.security.SecureKeyVault
import com.example.flactis.settings.BatterySnapshot
import com.example.flactis.settings.ConnectivitySnapshot
import com.example.flactis.settings.DeviceHealthSnapshot
import com.example.flactis.settings.DisplaySnapshot
import com.example.flactis.settings.FlactisPermissionStatus
import com.example.flactis.settings.PermissionCenterManager
import com.example.flactis.settings.SystemControlManager
import com.example.flactis.settings.VolumeSnapshot
import com.example.flactis.social.SocialControlManager
import com.example.flactis.speech.FishAudioEngine
import com.example.flactis.speech.FishAudioStatus
import com.example.flactis.speech.FlactisTtsManager
import com.example.flactis.speech.TtsStatus
import com.example.flactis.themes.AnimationLevel
import com.example.flactis.themes.BackgroundStyle
import com.example.flactis.themes.ButtonStyle
import com.example.flactis.themes.CardStyle
import com.example.flactis.themes.CustomThemeRecord
import com.example.flactis.themes.FlactisThemeSpec
import com.example.flactis.themes.FontChoice
import com.example.flactis.themes.IconStyle
import com.example.flactis.themes.OrbAppearance
import com.example.flactis.themes.ThemeAppearanceMode
import com.example.flactis.themes.ThemeJsonLoader
import com.example.flactis.themes.WaveformStyle
import com.example.flactis.voice.FlactisSpeechManager
import com.example.flactis.voice.FlactisVoiceService
import com.example.flactis.voice.SpeechState
import com.example.flactis.youtube.YouTubeControlManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class OrbVisualState(val label: String) {
    IDLE("Idle"),
    LISTENING("Listening"),
    PROCESSING("Processing"),
    EXECUTING("Executing"),
    SPEAKING("Speaking"),
    ERROR("Error"),
    LOCKED("Locked"),
    WAKE_UP("Wake-up"),
    SLEEP("Sleep")
}

data class ActiveTimerState(
    val isRunning: Boolean = false,
    val label: String = "",
    val remainingMillis: Long = 0L,
    val totalMillis: Long = 0L
)

data class ConversationTurn(
    val id: Long,
    val userText: String,
    val assistantText: String,
    val engineTag: String,
    val timestamp: Long = System.currentTimeMillis()
)

class FlactisViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext

    val preferences = FlactisPreferences(appContext)
    val builtInThemes: List<FlactisThemeSpec> = ThemeJsonLoader.loadThemes(appContext)

    private val database = FlactisDatabase.getInstance(appContext)
    val memoryRepository = MemoryRepository(database)

    val appsManager = InstalledAppsManager(appContext)
    val systemControlManager = SystemControlManager(appContext)
    val permissionCenterManager = PermissionCenterManager(appContext, systemControlManager)
    val callsManager = CallsContactsManager(appContext)
    val messagingManager = MessagingManager(appContext)
    val browserManager = BrowserControlManager(appContext)
    val youTubeManager = YouTubeControlManager(appContext)
    val musicManager = MusicManager(appContext)
    val socialManager = SocialControlManager(appContext)
    val filesManager = FilesGalleryManager(appContext)
    val cameraMediaManager = CameraMediaManager(appContext)
    val ttsManager = FlactisTtsManager(appContext)
    val fishAudioEngine = FishAudioEngine(appContext)
    val keyVault = SecureKeyVault(appContext)
    val hfBucketManager = HuggingFaceBucketManager(appContext)
    val hfSttClient = HuggingFaceSttClient()
    private val wavRecorder = AudioWavRecorder()
    val commandEngine = RuleBasedCommandEngine()

    val settingsState: StateFlow<FlactisSettingsState> = preferences.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = FlactisSettingsState()
    )

    val customThemeRecords: StateFlow<List<CustomThemeRecord>> = settingsState
        .combine(MutableStateFlow(Unit)) { prefs, _ ->
            CustomThemeRecord.fromJsonArrayString(prefs.customThemesJson)
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val themes: List<FlactisThemeSpec>
        get() = builtInThemes + customThemeRecords.value.map { it.toThemeSpec() }

    val allThemes: StateFlow<List<FlactisThemeSpec>> = customThemeRecords
        .combine(MutableStateFlow(builtInThemes)) { custom, builtIn ->
            builtIn + custom.map { it.toThemeSpec() }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, builtInThemes)

    val activeThemeSpec: StateFlow<FlactisThemeSpec> = settingsState
        .combine(allThemes) { prefs, list ->
            val resolvedId = ThemeJsonLoader.mapLegacyThemeId(prefs.themeId)
            val base = list.firstOrNull { it.id == resolvedId } ?: list.first()
            val primary = prefs.customPrimaryHex.takeIf { it.isNotBlank() }?.let { ThemeJsonLoader.parseHexColor(it) } ?: base.primary
            val secondary = prefs.customSecondaryHex.takeIf { it.isNotBlank() }?.let { ThemeJsonLoader.parseHexColor(it) } ?: base.secondary
            base.copy(primary = primary, secondary = secondary, borderGlow = primary)
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, builtInThemes.first())

    private val _orbState = MutableStateFlow(OrbVisualState.IDLE)
    val orbState: StateFlow<OrbVisualState> = _orbState.asStateFlow()

    private val _statusBanner = MutableStateFlow("Tap the orb or say \"Hey Flactis\"")
    val statusBanner: StateFlow<String> = _statusBanner.asStateFlow()

    private val _liveTranscript = MutableStateFlow("")
    val liveTranscript: StateFlow<String> = _liveTranscript.asStateFlow()

    private val _lastResponseText = MutableStateFlow("")
    val lastResponseText: StateFlow<String> = _lastResponseText.asStateFlow()

    private val _hfRecordingAmplitude = MutableStateFlow(0f)
    val hfRecordingAmplitude: StateFlow<Float> = _hfRecordingAmplitude.asStateFlow()

    private val _isHfRecording = MutableStateFlow(false)
    val isHfRecording: StateFlow<Boolean> = _isHfRecording.asStateFlow()

    private val _hfBackendHealth = MutableStateFlow("Not tested (enter backend URL running backend/hf_stt_server.py)")
    val hfBackendHealth: StateFlow<String> = _hfBackendHealth.asStateFlow()

    private val _conversationTurns = MutableStateFlow<List<ConversationTurn>>(emptyList())
    val conversationTurns: StateFlow<List<ConversationTurn>> = _conversationTurns.asStateFlow()

    private val _hasFishKey = MutableStateFlow(resolveEffectiveFishApiKey().isNotBlank())
    val hasFishKey: StateFlow<Boolean> = _hasFishKey.asStateFlow()

    private val _fishKeySource = MutableStateFlow(resolveFishKeySourceLabel())
    val fishKeySource: StateFlow<String> = _fishKeySource.asStateFlow()

    private val _pendingConfirmation = MutableStateFlow<PendingCommandConfirmation?>(null)
    val pendingConfirmation: StateFlow<PendingCommandConfirmation?> = _pendingConfirmation.asStateFlow()

    private val _isLocked = MutableStateFlow(false)
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

    private val _contacts = MutableStateFlow<List<FlactisContact>>(emptyList())
    val contacts: StateFlow<List<FlactisContact>> = _contacts.asStateFlow()

    private val _recentCalls = MutableStateFlow<List<RecentCallEntry>>(emptyList())
    val recentCalls: StateFlow<List<RecentCallEntry>> = _recentCalls.asStateFlow()

    private val _managedFiles = MutableStateFlow<List<ManagedFileItem>>(emptyList())
    val managedFiles: StateFlow<List<ManagedFileItem>> = _managedFiles.asStateFlow()

    private val _batterySnapshot = MutableStateFlow(systemControlManager.getBatterySnapshot())
    val batterySnapshot: StateFlow<BatterySnapshot> = _batterySnapshot.asStateFlow()

    private val _volumeSnapshot = MutableStateFlow(systemControlManager.getVolumeSnapshot())
    val volumeSnapshot: StateFlow<VolumeSnapshot> = _volumeSnapshot.asStateFlow()

    private val _connectivitySnapshot = MutableStateFlow(systemControlManager.getConnectivitySnapshot())
    val connectivitySnapshot: StateFlow<ConnectivitySnapshot> = _connectivitySnapshot.asStateFlow()

    private val _displaySnapshot = MutableStateFlow(systemControlManager.getDisplaySnapshot())
    val displaySnapshot: StateFlow<DisplaySnapshot> = _displaySnapshot.asStateFlow()

    private val _deviceHealthSnapshot = MutableStateFlow(systemControlManager.getDeviceHealthSnapshot())
    val deviceHealthSnapshot: StateFlow<DeviceHealthSnapshot> = _deviceHealthSnapshot.asStateFlow()

    private val _permissionStatuses = MutableStateFlow(permissionCenterManager.collectAllStatuses())
    val permissionStatuses: StateFlow<List<FlactisPermissionStatus>> = _permissionStatuses.asStateFlow()

    private val _lastPipelineTrace = MutableStateFlow<CommandPipelineTrace?>(null)
    val lastPipelineTrace: StateFlow<CommandPipelineTrace?> = _lastPipelineTrace.asStateFlow()

    val customRoutines: StateFlow<List<SmartRoutine>> = settingsState
        .combine(MutableStateFlow(Unit)) { prefs, _ ->
            RoutinesRegistry.parseCustomRoutines(prefs.customRoutinesJson)
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _timerState = MutableStateFlow(ActiveTimerState())
    val timerState: StateFlow<ActiveTimerState> = _timerState.asStateFlow()

    private val _pendingNavRoute = MutableStateFlow<String?>(null)
    val pendingNavRoute: StateFlow<String?> = _pendingNavRoute.asStateFlow()

    private val _hardwareStatus = MutableStateFlow(hfBucketManager.getHardwareStatus())
    val hardwareStatus: StateFlow<DeviceHardwareStatus> = _hardwareStatus.asStateFlow()

    val bucketReport: StateFlow<BucketInspectionReport> = hfBucketManager.report
    val bucketDownloadState: StateFlow<ModelDownloadState> = hfBucketManager.downloadState
    val fishAudioStatus: StateFlow<FishAudioStatus> = fishAudioEngine.status

    val allMemories: StateFlow<List<MemoryEntry>> = memoryRepository.allMemories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val allReminders: StateFlow<List<ReminderEntity>> = memoryRepository.allReminders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val recentCommands: StateFlow<List<CommandHistoryEntity>> = memoryRepository.recentCommands
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val frequentIntents: StateFlow<List<FrequentIntentStat>> = memoryRepository.frequentIntents
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val ttsStatus: StateFlow<TtsStatus> = ttsManager.status
    val musicState: StateFlow<MusicPlaybackState> = musicManager.state
    val isTorchOn: StateFlow<Boolean> = systemControlManager.isTorchOn
    val isAccessibilityConnected: StateFlow<Boolean> = FlactisAccessibilityService.isConnected
    val isNotificationConnected: StateFlow<Boolean> = FlactisNotificationListenerService.isConnected
    val capturedNotifications: StateFlow<List<CapturedNotification>> = FlactisNotificationListenerService.notifications
    val isContinuousServiceRunning: StateFlow<Boolean> = FlactisVoiceService.isRunning
    val isOverlayShowing: StateFlow<Boolean> = FlactisOverlayService.isShowing

    private var hfRecordingJob: Job? = null
    @Volatile
    private var hfStopRequested = false

    val speechManager: FlactisSpeechManager = FlactisSpeechManager(
        context = appContext,
        onFinalTranscript = { text ->
            _liveTranscript.value = text
            submitCommand(text)
        },
        onErrorMessage = { err ->
            _orbState.value = OrbVisualState.ERROR
            _statusBanner.value = err
            FlactisOverlayService.updateOverlayState(FloatingAssistantState.ERROR, "Error", err)
            viewModelScope.launch {
                delay(2400)
                if (_orbState.value == OrbVisualState.ERROR) {
                    _orbState.value = if (_isLocked.value) OrbVisualState.LOCKED else OrbVisualState.IDLE
                    FlactisOverlayService.updateOverlayState(FloatingAssistantState.IDLE, "Ready", "")
                }
            }
        }
    )

    val speechState: StateFlow<SpeechState> = speechManager.state

    private var countDownTimer: CountDownTimer? = null

    private val commandExecutor = FlactisCommandExecutor(
        context = appContext,
        engine = commandEngine,
        appsManager = appsManager,
        systemControlManager = systemControlManager,
        callsManager = callsManager,
        messagingManager = messagingManager,
        browserManager = browserManager,
        youTubeManager = youTubeManager,
        musicManager = musicManager,
        socialManager = socialManager,
        filesManager = filesManager,
        cameraMediaManager = cameraMediaManager,
        memoryRepository = memoryRepository,
        onStartTimer = { durationMs, label -> startTimer(durationMs, label) },
        onSetDarkModePreference = { dark ->
            setAppearanceMode(if (dark) ThemeAppearanceMode.FORCE_DARK else ThemeAppearanceMode.FORCE_LIGHT)
        },
        onLockAssistant = { lockAssistant() },
        onStopSpeaking = { stopAllVoiceOutput() }
    )

    init {
        refreshInstalledApps()
        refreshContactsAndCalls()
        viewModelScope.launch {
            syncBuildConfigFishSecretsIfConfigured()
        }

        viewModelScope.launch {
            settingsState.collect { prefs ->
                FlactisNotificationListenerService.readerEnabled = prefs.notificationReaderEnabled
                FlactisNotificationListenerService.privacyMode = prefs.notificationPrivacyMode
                FlactisNotificationListenerService.readSensitive = prefs.readSensitiveNotifications
                FlactisNotificationListenerService.allowedPackages = prefs.allowedNotificationPackages
                FlactisNotificationListenerService.mutedPackages = prefs.mutedNotificationPackages

                if (prefs.musicTreeUri.isNotBlank() && musicState.value.tracks.isEmpty()) {
                    launch(Dispatchers.IO) { musicManager.loadTracksFromTreeUri(prefs.musicTreeUri) }
                }
                if (prefs.filesTreeUri.isNotBlank() && _managedFiles.value.isEmpty()) {
                    refreshFiles(FileCategory.ALL)
                }
            }
        }

        // Sync live speech partial results into overlay & UI
        viewModelScope.launch {
            speechState.collect { st ->
                if (st.partialText.isNotBlank()) {
                    _liveTranscript.value = st.partialText
                    FlactisOverlayService.updateOverlayState(
                        FloatingAssistantState.TRANSCRIBING,
                        "Transcribing...",
                        st.partialText
                    )
                }
            }
        }

        viewModelScope.launch {
            delay(150)
            if (settingsState.value.pinEnabled && settingsState.value.pinHash.isNotBlank()) {
                _isLocked.value = true
                _orbState.value = OrbVisualState.LOCKED
                _statusBanner.value = "FLACTIS is locked. Enter PIN to unlock."
            }
        }

        viewModelScope.launch {
            ttsStatus.collect { tts ->
                if (tts.isSpeaking) {
                    _orbState.value = OrbVisualState.SPEAKING
                    FlactisOverlayService.updateOverlayState(FloatingAssistantState.SPEAKING, "Speaking...")
                } else if (_orbState.value == OrbVisualState.SPEAKING && !fishAudioStatus.value.isSpeaking) {
                    _orbState.value = if (_isLocked.value) OrbVisualState.LOCKED else OrbVisualState.IDLE
                    FlactisOverlayService.updateOverlayState(FloatingAssistantState.IDLE, "Ready")
                    if (settingsState.value.continuousConversationMode && !_isLocked.value) {
                        delay(650)
                        if (_orbState.value == OrbVisualState.IDLE && hasRecordAudioPermission()) {
                            startVoiceListening()
                        }
                    }
                }
            }
        }

        viewModelScope.launch {
            FlactisVoiceService.spokenEvents.collect { transcript ->
                _orbState.value = OrbVisualState.WAKE_UP
                _liveTranscript.value = transcript
                submitCommand(transcript)
            }
        }

        viewModelScope.launch {
            FlactisNotificationListenerService.speakEvent.collect { text ->
                speakIfEnabled(text)
            }
        }

        viewModelScope.launch {
            FlactisOverlayService.quickVoiceTrigger.collect {
                startVoiceListening()
            }
        }

        viewModelScope.launch {
            FlactisOverlayService.stopVoiceTrigger.collect {
                stopVoiceListening()
                stopAllVoiceOutput()
            }
        }
    }

    fun hasRecordAudioPermission(): Boolean =
        ContextCompat.checkSelfPermission(appContext, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    private fun triggerFeedbackToneAndHaptic() {
        val s = settingsState.value
        if (s.audioFeedback) {
            runCatching {
                val tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 55)
                tone.startTone(ToneGenerator.TONE_PROP_BEEP, 90)
                viewModelScope.launch {
                    delay(150)
                    tone.release()
                }
            }
        }
        if (s.hapticVibration) {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val vm = appContext.getSystemService(VibratorManager::class.java)
                    vm?.defaultVibrator?.vibrate(VibrationEffect.createOneShot(25L, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    val v = appContext.getSystemService(Vibrator::class.java)
                    v?.vibrate(VibrationEffect.createOneShot(25L, VibrationEffect.DEFAULT_AMPLITUDE))
                }
            }
        }
    }

    fun startVoiceListening() {
        if (_isLocked.value) {
            _statusBanner.value = "Unlock FLACTIS with your PIN first."
            _orbState.value = OrbVisualState.LOCKED
            return
        }
        if (!hasRecordAudioPermission()) {
            _orbState.value = OrbVisualState.ERROR
            _statusBanner.value = "Microphone permission is required for voice commands."
            return
        }
        stopAllVoiceOutput()
        triggerFeedbackToneAndHaptic()

        val s = settingsState.value
        _liveTranscript.value = ""
        _orbState.value = OrbVisualState.LISTENING
        FlactisOverlayService.updateOverlayState(FloatingAssistantState.LISTENING, "Listening...", "")

        val shouldUseHf = (s.sttEngineMode == SttEngineMode.HF_BACKEND ||
            (s.sttEngineMode == SttEngineMode.AUTO_HYBRID &&
                s.hfBackendUrl.isNotBlank() &&
                s.language == FlactisLanguage.ENGLISH))

        if (shouldUseHf) {
            if (s.hfBackendUrl.isBlank()) {
                _orbState.value = OrbVisualState.ERROR
                _statusBanner.value = "HF Backend URL not set. Falling back to Android STT..."
                speechManager.startListening(s.language, preferOffline = true, sensitivity = s.voiceSensitivity)
                return
            }
            startHfBackendRecording(s.hfBackendUrl)
        } else {
            _statusBanner.value = "Listening (${s.language.label})..."
            speechManager.startListening(s.language, preferOffline = true, sensitivity = s.voiceSensitivity)
        }
    }

    private fun startHfBackendRecording(backendUrl: String) {
        hfRecordingJob?.cancel()
        hfStopRequested = false
        _isHfRecording.value = true
        _statusBanner.value = "Listening via HF Personal English STT..."
        hfRecordingJob = viewModelScope.launch {
            val wav = wavRecorder.recordUtteranceWav(
                maxDurationMs = 7000L,
                silenceTimeoutMs = 1350L,
                onRmsLevel = { _hfRecordingAmplitude.value = it },
                shouldStop = { hfStopRequested }
            )
            _isHfRecording.value = false
            _hfRecordingAmplitude.value = 0f

            if (wav == null) {
                _orbState.value = OrbVisualState.ERROR
                _statusBanner.value = "Sorry, I didn't catch clear speech."
                delay(1800)
                if (_orbState.value == OrbVisualState.ERROR) _orbState.value = OrbVisualState.IDLE
                return@launch
            }

            _orbState.value = OrbVisualState.PROCESSING
            _statusBanner.value = "Transcribing via HF Wav2Vec2 Backend..."
            val resp = hfSttClient.transcribeWav(backendUrl, wav)
            if (resp.success && resp.transcript.isNotBlank()) {
                _liveTranscript.value = resp.transcript
                submitCommand(resp.transcript)
            } else {
                _orbState.value = OrbVisualState.ERROR
                _statusBanner.value = resp.message
                delay(2200)
                if (_orbState.value == OrbVisualState.ERROR) _orbState.value = OrbVisualState.IDLE
            }
        }
    }

    fun stopVoiceListening() {
        hfStopRequested = true
        hfRecordingJob?.cancel()
        _isHfRecording.value = false
        speechManager.stopListening()
        _orbState.value = if (_isLocked.value) OrbVisualState.LOCKED else OrbVisualState.IDLE
        _statusBanner.value = "Listening stopped."
        FlactisOverlayService.updateOverlayState(FloatingAssistantState.IDLE, "Ready", "")
    }

    fun stopAllVoiceOutput() {
        ttsManager.stop()
        fishAudioEngine.stop()
        if (_orbState.value == OrbVisualState.SPEAKING) {
            _orbState.value = if (_isLocked.value) OrbVisualState.LOCKED else OrbVisualState.IDLE
        }
        FlactisOverlayService.updateOverlayState(FloatingAssistantState.IDLE, "Ready")
    }

    fun interruptAndListen() {
        stopAllVoiceOutput()
        startVoiceListening()
    }

    fun submitCommand(rawText: String) {
        val clean = rawText.trim()
        if (clean.isEmpty()) return
        if (_isLocked.value) {
            val settings = settingsState.value
            if (settings.voiceVerificationEnabled &&
                FlactisSecurityManager.verifyVoicePassphrase(clean, settings.enrolledVoicePhrase)
            ) {
                unlockWithVoicePassphrase()
                return
            }
            _orbState.value = OrbVisualState.LOCKED
            _statusBanner.value = "FLACTIS is locked. Enter PIN to proceed."
            return
        }

        _liveTranscript.value = clean
        viewModelScope.launch {
            _orbState.value = OrbVisualState.PROCESSING
            _statusBanner.value = "Processing \"$clean\"..."
            FlactisOverlayService.updateOverlayState(FloatingAssistantState.EXECUTING, "Processing...", clean)
            delay(180)
            _orbState.value = OrbVisualState.EXECUTING

            val result: CommandExecutionResult = commandExecutor.processInput(clean, settingsState.value)
            _conversationTurns.value = (_conversationTurns.value + ConversationTurn(
                id = System.currentTimeMillis(),
                userText = clean,
                assistantText = result.spokenResponse,
                engineTag = settingsState.value.personalityMode.label
            )).takeLast(40)
            handleExecutionResult(result)
        }
    }

    fun confirmPendingCommand(editedPayload: String?) {
        val pending = _pendingConfirmation.value ?: return
        _pendingConfirmation.value = null
        viewModelScope.launch {
            val updatedArgs = pending.parsedCommand.args.toMutableMap()
            if (editedPayload != null) {
                if (updatedArgs.containsKey("body")) updatedArgs["body"] = editedPayload
                if (updatedArgs.containsKey("comment")) updatedArgs["comment"] = editedPayload
            }
            val confirmedCmd = pending.parsedCommand.copy(args = updatedArgs, requiresConfirmation = false)
            _orbState.value = OrbVisualState.EXECUTING
            val result = commandExecutor.executeConfirmed(confirmedCmd, settingsState.value)
            handleExecutionResult(result)
        }
    }

    fun dismissPendingCommand() {
        _pendingConfirmation.value = null
        _orbState.value = OrbVisualState.IDLE
        _statusBanner.value = "Action cancelled."
    }

    private fun handleExecutionResult(result: CommandExecutionResult) {
        _statusBanner.value = result.detailMessage
        _lastResponseText.value = result.spokenResponse
        result.pipelineTrace?.let { _lastPipelineTrace.value = it }
        refreshSystemTelemetry()
        if (result.pendingConfirmation != null) {
            _pendingConfirmation.value = result.pendingConfirmation
            _orbState.value = OrbVisualState.IDLE
            speakIfEnabled(result.spokenResponse)
            return
        }
        if (result.navigateToRoute != null) {
            _pendingNavRoute.value = result.navigateToRoute
        }
        if (result.success) {
            speakIfEnabled(result.spokenResponse)
            if (!settingsState.value.speakResponsesAloud) {
                _orbState.value = OrbVisualState.IDLE
                FlactisOverlayService.updateOverlayState(FloatingAssistantState.IDLE, "Done", result.detailMessage)
            }
        } else {
            _orbState.value = OrbVisualState.ERROR
            FlactisOverlayService.updateOverlayState(FloatingAssistantState.ERROR, "Error", result.detailMessage)
            speakIfEnabled(result.spokenResponse)
            viewModelScope.launch {
                delay(2200)
                if (_orbState.value == OrbVisualState.ERROR) {
                    _orbState.value = if (_isLocked.value) OrbVisualState.LOCKED else OrbVisualState.IDLE
                    FlactisOverlayService.updateOverlayState(FloatingAssistantState.IDLE, "Ready")
                }
            }
        }
    }

    fun consumePendingNavRoute() {
        _pendingNavRoute.value = null
    }

    fun resolveEffectiveFishApiKey(): String {
        val vaultKey = keyVault.readSecret("fish_audio_api_key").trim()
        if (vaultKey.isNotEmpty()) return vaultKey
        val buildKey = BuildConfig.FISH_AUDIO_API_KEY.trim()
        return if (buildKey.isNotEmpty() && !buildKey.startsWith("MY_")) buildKey else ""
    }

    fun resolveEffectiveFishVoiceId(prefVoiceId: String = settingsState.value.fishAudioVoiceId): String {
        val cleanPref = prefVoiceId.trim()
        if (cleanPref.isNotEmpty()) return cleanPref
        val buildVoice = BuildConfig.FISH_AUDIO_VOICE_ID.trim()
        return if (buildVoice.isNotEmpty() && !buildVoice.startsWith("MY_")) buildVoice else ""
    }

    private fun resolveFishKeySourceLabel(): String {
        if (keyVault.readSecret("fish_audio_api_key").isNotBlank()) return "Encrypted Local Keystore Vault"
        val buildKey = BuildConfig.FISH_AUDIO_API_KEY.trim()
        if (buildKey.isNotEmpty() && !buildKey.startsWith("MY_")) return "AI Studio Secrets (BuildConfig)"
        return "Not configured (Native TTS active)"
    }

    private suspend fun syncBuildConfigFishSecretsIfConfigured() {
        val buildKey = BuildConfig.FISH_AUDIO_API_KEY.trim().takeIf { it.isNotEmpty() && !it.startsWith("MY_") }
        val buildVoice = BuildConfig.FISH_AUDIO_VOICE_ID.trim().takeIf { it.isNotEmpty() && !it.startsWith("MY_") }
        val cur = preferences.settingsFlow.first()
        val effectiveVoice = cur.fishAudioVoiceId.ifBlank { buildVoice.orEmpty() }
        if (buildVoice != null && cur.fishAudioVoiceId.isBlank()) {
            preferences.updateFishAudioSettings(
                ttsMode = if (buildKey != null || keyVault.hasSecret("fish_audio_api_key")) TtsEngineMode.FISH_AUDIO else cur.ttsEngineMode,
                model = cur.fishAudioModel,
                voiceId = buildVoice,
                speed = cur.fishAudioSpeed,
                volume = cur.fishAudioVolume
            )
        }
        _hasFishKey.value = resolveEffectiveFishApiKey().isNotBlank()
        _fishKeySource.value = resolveFishKeySourceLabel()
        val effectiveKey = resolveEffectiveFishApiKey()
        if (effectiveKey.isNotBlank() && effectiveVoice.isNotBlank()) {
            val testModel = if (cur.fishAudioModel == "s3-pro") "s1" else cur.fishAudioModel
            val (ok, _) = fishAudioEngine.testConnection(
                backendProxyUrl = cur.hfBackendUrl,
                directApiKey = effectiveKey,
                model = cur.fishAudioModel,
                voiceId = effectiveVoice
            )
            if (!ok && testModel != cur.fishAudioModel) {
                val (fallbackOk, _) = fishAudioEngine.testConnection(
                    backendProxyUrl = cur.hfBackendUrl,
                    directApiKey = effectiveKey,
                    model = testModel,
                    voiceId = effectiveVoice
                )
                if (fallbackOk) {
                    preferences.updateFishAudioSettings(TtsEngineMode.FISH_AUDIO, testModel, effectiveVoice, cur.fishAudioSpeed, cur.fishAudioVolume)
                }
            }
        }
    }

    fun speakIfEnabled(text: String) {
        val s = settingsState.value
        if (!s.speakResponsesAloud || text.isBlank()) return
        val effectiveKey = resolveEffectiveFishApiKey()
        val effectiveVoice = resolveEffectiveFishVoiceId(s.fishAudioVoiceId)
        val shouldUseFish = s.ttsEngineMode == TtsEngineMode.FISH_AUDIO ||
            (effectiveKey.isNotBlank() && effectiveVoice.isNotBlank() && s.ttsEngineMode == TtsEngineMode.FISH_AUDIO)

        if (shouldUseFish) {
            viewModelScope.launch {
                _orbState.value = OrbVisualState.SPEAKING
                FlactisOverlayService.updateOverlayState(FloatingAssistantState.SPEAKING, "Speaking via Fish Audio...")
                val ok = fishAudioEngine.speak(
                    text = text,
                    backendProxyUrl = s.hfBackendUrl,
                    directApiKey = effectiveKey,
                    model = s.fishAudioModel,
                    voiceId = effectiveVoice,
                    speed = s.fishAudioSpeed,
                    volume = s.fishAudioVolume,
                    onComplete = {
                        _orbState.value = if (_isLocked.value) OrbVisualState.LOCKED else OrbVisualState.IDLE
                        FlactisOverlayService.updateOverlayState(FloatingAssistantState.IDLE, "Ready")
                        if (s.continuousConversationMode && !_isLocked.value && hasRecordAudioPermission()) {
                            viewModelScope.launch {
                                delay(650)
                                startVoiceListening()
                            }
                        }
                    }
                )
                if (!ok) {
                    // Graceful automatic fallback to Android Native TTS
                    ttsManager.speak(text, s.language, s.voiceGender, s.speechRate, s.speechPitch)
                }
            }
        } else {
            ttsManager.speak(text, s.language, s.voiceGender, s.speechRate, s.speechPitch)
        }
    }

    fun testVoice(overrideSample: String? = null) {
        val s = settingsState.value
        val sample = overrideSample ?: when (s.language) {
            FlactisLanguage.URDU -> "السلام علیکم! میں فلیکٹس ہوں۔ آپ کی آواز، آپ کا فون، آپ کے اصول۔"
            else -> "FLACTIS voice engine online. Your voice. Your phone. Your rules."
        }
        speakIfEnabled(sample)
    }

    fun previewFishAudio(sampleText: String) {
        val s = settingsState.value
        viewModelScope.launch {
            val effectiveKey = resolveEffectiveFishApiKey()
            val effectiveVoice = resolveEffectiveFishVoiceId(s.fishAudioVoiceId)
            val ok = fishAudioEngine.speak(
                text = sampleText,
                backendProxyUrl = s.hfBackendUrl,
                directApiKey = effectiveKey,
                model = s.fishAudioModel,
                voiceId = effectiveVoice,
                speed = s.fishAudioSpeed,
                volume = s.fishAudioVolume,
                onComplete = { _orbState.value = OrbVisualState.IDLE }
            )
            if (!ok) {
                ttsManager.speak("Fish Audio unavailable; playing Android Native TTS fallback.", FlactisLanguage.ENGLISH, s.voiceGender, s.speechRate, s.speechPitch)
            }
        }
    }

    fun testFishAudioConnection() {
        val s = settingsState.value
        viewModelScope.launch {
            val effectiveKey = resolveEffectiveFishApiKey()
            val effectiveVoice = resolveEffectiveFishVoiceId(s.fishAudioVoiceId)
            fishAudioEngine.testConnection(
                backendProxyUrl = s.hfBackendUrl,
                directApiKey = effectiveKey,
                model = s.fishAudioModel,
                voiceId = effectiveVoice
            )
        }
    }

    fun connectAndActivateFishAudio(
        apiKeyInput: String,
        model: String,
        voiceIdInput: String,
        speed: Float,
        volume: Float,
        previewPhrase: String = "FLACTIS Fish Audio voice model connected and ready."
    ) {
        viewModelScope.launch {
            if (apiKeyInput.isNotBlank()) {
                keyVault.saveSecret("fish_audio_api_key", apiKeyInput.trim())
            }
            val effectiveKey = resolveEffectiveFishApiKey()
            val effectiveVoice = resolveEffectiveFishVoiceId(voiceIdInput)
            var activeModel = model.trim().ifBlank { "s1" }

            preferences.updateFishAudioSettings(
                ttsMode = TtsEngineMode.FISH_AUDIO,
                model = activeModel,
                voiceId = effectiveVoice,
                speed = speed,
                volume = volume
            )
            _hasFishKey.value = effectiveKey.isNotBlank()
            _fishKeySource.value = resolveFishKeySourceLabel()

            val s = settingsState.value
            var (ok, statusMsg) = fishAudioEngine.testConnection(
                backendProxyUrl = s.hfBackendUrl,
                directApiKey = effectiveKey,
                model = activeModel,
                voiceId = effectiveVoice
            )
            // If user kept legacy chip "s3-pro" and Fish Audio rejects model header, auto-try official "s1" then "speech-1.6"
            if (!ok && activeModel != "s1") {
                for (candidate in listOf("s1", "speech-1.6")) {
                    val retry = fishAudioEngine.testConnection(s.hfBackendUrl, effectiveKey, candidate, effectiveVoice)
                    if (retry.first) {
                        activeModel = candidate
                        ok = true
                        statusMsg = retry.second
                        preferences.updateFishAudioSettings(TtsEngineMode.FISH_AUDIO, activeModel, effectiveVoice, speed, volume)
                        break
                    }
                }
            }
            _statusBanner.value = statusMsg
            if (ok && previewPhrase.isNotBlank()) {
                fishAudioEngine.speak(
                    text = previewPhrase,
                    backendProxyUrl = s.hfBackendUrl,
                    directApiKey = effectiveKey,
                    model = activeModel,
                    voiceId = effectiveVoice,
                    speed = speed,
                    volume = volume,
                    onComplete = { _orbState.value = OrbVisualState.IDLE }
                )
            }
        }
    }

    fun saveFishAudioKey(key: String) {
        keyVault.saveSecret("fish_audio_api_key", key.trim())
        _hasFishKey.value = resolveEffectiveFishApiKey().isNotBlank()
        _fishKeySource.value = resolveFishKeySourceLabel()
    }

    fun clearFishAudioKey() {
        keyVault.saveSecret("fish_audio_api_key", "")
        _hasFishKey.value = resolveEffectiveFishApiKey().isNotBlank()
        _fishKeySource.value = resolveFishKeySourceLabel()
    }

    fun inspectHfBucketLive() {
        viewModelScope.launch {
            hfBucketManager.inspectBucketLive()
            _hardwareStatus.value = hfBucketManager.getHardwareStatus()
        }
    }

    fun downloadBucketFile(entry: BucketFileEntry) {
        viewModelScope.launch {
            hfBucketManager.downloadFileResumable(entry)
        }
    }

    fun pauseBucketDownload() {
        hfBucketManager.pauseDownload()
    }

    fun removeBucketFile(path: String) {
        hfBucketManager.removeCachedFile(path)
    }

    fun clearAllBucketCache() {
        hfBucketManager.removeAllCachedFiles()
    }

    fun testHfBackend(url: String) {
        viewModelScope.launch {
            _hfBackendHealth.value = "Testing $url..."
            val (_, msg) = hfSttClient.testBackendHealth(url)
            _hfBackendHealth.value = msg
        }
    }

    fun cycleOrbPreviewState(state: OrbVisualState) {
        _orbState.value = state
        _statusBanner.value = "Orb & Bar state preview: ${state.label}"
    }

    fun refreshSystemTelemetry() {
        _batterySnapshot.value = systemControlManager.getBatterySnapshot()
        _volumeSnapshot.value = systemControlManager.getVolumeSnapshot()
        _connectivitySnapshot.value = systemControlManager.getConnectivitySnapshot()
        _displaySnapshot.value = systemControlManager.getDisplaySnapshot()
        _deviceHealthSnapshot.value = systemControlManager.getDeviceHealthSnapshot()
        _permissionStatuses.value = permissionCenterManager.collectAllStatuses()
        _hardwareStatus.value = hfBucketManager.getHardwareStatus()
        speechManager.refreshCapabilities()
    }

    fun addOrUpdateCustomRoutine(name: String, trigger: String, commands: List<String>) {
        val cleanName = name.trim().ifBlank { return }
        val cleanCmds = commands.map { it.trim() }.filter { it.isNotEmpty() }
        if (cleanCmds.isEmpty()) return
        val newRoutine = SmartRoutine(
            id = "custom_${System.currentTimeMillis()}",
            name = cleanName,
            voiceTrigger = trigger.trim().ifBlank { cleanName.lowercase() },
            description = "${cleanCmds.size} sequential voice actions",
            commands = cleanCmds,
            isBuiltIn = false
        )
        val updated = customRoutines.value + newRoutine
        viewModelScope.launch {
            preferences.saveCustomRoutinesJson(RoutinesRegistry.toJsonString(updated))
            _statusBanner.value = "Saved Smart Routine: $cleanName"
        }
    }

    fun deleteCustomRoutine(id: String) {
        val updated = customRoutines.value.filterNot { it.id == id }
        viewModelScope.launch {
            preferences.saveCustomRoutinesJson(RoutinesRegistry.toJsonString(updated))
            _statusBanner.value = "Deleted custom routine."
        }
    }

    fun runRoutineNow(routine: SmartRoutine) {
        submitCommand("run ${routine.name} routine")
    }

    fun refreshInstalledApps() {
        viewModelScope.launch(Dispatchers.IO) {
            _installedApps.value = appsManager.loadInstalledApps()
        }
    }

    fun refreshContactsAndCalls() {
        viewModelScope.launch(Dispatchers.IO) {
            _contacts.value = callsManager.loadContacts()
            _recentCalls.value = callsManager.loadRecentCalls()
        }
    }

    fun refreshFiles(category: FileCategory = FileCategory.ALL) {
        val uriStr = settingsState.value.filesTreeUri
        if (uriStr.isBlank()) {
            _managedFiles.value = emptyList()
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val uri = android.net.Uri.parse(uriStr)
            _managedFiles.value = filesManager.listFilesInTree(uri, category)
        }
    }

    fun setFilesRootTree(uri: android.net.Uri) {
        filesManager.persistTreePermission(uri)
        viewModelScope.launch {
            preferences.updateFilesTreeUri(uri.toString())
            refreshFiles(FileCategory.ALL)
        }
    }

    fun setMusicRootTree(uri: android.net.Uri) {
        filesManager.persistTreePermission(uri)
        viewModelScope.launch {
            preferences.updateMusicTreeUri(uri.toString())
            musicManager.loadTracksFromTreeUri(uri.toString())
        }
    }

    fun startTimer(durationMs: Long, label: String = "Timer") {
        countDownTimer?.cancel()
        val safeDuration = durationMs.coerceAtLeast(1000L)
        _timerState.value = ActiveTimerState(true, label, safeDuration, safeDuration)
        countDownTimer = object : CountDownTimer(safeDuration, 500L) {
            override fun onTick(millisUntilFinished: Long) {
                _timerState.value = _timerState.value.copy(
                    isRunning = true,
                    remainingMillis = millisUntilFinished
                )
            }

            override fun onFinish() {
                _timerState.value = ActiveTimerState(false, "$label finished", 0L, safeDuration)
                _statusBanner.value = "$label completed!"
                speakIfEnabled("$label completed.")
            }
        }.start()
    }

    fun cancelTimer() {
        countDownTimer?.cancel()
        _timerState.value = ActiveTimerState()
    }

    fun addMemory(category: MemoryCategory, title: String, content: String) {
        viewModelScope.launch {
            memoryRepository.addMemory(category, title, content)
            _statusBanner.value = "Saved ${category.label}: $title"
        }
    }

    fun updateMemory(entry: MemoryEntry) {
        viewModelScope.launch { memoryRepository.updateMemory(entry) }
    }

    fun deleteMemory(id: Long) {
        viewModelScope.launch { memoryRepository.deleteMemory(id) }
    }

    fun addReminder(reminder: ReminderEntity) {
        viewModelScope.launch {
            val id = memoryRepository.addReminder(reminder)
            ReminderScheduler.scheduleReminder(appContext, reminder.copy(id = id))
            _statusBanner.value = "Scheduled: ${reminder.title}"
        }
    }

    fun updateReminder(reminder: ReminderEntity) {
        viewModelScope.launch {
            memoryRepository.updateReminder(reminder)
            if (reminder.isEnabled && !reminder.isCompleted) {
                ReminderScheduler.scheduleReminder(appContext, reminder)
            } else {
                ReminderScheduler.cancelReminder(appContext, reminder.id)
            }
        }
    }

    fun deleteReminder(id: Long) {
        viewModelScope.launch {
            ReminderScheduler.cancelReminder(appContext, id)
            memoryRepository.deleteReminder(id)
        }
    }

    fun deleteCommandHistoryItem(id: Long) {
        viewModelScope.launch { memoryRepository.deleteCommand(id) }
    }

    fun clearAllCommandHistory() {
        viewModelScope.launch {
            memoryRepository.clearCommandHistory()
            _conversationTurns.value = emptyList()
            _statusBanner.value = "Conversation history cleared."
        }
    }

    fun clearConversationSessionTurns() {
        _conversationTurns.value = emptyList()
    }

    fun deleteAllPersonalData() {
        viewModelScope.launch {
            memoryRepository.deleteAllPersonalData()
            _conversationTurns.value = emptyList()
            _statusBanner.value = "All local memories, reminders, and history deleted."
        }
    }

    fun lockAssistant() {
        _isLocked.value = true
        _orbState.value = OrbVisualState.LOCKED
        _statusBanner.value = "FLACTIS locked."
    }

    fun unlockWithPin(pin: String): Boolean {
        val s = settingsState.value
        val ok = FlactisSecurityManager.verifyPin(pin, s.pinHash, s.pinSalt)
        if (ok) {
            _isLocked.value = false
            _orbState.value = OrbVisualState.IDLE
            _statusBanner.value = "FLACTIS unlocked."
        }
        return ok
    }

    private fun unlockWithVoicePassphrase() {
        _isLocked.value = false
        _orbState.value = OrbVisualState.IDLE
        _statusBanner.value = "Voice passkey verified. FLACTIS unlocked."
        speakIfEnabled("Voice passkey verified. Welcome back.")
    }

    fun configurePin(newPin: String) {
        viewModelScope.launch {
            if (newPin.isBlank()) {
                preferences.savePin("", "", enabled = false)
                _isLocked.value = false
            } else {
                val salt = FlactisSecurityManager.generateSalt()
                val hash = FlactisSecurityManager.hashPin(newPin, salt)
                preferences.savePin(hash, salt, enabled = true)
            }
        }
    }

    // Theme Studio setters & Custom Theme CRUD
    fun selectTheme(id: String) = viewModelScope.launch { preferences.updateTheme(id) }
    fun setCustomColors(p: String, s: String) = viewModelScope.launch { preferences.updateCustomColors(p, s) }
    fun setAppearanceMode(mode: ThemeAppearanceMode) = viewModelScope.launch { preferences.updateAppearanceMode(mode) }
    fun setOrbAppearance(orb: OrbAppearance) = viewModelScope.launch { preferences.updateOrbAppearance(orb) }
    fun setButtonStyle(style: ButtonStyle) = viewModelScope.launch { preferences.updateButtonStyle(style) }
    fun setCardStyle(style: CardStyle) = viewModelScope.launch { preferences.updateCardStyle(style) }
    fun setIconStyle(style: IconStyle) = viewModelScope.launch { preferences.updateIconStyle(style) }
    fun setWaveformStyle(style: WaveformStyle) = viewModelScope.launch { preferences.updateWaveformStyle(style) }
    fun setFontChoice(choice: FontChoice) = viewModelScope.launch { preferences.updateFontChoice(choice) }
    fun setAnimationLevel(level: AnimationLevel) = viewModelScope.launch { preferences.updateAnimationLevel(level) }
    fun setBackgroundOverride(bg: BackgroundStyle?) = viewModelScope.launch { preferences.updateBackgroundOverride(bg) }
    fun setActivationBarEnabled(enabled: Boolean) = viewModelScope.launch { preferences.updateActivationBarEnabled(enabled) }

    fun setThemeSliders(
        surfaceAlpha: Float,
        glowIntensity: Float,
        borderRadiusDp: Float,
        fontScale: Float,
        animSpeed: Float
    ) = viewModelScope.launch {
        preferences.updateThemeSliders(surfaceAlpha, glowIntensity, borderRadiusDp, fontScale, animSpeed)
    }

    fun saveCustomTheme(name: String) {
        val current = activeThemeSpec.value
        val newRecord = CustomThemeRecord(
            id = "custom_${System.currentTimeMillis()}",
            name = name.trim().ifBlank { "Custom FLACTIS" },
            isDark = current.isDark,
            backgroundType = settingsState.value.backgroundOverride ?: current.backgroundType,
            primaryHex = ThemeJsonLoader.colorToHex(current.primary),
            secondaryHex = ThemeJsonLoader.colorToHex(current.secondary),
            tertiaryHex = ThemeJsonLoader.colorToHex(current.tertiary),
            surfaceHex = ThemeJsonLoader.colorToHex(current.surface),
            bgTopHex = ThemeJsonLoader.colorToHex(current.backgroundTop),
            bgBottomHex = ThemeJsonLoader.colorToHex(current.backgroundBottom)
        )
        val updated = customThemeRecords.value + newRecord
        viewModelScope.launch {
            preferences.saveCustomThemes(updated)
            preferences.updateTheme(newRecord.id)
            _statusBanner.value = "Saved custom theme: ${newRecord.name}"
        }
    }

    fun renameCustomTheme(id: String, newName: String) {
        val clean = newName.trim()
        if (clean.isEmpty()) return
        val updated = customThemeRecords.value.map {
            if (it.id == id) it.copy(name = clean) else it
        }
        viewModelScope.launch { preferences.saveCustomThemes(updated) }
    }

    fun duplicateThemeAsCustom(spec: FlactisThemeSpec) {
        val rec = CustomThemeRecord(
            id = "custom_${System.currentTimeMillis()}",
            name = "${spec.name} Copy",
            isDark = spec.isDark,
            backgroundType = spec.backgroundType,
            primaryHex = ThemeJsonLoader.colorToHex(spec.primary),
            secondaryHex = ThemeJsonLoader.colorToHex(spec.secondary),
            tertiaryHex = ThemeJsonLoader.colorToHex(spec.tertiary),
            surfaceHex = ThemeJsonLoader.colorToHex(spec.surface),
            bgTopHex = ThemeJsonLoader.colorToHex(spec.backgroundTop),
            bgBottomHex = ThemeJsonLoader.colorToHex(spec.backgroundBottom)
        )
        viewModelScope.launch {
            preferences.saveCustomThemes(customThemeRecords.value + rec)
            preferences.updateTheme(rec.id)
        }
    }

    fun deleteCustomTheme(id: String) {
        val updated = customThemeRecords.value.filterNot { it.id == id }
        viewModelScope.launch {
            preferences.saveCustomThemes(updated)
            if (settingsState.value.themeId == id) {
                preferences.updateTheme("holographic_blue")
            }
        }
    }

    fun resetThemeStudio() = viewModelScope.launch {
        preferences.resetThemeCustomization()
        _statusBanner.value = "Theme Studio reset to Holographic Blue defaults."
    }

    // Voice, Personality, STT, TTS, Onboarding & Privacy setters
    fun setLanguage(lang: FlactisLanguage) = viewModelScope.launch { preferences.updateLanguage(lang) }
    fun setAutoDetectLanguage(enabled: Boolean) = viewModelScope.launch { preferences.updateAutoDetectLanguage(enabled) }
    fun setPersonalityMode(mode: PersonalityMode) = viewModelScope.launch { preferences.updatePersonalityMode(mode) }
    fun setSttSettings(mode: SttEngineMode, hfUrl: String) = viewModelScope.launch { preferences.updateSttSettings(mode, hfUrl) }
    fun setFishAudioSettings(
        ttsMode: TtsEngineMode,
        model: String,
        voiceId: String,
        speed: Float,
        volume: Float
    ) = viewModelScope.launch {
        preferences.updateFishAudioSettings(ttsMode, model, voiceId, speed, volume)
    }

    fun setVoiceSettings(gender: VoiceGender, rate: Float, pitch: Float, speakAloud: Boolean) =
        viewModelScope.launch { preferences.updateVoiceSettings(gender, rate, pitch, speakAloud) }

    fun setInteractionToggles(
        sensitivity: Float,
        audioFeedback: Boolean,
        haptic: Boolean,
        continuousConversation: Boolean
    ) = viewModelScope.launch {
        preferences.updateInteractionToggles(sensitivity, audioFeedback, haptic, continuousConversation)
    }

    fun setSaveConversationHistory(save: Boolean) = viewModelScope.launch { preferences.updateSaveHistory(save) }
    fun completeOnboarding() = viewModelScope.launch { preferences.markOnboardingCompleted(true) }
    fun replayOnboarding() = viewModelScope.launch { preferences.markOnboardingCompleted(false) }

    fun setWakePhrases(phrases: List<String>) = viewModelScope.launch { preferences.updateWakePhrases(phrases) }

    fun toggleContinuousListening(enable: Boolean) {
        viewModelScope.launch {
            preferences.updateContinuousListening(enable)
            if (enable && hasRecordAudioPermission()) {
                FlactisVoiceService.start(appContext, settingsState.value.language)
            } else {
                FlactisVoiceService.stop(appContext)
            }
        }
    }

    fun toggleFloatingBubble(enable: Boolean) {
        viewModelScope.launch {
            preferences.updateFloatingBubble(enable)
            if (enable && FlactisOverlayService.canDrawOverlays(appContext)) {
                FlactisOverlayService.start(appContext)
            } else {
                FlactisOverlayService.stop(appContext)
            }
        }
    }

    fun updateNotificationPrefs(reader: Boolean, privacy: Boolean, sensitive: Boolean) =
        viewModelScope.launch { preferences.updateNotificationSettings(reader, privacy, sensitive) }

    fun toggleNotificationAppRule(packageName: String, allow: Boolean?, mute: Boolean?) {
        val current = settingsState.value
        val allowed = current.allowedNotificationPackages.toMutableSet()
        val muted = current.mutedNotificationPackages.toMutableSet()
        if (allow != null) {
            if (allow) allowed.add(packageName) else allowed.remove(packageName)
        }
        if (mute != null) {
            if (mute) muted.add(packageName) else muted.remove(packageName)
        }
        viewModelScope.launch { preferences.updateNotificationPackageRules(allowed, muted) }
    }

    fun updateSecurityToggles(
        lockSettings: Boolean,
        voiceVerification: Boolean,
        enrolledPhrase: String,
        guestMode: Boolean,
        guestAllowedActions: Set<String>,
        confirmSensitive: Boolean
    ) = viewModelScope.launch {
        preferences.updateSecurityToggles(
            lockSettings,
            voiceVerification,
            enrolledPhrase,
            guestMode,
            guestAllowedActions,
            confirmSensitive
        )
    }

    override fun onCleared() {
        countDownTimer?.cancel()
        hfRecordingJob?.cancel()
        speechManager.stopListening()
        ttsManager.shutdown()
        fishAudioEngine.stop()
        musicManager.release()
        super.onCleared()
    }
}
