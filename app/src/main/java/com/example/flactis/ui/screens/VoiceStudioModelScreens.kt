package com.example.flactis.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.flactis.commands.PersonalityMode
import com.example.flactis.core.FlactisLanguage
import com.example.flactis.core.SttEngineMode
import com.example.flactis.core.TtsEngineMode
import com.example.flactis.core.VoiceGender
import com.example.flactis.huggingface.ModelDownloadPhase
import com.example.flactis.ui.FlactisViewModel
import com.example.flactis.ui.components.FlactisActionButton
import com.example.flactis.ui.components.GlassCard
import com.example.flactis.ui.components.SectionHeader
import com.example.ui.theme.LocalFlactisTokens
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber

@Composable
fun VoiceStudioScreen(
    viewModel: FlactisViewModel,
    onNavigate: (String) -> Unit
) {
    val spec = LocalFlactisTokens.current.themeSpec
    val settings by viewModel.settingsState.collectAsStateWithLifecycle()
    val ttsStatus by viewModel.ttsStatus.collectAsStateWithLifecycle()
    val fishStatus by viewModel.fishAudioStatus.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            GlassCard {
                SectionHeader(
                    title = "Voice Engine & Language",
                    subtitle = ttsStatus.engineSummary
                )
                Spacer(Modifier.height(8.dp))
                Text("Language Mode", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FlactisLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = settings.language == lang,
                            onClick = { viewModel.setLanguage(lang) },
                            label = { Text(lang.label) }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text("Assistant Personality", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PersonalityMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.personalityMode == mode,
                            onClick = { viewModel.setPersonalityMode(mode) },
                            label = { Text(mode.label) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text("Voice Output Provider", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TtsEngineMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.ttsEngineMode == mode,
                            onClick = {
                                viewModel.setFishAudioSettings(
                                    mode,
                                    settings.fishAudioModel,
                                    settings.fishAudioVoiceId,
                                    settings.fishAudioSpeed,
                                    settings.fishAudioVolume
                                )
                            },
                            label = { Text(mode.label) }
                        )
                    }
                }
                Text("Fish Audio status: ${fishStatus.lastStatus}", style = MaterialTheme.typography.labelSmall, color = spec.onSurface)
            }
        }

        item {
            GlassCard {
                SectionHeader(title = "Voice Pitch, Speed & Profile")
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Speak Responses Aloud")
                    Switch(
                        checked = settings.speakResponsesAloud,
                        onCheckedChange = {
                            viewModel.setVoiceSettings(settings.voiceGender, settings.speechRate, settings.speechPitch, it)
                        }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VoiceGender.entries.forEach { g ->
                        FilterChip(
                            selected = settings.voiceGender == g,
                            onClick = { viewModel.setVoiceSettings(g, settings.speechRate, settings.speechPitch, settings.speakResponsesAloud) },
                            label = { Text(g.label) }
                        )
                    }
                }
                Text("Speed: ${"%.2f".format(settings.speechRate)}x", style = MaterialTheme.typography.labelSmall)
                Slider(
                    value = settings.speechRate,
                    onValueChange = { viewModel.setVoiceSettings(settings.voiceGender, it, settings.speechPitch, settings.speakResponsesAloud) },
                    valueRange = 0.5f..2.0f
                )
                Text("Pitch: ${"%.2f".format(settings.speechPitch)}x", style = MaterialTheme.typography.labelSmall)
                Slider(
                    value = settings.speechPitch,
                    onValueChange = { viewModel.setVoiceSettings(settings.voiceGender, settings.speechRate, it, settings.speakResponsesAloud) },
                    valueRange = 0.5f..2.0f
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlactisActionButton(
                        text = "Test English",
                        icon = Icons.Rounded.RecordVoiceOver,
                        onClick = { viewModel.testVoice("FLACTIS voice core online. Your voice, your phone, your rules.") },
                        modifier = Modifier.weight(1f)
                    )
                    FlactisActionButton(
                        text = "Test Urdu (اردو)",
                        icon = Icons.Rounded.RecordVoiceOver,
                        onClick = { viewModel.testVoice("السلام علیکم! میں فلیکٹس ہوں، آپ کی آواز، آپ کا فون، آپ کے اصول۔") },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlactisActionButton(
                        text = "Speech Recognition",
                        onClick = { onNavigate("speech_settings") },
                        modifier = Modifier.weight(1f)
                    )
                    FlactisActionButton(
                        text = "HF Model Manager",
                        onClick = { onNavigate("model_manager") },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                FlactisActionButton(
                    text = "Open Fish Audio Settings",
                    onClick = { onNavigate("fish_audio") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun SpeechRecognitionSettingsScreen(
    viewModel: FlactisViewModel,
    onNavigate: (String) -> Unit
) {
    val spec = LocalFlactisTokens.current.themeSpec
    val settings by viewModel.settingsState.collectAsStateWithLifecycle()
    val speechState by viewModel.speechState.collectAsStateWithLifecycle()
    val hfHealth by viewModel.hfBackendHealth.collectAsStateWithLifecycle()
    var urlInput by remember(settings.hfBackendUrl) { mutableStateOf(settings.hfBackendUrl) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            GlassCard {
                SectionHeader(
                    title = "Speech-to-Text Engine Selection",
                    subtitle = "Choose how FLACTIS recognizes English & Urdu speech"
                )
                Spacer(Modifier.height(8.dp))
                SttEngineMode.entries.forEach { mode ->
                    Surface(
                        onClick = { viewModel.setSttSettings(mode, urlInput) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (settings.sttEngineMode == mode) spec.primary.copy(alpha = 0.16f) else spec.surfaceVariant.copy(alpha = 0.4f),
                        border = BorderStroke(1.dp, if (settings.sttEngineMode == mode) spec.primary else spec.borderGlow.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(mode.label, style = MaterialTheme.typography.titleMedium, color = if (settings.sttEngineMode == mode) spec.primary else spec.onBackground)
                            Text(mode.subtitle, style = MaterialTheme.typography.labelSmall, color = spec.onSurface)
                        }
                    }
                }
            }
        }

        item {
            GlassCard {
                SectionHeader(
                    title = "Hugging Face Personal STT Proxy URL",
                    subtitle = "Connect to your self-hosted backend/hf_stt_server.py running Wav2Vec2ForCTC"
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    label = { Text("Backend URL (e.g. http://192.168.1.25:8080)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlactisActionButton(
                        text = "Save URL",
                        onClick = { viewModel.setSttSettings(settings.sttEngineMode, urlInput) },
                        modifier = Modifier.weight(1f)
                    )
                    FlactisActionButton(
                        text = "Test Health",
                        onClick = {
                            viewModel.setSttSettings(settings.sttEngineMode, urlInput)
                            viewModel.testHfBackend(urlInput)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(hfHealth, style = MaterialTheme.typography.labelSmall, color = spec.primary)
                Spacer(Modifier.height(8.dp))
                FlactisActionButton(
                    text = "Inspect HF Bucket & Models",
                    onClick = { onNavigate("model_manager") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item {
            GlassCard {
                SectionHeader(
                    title = "Microphone Sensitivity & Feedback",
                    subtitle = "On-device EN SpeechRecognizer supported: ${speechState.isOnDeviceSupported}"
                )
                Spacer(Modifier.height(8.dp))
                Text("Voice Sensitivity: ${(settings.voiceSensitivity * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                Slider(
                    value = settings.voiceSensitivity,
                    onValueChange = {
                        viewModel.setInteractionToggles(it, settings.audioFeedback, settings.hapticVibration, settings.continuousConversationMode)
                    },
                    valueRange = 0.2f..1.0f
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Audio Activation Cue")
                    Switch(
                        checked = settings.audioFeedback,
                        onCheckedChange = {
                            viewModel.setInteractionToggles(settings.voiceSensitivity, it, settings.hapticVibration, settings.continuousConversationMode)
                        }
                    )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Haptic Vibration")
                    Switch(
                        checked = settings.hapticVibration,
                        onCheckedChange = {
                            viewModel.setInteractionToggles(settings.voiceSensitivity, settings.audioFeedback, it, settings.continuousConversationMode)
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun SpeechModelManagerScreen(viewModel: FlactisViewModel) {
    val spec = LocalFlactisTokens.current.themeSpec
    val report by viewModel.bucketReport.collectAsStateWithLifecycle()
    val dl by viewModel.bucketDownloadState.collectAsStateWithLifecycle()
    val hw by viewModel.hardwareStatus.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            GlassCard(borderColor = spec.primary) {
                SectionHeader(
                    title = "Hugging Face Bucket Inspector",
                    subtitle = report.bucketId
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "Architecture: ${report.architecture}\n" +
                        "Precision & Weights: ${report.dtype}\n" +
                        "Sampling Rate: ${report.samplingRateHz} Hz • Live Synced: ${report.isLiveSynced}\n" +
                        "Vocab Tokens (${report.vocabTokens.size}): ${report.vocabTokens.joinToString(" ")}",
                    style = MaterialTheme.typography.labelSmall,
                    color = spec.onSurface
                )
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = WarningAmber.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(20.dp))
                        Text(report.compatibilitySummary, style = MaterialTheme.typography.labelSmall, color = spec.onBackground)
                    }
                }
                Spacer(Modifier.height(8.dp))
                FlactisActionButton(
                    text = "Sync Live Bucket Manifest from Hugging Face",
                    icon = Icons.Rounded.Refresh,
                    onClick = { viewModel.inspectHfBucketLive() },
                    modifier = Modifier.fillMaxWidth().testTag("sync_hf_bucket_btn")
                )
                report.lastError?.let {
                    Spacer(Modifier.height(4.dp))
                    Text(it, style = MaterialTheme.typography.labelSmall, color = WarningAmber)
                }
            }
        }

        item {
            GlassCard {
                SectionHeader(
                    title = "Device Hardware & Storage Readiness",
                    subtitle = "RAM: ${hw.availableRamMb} MB free / ${hw.totalRamMb} MB • ABI: ${hw.primaryAbi}"
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Free Internal Storage: ${hw.freeStorageMb} MB • Full 1.26 GB Checkpoint Safe: ${if (hw.storageSufficientForFullCheckpoint) "Yes" else "Low Storage (<1800 MB)"}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (hw.storageSufficientForFullCheckpoint) SuccessGreen else WarningAmber
                )
                if (dl.phase != ModelDownloadPhase.IDLE) {
                    Spacer(Modifier.height(8.dp))
                    Text("${dl.phase.name}: ${dl.message}", style = MaterialTheme.typography.labelSmall, color = spec.primary)
                    if (dl.phase == ModelDownloadPhase.DOWNLOADING) {
                        Spacer(Modifier.height(4.dp))
                        LinearProgressIndicator(progress = { dl.progress }, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(4.dp))
                        FlactisActionButton(
                            text = "Pause Download",
                            icon = Icons.Rounded.Pause,
                            onClick = { viewModel.pauseBucketDownload() }
                        )
                    }
                }
            }
        }

        items(report.files, key = { it.path }) { file ->
            val sizeStr = when {
                file.sizeBytes >= 1_000_000L -> "${"%.2f".format(file.sizeBytes / (1024f * 1024f))} MB"
                file.sizeBytes >= 1024L -> "${file.sizeBytes / 1024L} KB"
                else -> "${file.sizeBytes} B"
            }
            GlassCard(cornerRadius = 14.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(file.path, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "$sizeStr • ${if (file.verified) "Verified on disk" else if (file.localBytes > 0) "Partial: ${file.localBytes / 1024} KB" else "Remote on HF Bucket"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (file.verified) SuccessGreen else spec.onSurface
                        )
                    }
                    Row {
                        if (file.verified) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = "Verified", tint = SuccessGreen, modifier = Modifier.padding(8.dp))
                            IconButton(onClick = { viewModel.removeBucketFile(file.path) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete cached file", tint = MaterialTheme.colorScheme.error)
                            }
                        } else {
                            IconButton(onClick = { viewModel.downloadBucketFile(file) }) {
                                Icon(Icons.Rounded.CloudDownload, contentDescription = "Download ${file.path}", tint = spec.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FishAudioSettingsScreen(viewModel: FlactisViewModel) {
    val spec = LocalFlactisTokens.current.themeSpec
    val settings by viewModel.settingsState.collectAsStateWithLifecycle()
    val fishStatus by viewModel.fishAudioStatus.collectAsStateWithLifecycle()
    val hasKey by viewModel.hasFishKey.collectAsStateWithLifecycle()
    val keySource by viewModel.fishKeySource.collectAsStateWithLifecycle()

    val resolvedInitialVoice = remember(settings.fishAudioVoiceId) {
        viewModel.resolveEffectiveFishVoiceId(settings.fishAudioVoiceId)
    }

    var apiKeyInput by remember { mutableStateOf("") }
    var voiceIdInput by remember(resolvedInitialVoice) { mutableStateOf(resolvedInitialVoice) }
    var sampleText by remember { mutableStateOf("FLACTIS Fish Audio neural voice model connected and ready.") }
    val models = listOf("s1", "speech-1.6", "speech-1.5", "s3-pro", "s3-pro-free")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            GlassCard(borderColor = if (fishStatus.isConnected) SuccessGreen else spec.primary) {
                SectionHeader(
                    title = "Fish Audio Voice Model Connection",
                    subtitle = fishStatus.lastStatus
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "Key Source: $keySource\nActive Engine: ${settings.ttsEngineMode.label} • Model: ${settings.fishAudioModel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (hasKey) SuccessGreen else spec.onSurface
                )
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Use Fish Audio as Primary Voice")
                    Switch(
                        checked = settings.ttsEngineMode == TtsEngineMode.FISH_AUDIO,
                        modifier = Modifier.testTag("fish_audio_primary_switch"),
                        onCheckedChange = { useFish ->
                            viewModel.setFishAudioSettings(
                                if (useFish) TtsEngineMode.FISH_AUDIO else TtsEngineMode.ANDROID_NATIVE,
                                settings.fishAudioModel,
                                voiceIdInput,
                                settings.fishAudioSpeed,
                                settings.fishAudioVolume
                            )
                        }
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text("Fish Audio Model Header", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    models.forEach { m ->
                        FilterChip(
                            selected = settings.fishAudioModel == m,
                            onClick = {
                                viewModel.setFishAudioSettings(
                                    settings.ttsEngineMode,
                                    m,
                                    voiceIdInput,
                                    settings.fishAudioSpeed,
                                    settings.fishAudioVolume
                                )
                            },
                            label = { Text(m) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = voiceIdInput,
                    onValueChange = { voiceIdInput = it },
                    label = { Text("Fish Audio Voice Model / Reference ID") },
                    placeholder = { Text("Paste 32-char Fish Audio model ID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("fish_voice_id_input")
                )
                Spacer(Modifier.height(6.dp))
                Text("Speed: ${"%.2f".format(settings.fishAudioSpeed)}x", style = MaterialTheme.typography.labelSmall)
                Slider(
                    value = settings.fishAudioSpeed,
                    onValueChange = {
                        viewModel.setFishAudioSettings(settings.ttsEngineMode, settings.fishAudioModel, voiceIdInput, it, settings.fishAudioVolume)
                    },
                    valueRange = 0.5f..2.0f
                )
                Text("Volume: ${(settings.fishAudioVolume * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                Slider(
                    value = settings.fishAudioVolume,
                    onValueChange = {
                        viewModel.setFishAudioSettings(settings.ttsEngineMode, settings.fishAudioModel, voiceIdInput, settings.fishAudioSpeed, it)
                    },
                    valueRange = 0.1f..1.0f
                )
            }
        }

        item {
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Security, contentDescription = null, tint = spec.primary)
                    Text("API Key & Voice Model Activation", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    "Configure FISH_AUDIO_API_KEY / FISH_AUDIO_VOICE_ID in AI Studio Secrets or paste them below — local keys are encrypted with Android Keystore AES-256-GCM.",
                    style = MaterialTheme.typography.labelSmall,
                    color = spec.onSurface
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = apiKeyInput,
                    onValueChange = { apiKeyInput = it },
                    label = { Text(if (hasKey) "Replace Fish Audio API Key (optional)" else "Paste Fish Audio API Key") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("fish_api_key_input")
                )
                Spacer(Modifier.height(10.dp))
                FlactisActionButton(
                    text = "Save, Connect & Activate Voice Model",
                    icon = Icons.Rounded.CheckCircle,
                    onClick = {
                        viewModel.connectAndActivateFishAudio(
                            apiKeyInput = apiKeyInput,
                            model = settings.fishAudioModel,
                            voiceIdInput = voiceIdInput,
                            speed = settings.fishAudioSpeed,
                            volume = settings.fishAudioVolume,
                            previewPhrase = sampleText
                        )
                        if (apiKeyInput.isNotBlank()) apiKeyInput = ""
                    },
                    modifier = Modifier.fillMaxWidth().testTag("connect_fish_audio_button")
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlactisActionButton(
                        text = "Save Key Only",
                        onClick = {
                            if (apiKeyInput.isNotBlank()) {
                                viewModel.saveFishAudioKey(apiKeyInput)
                                apiKeyInput = ""
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                    FlactisActionButton(
                        text = "Clear Key",
                        onClick = { viewModel.clearFishAudioKey() },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = sampleText,
                    onValueChange = { sampleText = it },
                    label = { Text("Voice Preview Phrase") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlactisActionButton(
                        text = "Test Connection",
                        onClick = {
                            viewModel.setFishAudioSettings(
                                settings.ttsEngineMode,
                                settings.fishAudioModel,
                                voiceIdInput,
                                settings.fishAudioSpeed,
                                settings.fishAudioVolume
                            )
                            viewModel.testFishAudioConnection()
                        },
                        modifier = Modifier.weight(1f).testTag("test_fish_audio_button")
                    )
                    FlactisActionButton(
                        text = "Preview Audio",
                        icon = Icons.Rounded.PlayArrow,
                        onClick = {
                            viewModel.setFishAudioSettings(
                                settings.ttsEngineMode,
                                settings.fishAudioModel,
                                voiceIdInput,
                                settings.fishAudioSpeed,
                                settings.fishAudioVolume
                            )
                            viewModel.previewFishAudio(sampleText)
                        },
                        modifier = Modifier.weight(1f).testTag("preview_fish_audio_button")
                    )
                }
            }
        }
    }
}
