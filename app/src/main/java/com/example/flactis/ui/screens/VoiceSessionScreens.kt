package com.example.flactis.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.flactis.ui.FlactisViewModel
import com.example.flactis.ui.OrbVisualState
import com.example.flactis.ui.components.FlactisActionButton
import com.example.flactis.ui.components.FlactisActivationBar
import com.example.flactis.ui.components.GlassCard
import com.example.flactis.ui.components.HolographicOrb
import com.example.flactis.ui.components.SectionHeader
import com.example.flactis.ui.components.VoiceActivityWaveform
import com.example.ui.theme.LocalFlactisTokens

/**
 * Interactive Active Voice Session screen combining:
 * - Listening view (concentric waveform + live partial speech)
 * - Transcription view (real-time Urdu/English text)
 * - Command Execution view (glowing progress bar matching Neon Showcase)
 * - Speaking view (Interrupt / Stop controls)
 * - Continuous Conversation Mode log
 */
@Composable
fun VoiceSessionScreen(
    viewModel: FlactisViewModel,
    onRequestMicPermission: () -> Unit
) {
    val spec = LocalFlactisTokens.current.themeSpec
    val orbState by viewModel.orbState.collectAsStateWithLifecycle()
    val speechState by viewModel.speechState.collectAsStateWithLifecycle()
    val hfAmp by viewModel.hfRecordingAmplitude.collectAsStateWithLifecycle()
    val isHfRec by viewModel.isHfRecording.collectAsStateWithLifecycle()
    val liveTranscript by viewModel.liveTranscript.collectAsStateWithLifecycle()
    val lastResponse by viewModel.lastResponseText.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val turns by viewModel.conversationTurns.collectAsStateWithLifecycle()
    val settings by viewModel.settingsState.collectAsStateWithLifecycle()

    val effectiveListening = speechState.isListening || isHfRec
    val effectiveAmp = maxOf(speechState.rmsAmplitude, hfAmp)

    val activateMic = {
        if (viewModel.hasRecordAudioPermission()) viewModel.startVoiceListening()
        else onRequestMicPermission()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = when (orbState) {
                        OrbVisualState.LISTENING, OrbVisualState.WAKE_UP -> "Listening... Speak Now"
                        OrbVisualState.PROCESSING, OrbVisualState.EXECUTING -> "Executing Command..."
                        OrbVisualState.SPEAKING -> "Speaking Response..."
                        OrbVisualState.ERROR -> "Didn't Catch That"
                        else -> "Live Voice Session"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = spec.primary,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(10.dp))
                HolographicOrb(
                    orbState = orbState,
                    audioLevel = effectiveAmp,
                    onClick = {
                        if (effectiveListening) viewModel.stopVoiceListening()
                        else if (orbState == OrbVisualState.SPEAKING) viewModel.interruptAndListen()
                        else activateMic()
                    },
                    size = 190.dp
                )
                if (orbState == OrbVisualState.PROCESSING || orbState == OrbVisualState.EXECUTING) {
                    Spacer(Modifier.height(12.dp))
                    Text("Please wait...", style = MaterialTheme.typography.bodyMedium, color = spec.onSurface)
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth(0.75f)
                            .height(6.dp),
                        color = spec.primary,
                        trackColor = spec.surfaceVariant
                    )
                }
                Spacer(Modifier.height(12.dp))
                VoiceActivityWaveform(
                    isActive = effectiveListening || orbState == OrbVisualState.SPEAKING,
                    audioLevel = effectiveAmp,
                    modifier = Modifier
                        .fillMaxWidth(0.7f)
                        .height(32.dp)
                )
                Spacer(Modifier.height(12.dp))
                FlactisActivationBar(
                    orbState = orbState,
                    audioLevel = effectiveAmp,
                    statusText = statusBanner,
                    onMicClick = activateMic,
                    onStopClick = {
                        viewModel.stopVoiceListening()
                        viewModel.stopAllVoiceOutput()
                    },
                    onRetryClick = activateMic
                )
            }
        }

        // Live Transcription & Execution Output Card
        item {
            GlassCard {
                SectionHeader(
                    title = "Live Transcription & Response",
                    subtitle = "Engine: ${settings.sttEngineMode.label} • Language: ${settings.language.label}"
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = if (liveTranscript.isBlank()) "Waiting for voice input..." else "You: $liveTranscript",
                    style = MaterialTheme.typography.titleMedium,
                    color = spec.onBackground
                )
                if (lastResponse.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "FLACTIS (${settings.personalityMode.label}): $lastResponse",
                        style = MaterialTheme.typography.bodyMedium,
                        color = spec.primary
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlactisActionButton(
                        text = if (effectiveListening) "Stop Listening" else "Speak Now",
                        icon = if (effectiveListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                        onClick = { if (effectiveListening) viewModel.stopVoiceListening() else activateMic() },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("session_mic_btn")
                    )
                    FlactisActionButton(
                        text = if (orbState == OrbVisualState.SPEAKING) "Interrupt" else "Silence",
                        icon = Icons.Rounded.RecordVoiceOver,
                        onClick = {
                            if (orbState == OrbVisualState.SPEAKING) viewModel.interruptAndListen()
                            else viewModel.stopAllVoiceOutput()
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Continuous Conversation Mode Control
        item {
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Continuous Conversation Mode", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Automatically re-activate microphone after each spoken reply",
                            style = MaterialTheme.typography.labelSmall,
                            color = spec.onSurface
                        )
                    }
                    Switch(
                        checked = settings.continuousConversationMode,
                        onCheckedChange = {
                            viewModel.setInteractionToggles(
                                settings.voiceSensitivity,
                                settings.audioFeedback,
                                settings.hapticVibration,
                                it
                            )
                        }
                    )
                }
                if (turns.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    FlactisActionButton(
                        text = "Clear Session Transcript (${turns.size})",
                        icon = Icons.Rounded.DeleteSweep,
                        onClick = { viewModel.clearConversationSessionTurns() },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        items(turns.reversed(), key = { it.id }) { turn ->
            GlassCard(cornerRadius = 16.dp) {
                Text("You: ${turn.userText}", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text("FLACTIS (${turn.engineTag}): ${turn.assistantText}", style = MaterialTheme.typography.bodyMedium, color = spec.primary)
            }
        }
    }
}
