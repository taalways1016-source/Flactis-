package com.example.flactis.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.flactis.floating.FlactisOverlayService
import com.example.flactis.notifications.FlactisNotificationListenerService
import com.example.flactis.ui.FlactisViewModel
import com.example.flactis.ui.components.FlactisActionButton
import com.example.flactis.ui.components.FlactisBrandLogo
import com.example.flactis.ui.components.GlassCard
import com.example.flactis.ui.components.SectionHeader
import com.example.ui.theme.LocalFlactisTokens
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber

@Composable
fun ConversationHistoryScreen(viewModel: FlactisViewModel) {
    val spec = LocalFlactisTokens.current.themeSpec
    val settings by viewModel.settingsState.collectAsStateWithLifecycle()
    val commands by viewModel.recentCommands.collectAsStateWithLifecycle()

    var searchQuery by remember { mutableStateOf("") }
    var confirmClearAll by remember { mutableStateOf(false) }

    val filtered = remember(commands, searchQuery) {
        if (searchQuery.isBlank()) commands
        else commands.filter {
            it.rawInput.contains(searchQuery, ignoreCase = true) ||
                it.responseText.contains(searchQuery, ignoreCase = true) ||
                it.matchedIntent.contains(searchQuery, ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassCard {
                SectionHeader(title = "Conversation & Command History", subtitle = "${commands.size} local records")
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Save Conversation History Locally")
                    Switch(
                        checked = settings.saveConversationHistory,
                        onCheckedChange = { viewModel.setSaveConversationHistory(it) }
                    )
                }
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("Search voice history") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (commands.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    FlactisActionButton(
                        text = "Clear All History",
                        icon = Icons.Rounded.DeleteSweep,
                        onClick = { confirmClearAll = true },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                GlassCard {
                    Text("No history records found.", style = MaterialTheme.typography.bodyMedium, color = spec.onSurface)
                }
            }
        } else {
            items(filtered, key = { it.id }) { item ->
                GlassCard(cornerRadius = 14.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.rawInput, style = MaterialTheme.typography.titleMedium)
                            Text("${item.matchedIntent} • ${item.status}", style = MaterialTheme.typography.labelSmall, color = spec.primary)
                            Text(item.responseText, style = MaterialTheme.typography.bodyMedium, color = spec.onSurface)
                        }
                        Row {
                            IconButton(onClick = { viewModel.submitCommand(item.rawInput) }) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Re-run command", tint = spec.primary)
                            }
                            IconButton(onClick = { viewModel.deleteCommandHistoryItem(item.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete item", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmClearAll) {
        AlertDialog(
            onDismissRequest = { confirmClearAll = false },
            title = { Text("Clear All History?") },
            text = { Text("Delete all locally saved command & conversation history entries?") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.clearAllCommandHistory()
                    confirmClearAll = false
                }) { Text("Clear All") }
            },
            dismissButton = { TextButton(onClick = { confirmClearAll = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun DiagnosticsScreen(viewModel: FlactisViewModel) {
    val context = LocalContext.current
    val spec = LocalFlactisTokens.current.themeSpec
    val speech by viewModel.speechState.collectAsStateWithLifecycle()
    val tts by viewModel.ttsStatus.collectAsStateWithLifecycle()
    val battery by viewModel.batterySnapshot.collectAsStateWithLifecycle()
    val hw by viewModel.hardwareStatus.collectAsStateWithLifecycle()
    val isAccessibility by viewModel.isAccessibilityConnected.collectAsStateWithLifecycle()
    val isContinuous by viewModel.isContinuousServiceRunning.collectAsStateWithLifecycle()
    val hfHealth by viewModel.hfBackendHealth.collectAsStateWithLifecycle()
    val fishStatus by viewModel.fishAudioStatus.collectAsStateWithLifecycle()
    val settings by viewModel.settingsState.collectAsStateWithLifecycle()

    val checks = listOf(
        Triple("Microphone Permission", viewModel.hasRecordAudioPermission(), if (viewModel.hasRecordAudioPermission()) "Granted" else "Not granted"),
        Triple("Overlay Bubble Permission", FlactisOverlayService.canDrawOverlays(context), if (FlactisOverlayService.canDrawOverlays(context)) "Granted" else "Disabled"),
        Triple("Accessibility Automation Service", isAccessibility, if (isAccessibility) "Connected" else "Inactive"),
        Triple("Notification Reader Access", FlactisNotificationListenerService.isPermissionGranted(context), if (FlactisNotificationListenerService.isPermissionGranted(context)) "Enabled" else "Off"),
        Triple("Android SpeechRecognizer Installed", speech.isRecognitionAvailable, if (speech.isRecognitionAvailable) "Available" else "Unavailable"),
        Triple("On-Device Offline English STT", speech.isOnDeviceSupported, if (speech.isOnDeviceSupported) "Supported" else "System service only"),
        Triple("Android Native TTS Ready", tts.isReady, tts.engineSummary),
        Triple("Urdu TTS Language Available", tts.urduAvailable, if (tts.urduAvailable) "ur-PK Ready" else "Install Urdu TTS pack in Android Settings"),
        Triple("Wake-Word Foreground Service", isContinuous, if (isContinuous) "Listening in background" else "Off (manual tap)"),
        Triple("Device Storage & RAM", hw.storageSufficientForFullCheckpoint, "${hw.availableRamMb} MB RAM • ${hw.freeStorageMb} MB Storage (${hw.primaryAbi})"),
        Triple("HF Backend Proxy", settings.hfBackendUrl.isNotBlank(), hfHealth),
        Triple("Fish Audio Voice API", fishStatus.isConnected, fishStatus.lastStatus)
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            GlassCard {
                SectionHeader(title = "FLACTIS System Diagnostics", subtitle = "Battery: ${battery.levelPercent}% (${battery.healthLabel})")
                Spacer(Modifier.height(8.dp))
                FlactisActionButton(
                    text = "Refresh All Checks",
                    icon = Icons.Rounded.Refresh,
                    onClick = {
                        viewModel.refreshSystemTelemetry()
                        if (settings.hfBackendUrl.isNotBlank()) viewModel.testHfBackend(settings.hfBackendUrl)
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        items(checks) { (label, ok, detail) ->
            GlassCard(cornerRadius = 14.dp) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(
                        imageVector = if (ok) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = if (ok) SuccessGreen else WarningAmber,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(label, style = MaterialTheme.typography.titleMedium)
                        Text(detail, style = MaterialTheme.typography.labelSmall, color = spec.onSurface)
                    }
                }
            }
        }
    }
}

@Composable
fun BatteryOptimizationGuideScreen(viewModel: FlactisViewModel) {
    val spec = LocalFlactisTokens.current.themeSpec
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassCard {
                SectionHeader(
                    title = "Background & Battery Optimization Guide",
                    subtitle = "Ensure uninterrupted wake-word detection & floating bubble persistence"
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Android OEMs aggressively kill background microphone services unless battery restrictions are relaxed:\n\n" +
                        "1. Open Android Battery Optimization below and set FLACTIS to 'Unrestricted'.\n" +
                        "2. Xiaomi / MIUI / HyperOS: Enable Autostart and set Battery Saver to 'No restrictions'.\n" +
                        "3. Samsung One UI: Remove FLACTIS from 'Sleeping / Deep Sleeping Apps' in Device Care.\n" +
                        "4. Oppo / Realme / OnePlus: Enable 'Allow Background Activity' in App Battery Usage.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = spec.onSurface
                )
                Spacer(Modifier.height(12.dp))
                FlactisActionButton(
                    text = "Open Android Battery Optimization Settings",
                    icon = Icons.Rounded.BatterySaver,
                    onClick = { viewModel.systemControlManager.openBatteryOptimizationSettings() },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun AboutFlactisScreen(viewModel: FlactisViewModel) {
    val spec = LocalFlactisTokens.current.themeSpec
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassCard {
                FlactisBrandLogo(modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(14.dp))
                SectionHeader(
                    title = "FLACTIS — Version 2.0",
                    subtitle = "Fully Local Automated Command & Task Intelligence System"
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "• Privacy First: Commands, notes, reminders, and history stay in local Room & Keystore storage.\n" +
                        "• Zero Mandatory AI Chatbots: No Gemini, ChatGPT, Qwen, or LLM dependency.\n" +
                        "• Hugging Face Bucket: Inspects & connects securely via backend proxy to tahaahmad4667/personal-speech-to-text-model-bucket (English Wav2Vec2ForCTC), with Android SpeechRecognizer handling Urdu script (اردو) & offline commands.\n" +
                        "• Voice Engines: Android Native TTS default + optional Fish Audio API provider.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = spec.onSurface
                )
                Spacer(Modifier.height(12.dp))
                FlactisActionButton(
                    text = "Replay Interactive Onboarding",
                    onClick = { viewModel.replayOnboarding() },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
