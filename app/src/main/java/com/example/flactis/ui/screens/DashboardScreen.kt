package com.example.flactis.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.flactis.ui.FlactisViewModel
import com.example.flactis.ui.OrbVisualState
import com.example.flactis.ui.components.FlactisActivationBar
import com.example.flactis.ui.components.FlactisBrandLogo
import com.example.flactis.ui.components.GlassCard
import com.example.flactis.ui.components.HolographicOrb
import com.example.flactis.ui.components.SectionHeader
import com.example.flactis.ui.components.VoiceActivityWaveform
import com.example.ui.theme.LocalFlactisTokens
import com.example.ui.theme.OrbitronFontFamily
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DashboardScreen(
    viewModel: FlactisViewModel,
    onRequestMicPermission: () -> Unit,
    onNavigate: (String) -> Unit
) {
    val tokens = LocalFlactisTokens.current
    val spec = tokens.themeSpec

    val orbState by viewModel.orbState.collectAsStateWithLifecycle()
    val speechState by viewModel.speechState.collectAsStateWithLifecycle()
    val hfAmp by viewModel.hfRecordingAmplitude.collectAsStateWithLifecycle()
    val isHfRec by viewModel.isHfRecording.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val battery by viewModel.batterySnapshot.collectAsStateWithLifecycle()
    val isTorchOn by viewModel.isTorchOn.collectAsStateWithLifecycle()
    val recentCommands by viewModel.recentCommands.collectAsStateWithLifecycle()
    val timerState by viewModel.timerState.collectAsStateWithLifecycle()
    val settings by viewModel.settingsState.collectAsStateWithLifecycle()

    val isActivelyListening = speechState.isListening || isHfRec
    val effectiveAudioLevel = maxOf(speechState.rmsAmplitude, hfAmp)

    var commandText by remember { mutableStateOf("") }
    var nowMillis by remember { mutableStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            viewModel.refreshSystemTelemetry()
            delay(15_000L)
        }
    }

    val timeStr = remember(nowMillis) {
        SimpleDateFormat("h:mm", Locale.getDefault()).format(Date(nowMillis))
    }
    val dateStr = remember(nowMillis) {
        SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date(nowMillis))
    }

    val handleMicTap = {
        if (isActivelyListening) {
            viewModel.stopVoiceListening()
        } else if (orbState == OrbVisualState.SPEAKING) {
            viewModel.interruptAndListen()
        } else if (viewModel.hasRecordAudioPermission()) {
            viewModel.startVoiceListening()
        } else {
            onRequestMicPermission()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 700.dp

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FlactisBrandLogo(compact = true)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(
                            onClick = { onNavigate("theme_studio") },
                            modifier = Modifier.testTag("dashboard_theme_studio_button")
                        ) {
                            Icon(Icons.Rounded.Palette, contentDescription = "Theme Studio", tint = spec.primary)
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = spec.surface.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, spec.primary.copy(alpha = 0.35f)),
                            modifier = Modifier.clickable { viewModel.systemControlManager.openBatterySettings() }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.BatteryChargingFull,
                                    contentDescription = "Battery",
                                    tint = spec.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text("${battery.levelPercent}%", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        IconButton(
                            onClick = { onNavigate("settings") },
                            modifier = Modifier.testTag("dashboard_settings_button")
                        ) {
                            Icon(
                                Icons.Rounded.Settings,
                                contentDescription = "Settings",
                                tint = spec.onBackground
                            )
                        }
                    }
                }
            }

            // Active System Status Strip
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatusMiniChip("Lang: ${settings.language.label}") { onNavigate("voice_studio") }
                    StatusMiniChip("Tone: ${settings.personalityMode.label}") { onNavigate("voice_studio") }
                    StatusMiniChip("Voice: ${settings.ttsEngineMode.label}") { onNavigate("fish_audio") }
                    StatusMiniChip("STT: ${settings.sttEngineMode.label}") { onNavigate("speech_settings") }
                    StatusMiniChip("Session View") { onNavigate("voice_session") }
                }
            }

            // Hero Clock, Central Holographic Orb, Bar Awakening & Primary Mic Dock
            item {
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            OrbHeroBlock(
                                timeStr = timeStr,
                                dateStr = dateStr,
                                orbState = orbState,
                                audioLevel = effectiveAudioLevel,
                                statusBanner = speechState.partialText.ifBlank { statusBanner },
                                wakeLabel = settings.customWakePhrases.firstOrNull() ?: "Hey Flactis",
                                isListening = isActivelyListening,
                                showActivationBar = settings.activationBarEnabled,
                                onOrbTap = handleMicTap,
                                onStopTap = {
                                    viewModel.stopVoiceListening()
                                    viewModel.stopAllVoiceOutput()
                                },
                                onAppsTap = { onNavigate("apps") },
                                onMicTap = handleMicTap,
                                onContactsTap = { onNavigate("calls") }
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CommandInputBar(
                                value = commandText,
                                onValueChange = { commandText = it },
                                onSubmit = {
                                    if (commandText.isNotBlank()) {
                                        viewModel.submitCommand(commandText)
                                        commandText = ""
                                    }
                                }
                            )
                            OrbStatePreviewStrip(
                                currentState = orbState,
                                onSelectState = { viewModel.cycleOrbPreviewState(it) }
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OrbHeroBlock(
                            timeStr = timeStr,
                            dateStr = dateStr,
                            orbState = orbState,
                            audioLevel = effectiveAudioLevel,
                            statusBanner = speechState.partialText.ifBlank { statusBanner },
                            wakeLabel = settings.customWakePhrases.firstOrNull() ?: "Hey Flactis",
                            isListening = isActivelyListening,
                            showActivationBar = settings.activationBarEnabled,
                            onOrbTap = handleMicTap,
                            onStopTap = {
                                viewModel.stopVoiceListening()
                                viewModel.stopAllVoiceOutput()
                            },
                            onAppsTap = { onNavigate("apps") },
                            onMicTap = handleMicTap,
                            onContactsTap = { onNavigate("calls") }
                        )
                        CommandInputBar(
                            value = commandText,
                            onValueChange = { commandText = it },
                            onSubmit = {
                                if (commandText.isNotBlank()) {
                                    viewModel.submitCommand(commandText)
                                    commandText = ""
                                }
                            }
                        )
                    }
                }
            }

            // Active Timer banner
            if (timerState.isRunning) {
                item {
                    val secs = (timerState.remainingMillis / 1000L).coerceAtLeast(0L)
                    val mins = secs / 60
                    val remSecs = secs % 60
                    GlassCard(borderColor = spec.primary) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Timer, contentDescription = null, tint = spec.primary)
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(timerState.label, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "%02d:%02d remaining".format(mins, remSecs),
                                        fontFamily = OrbitronFontFamily,
                                        color = spec.primary
                                    )
                                }
                            }
                            AssistChip(
                                onClick = { viewModel.cancelTimer() },
                                label = { Text("Cancel") }
                            )
                        }
                    }
                }
            }

            // Quick Actions Row
            item {
                SectionHeader(title = "Quick Actions", subtitle = "One-tap hardware, system & web controls")
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionPill(
                        label = if (isTorchOn) "Torch On" else "Flashlight",
                        icon = if (isTorchOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                        active = isTorchOn,
                        onClick = { viewModel.submitCommand("toggle flashlight") }
                    )
                    QuickActionPill(
                        label = "Wi-Fi",
                        icon = Icons.Rounded.Wifi,
                        onClick = { viewModel.systemControlManager.openWifiPanel() }
                    )
                    QuickActionPill(
                        label = "Controls",
                        icon = Icons.Rounded.Tune,
                        onClick = { onNavigate("phone_control") }
                    )
                    QuickActionPill(
                        label = "Camera",
                        icon = Icons.Rounded.CameraAlt,
                        onClick = { viewModel.cameraMediaManager.openCamera() }
                    )
                    QuickActionPill(
                        label = "Maps",
                        icon = Icons.Rounded.Map,
                        onClick = { viewModel.browserManager.openGoogleMaps() }
                    )
                    QuickActionPill(
                        label = "Weather",
                        icon = Icons.Rounded.WbSunny,
                        onClick = { viewModel.systemControlManager.openWeatherShortcut() }
                    )
                    QuickActionPill(
                        label = "Chrome",
                        icon = Icons.Rounded.Public,
                        onClick = { viewModel.browserManager.openChrome() }
                    )
                    QuickActionPill(
                        label = "YouTube",
                        icon = Icons.Rounded.MusicNote,
                        onClick = { viewModel.youTubeManager.openYouTube() }
                    )
                    QuickActionPill(
                        label = "Alarms",
                        icon = Icons.Rounded.Timer,
                        onClick = { viewModel.systemControlManager.openAlarmsApp() }
                    )
                }
            }

            // Studio & Command Modules Grid
            item {
                SectionHeader(title = "FLACTIS Studios & Modules", subtitle = "Full A–I phone control, permissions, voice engines & routines")
                Spacer(Modifier.height(8.dp))
                val shortcuts = listOf(
                    Triple("Phone Control", Icons.Rounded.Tune, "phone_control"),
                    Triple("Permissions", Icons.Rounded.Security, "permission_center"),
                    Triple("Smart Routines", Icons.Rounded.AutoAwesome, "routines"),
                    Triple("Fish Voice API", Icons.Rounded.GraphicEq, "fish_audio"),
                    Triple("Live Session", Icons.Rounded.Mic, "voice_session"),
                    Triple("Theme Studio", Icons.Rounded.Palette, "theme_studio"),
                    Triple("Voice Studio", Icons.Rounded.RecordVoiceOver, "voice_studio"),
                    Triple("Speech Models", Icons.Rounded.CloudDownload, "model_manager"),
                    Triple("Apps", Icons.Rounded.Apps, "apps"),
                    Triple("Calls", Icons.Rounded.Call, "calls"),
                    Triple("Messages", Icons.Rounded.Chat, "messages"),
                    Triple("Music", Icons.Rounded.MusicNote, "music"),
                    Triple("Memory", Icons.Rounded.Bookmark, "memory"),
                    Triple("Files", Icons.Rounded.Folder, "files"),
                    Triple("History", Icons.Rounded.History, "history"),
                    Triple("Diagnostics", Icons.Rounded.MedicalServices, "diagnostics"),
                    Triple("Alerts", Icons.Rounded.NotificationsActive, "notifications"),
                    Triple("Security", Icons.Rounded.Security, "security")
                )
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    shortcuts.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { (title, icon, route) ->
                                GlassCard(
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("shortcut_$route"),
                                    cornerRadius = 16.dp,
                                    onClick = { onNavigate(route) }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(spec.primary.copy(alpha = 0.16f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(icon, contentDescription = title, tint = spec.primary, modifier = Modifier.size(20.dp))
                                        }
                                        Text(
                                            text = title,
                                            style = MaterialTheme.typography.titleMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Recent Commands
            item {
                SectionHeader(
                    title = "Recent Voice & Command Log",
                    subtitle = if (recentCommands.isEmpty()) "Try Urdu, English, or multi-step chained commands" else "Stored locally on device"
                )
            }

            if (recentCommands.isEmpty()) {
                item {
                    val samples = listOf(
                        "Open YouTube, set volume to 40 percent and turn on dark mode",
                        "Hey FLACTIS, Wi-Fi on کرو۔",
                        "میری Brightness آدھی کر دو۔",
                        "Volume 30 percent کرو۔",
                        "Good Morning"
                    )
                    GlassCard {
                        Text("Tap a sample command to run:", style = MaterialTheme.typography.labelLarge)
                        Spacer(Modifier.height(8.dp))
                        samples.forEach { cmd ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { viewModel.submitCommand(cmd) }
                                    .padding(vertical = 8.dp, horizontal = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("\"$cmd\"", style = MaterialTheme.typography.bodyMedium, color = spec.primary)
                                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Run", tint = spec.primary, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            } else {
                items(recentCommands.take(6), key = { it.id }) { entry ->
                    GlassCard(
                        cornerRadius = 14.dp,
                        onClick = { viewModel.submitCommand(entry.rawInput) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entry.rawInput, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(entry.responseText, style = MaterialTheme.typography.bodyMedium, color = spec.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                entry.status,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (entry.status == "EXECUTED") spec.primary else MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            if (!isWide) {
                item {
                    OrbStatePreviewStrip(
                        currentState = orbState,
                        onSelectState = { viewModel.cycleOrbPreviewState(it) }
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusMiniChip(text: String, onClick: () -> Unit) {
    val spec = LocalFlactisTokens.current.themeSpec
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = spec.surface.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, spec.borderGlow.copy(alpha = 0.35f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = spec.primary,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun OrbHeroBlock(
    timeStr: String,
    dateStr: String,
    orbState: OrbVisualState,
    audioLevel: Float,
    statusBanner: String,
    wakeLabel: String,
    isListening: Boolean,
    showActivationBar: Boolean,
    onOrbTap: () -> Unit,
    onStopTap: () -> Unit,
    onAppsTap: () -> Unit,
    onMicTap: () -> Unit,
    onContactsTap: () -> Unit
) {
    val tokens = LocalFlactisTokens.current
    val spec = tokens.themeSpec

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = timeStr,
            fontFamily = OrbitronFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 44.sp,
            color = spec.onBackground
        )
        Text(
            text = dateStr,
            style = MaterialTheme.typography.bodyMedium,
            color = spec.onSurface
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Hey there! How can I help you today?",
            style = MaterialTheme.typography.bodyLarge,
            color = spec.primary,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(10.dp))

        HolographicOrb(
            orbState = orbState,
            audioLevel = audioLevel,
            onClick = onOrbTap,
            size = 195.dp
        )

        Spacer(Modifier.height(10.dp))

        if (showActivationBar) {
            FlactisActivationBar(
                orbState = orbState,
                audioLevel = audioLevel,
                statusText = statusBanner,
                onMicClick = onMicTap,
                onStopClick = onStopTap,
                onRetryClick = onMicTap
            )
        } else {
            Surface(
                shape = CircleShape,
                color = spec.surface.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, spec.primary.copy(alpha = 0.55f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    VoiceActivityWaveform(
                        isActive = isListening || orbState == OrbVisualState.SPEAKING,
                        audioLevel = audioLevel,
                        modifier = Modifier
                            .width(44.dp)
                            .height(18.dp)
                    )
                    Text(
                        text = if (isListening) "Listening..." else wakeLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = spec.onBackground
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Text(
            text = statusBanner,
            style = MaterialTheme.typography.bodyMedium,
            color = spec.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 12.dp)
        )

        Spacer(Modifier.height(12.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = spec.surface.copy(alpha = 0.8f),
                border = BorderStroke(1.dp, spec.borderGlow.copy(alpha = 0.5f)),
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onAppsTap)
                    .testTag("hero_apps_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Apps, contentDescription = "Open Apps Manager", tint = spec.onBackground)
                }
            }

            Box(
                modifier = Modifier
                    .size(68.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(spec.primary, spec.secondary)
                        )
                    )
                    .border(2.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                    .clickable(onClick = onMicTap)
                    .testTag("hero_mic_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                    contentDescription = if (isListening) "Stop listening" else "Activate microphone",
                    tint = Color.White,
                    modifier = Modifier.size(32.dp)
                )
            }

            Surface(
                shape = CircleShape,
                color = spec.surface.copy(alpha = 0.8f),
                border = BorderStroke(1.dp, spec.borderGlow.copy(alpha = 0.5f)),
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onContactsTap)
                    .testTag("hero_contacts_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Contacts, contentDescription = "Open Calls & Contacts", tint = spec.onBackground)
                }
            }
        }
    }
}

@Composable
private fun CommandInputBar(
    value: String,
    onValueChange: (String) -> Unit,
    onSubmit: () -> Unit
) {
    val spec = LocalFlactisTokens.current.themeSpec
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("command_input_field"),
        placeholder = { Text("Type command, e.g. \"Hey Flactis, open YouTube\"") },
        singleLine = true,
        shape = RoundedCornerShape(18.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = spec.primary,
            unfocusedBorderColor = spec.borderGlow.copy(alpha = 0.45f),
            focusedContainerColor = spec.surface.copy(alpha = 0.72f),
            unfocusedContainerColor = spec.surface.copy(alpha = 0.55f)
        ),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
        keyboardActions = KeyboardActions(onSend = { onSubmit() }),
        trailingIcon = {
            IconButton(
                onClick = onSubmit,
                modifier = Modifier.testTag("send_command_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Execute command", tint = spec.primary)
            }
        }
    )
}

@Composable
private fun QuickActionPill(
    label: String,
    icon: ImageVector,
    active: Boolean = false,
    onClick: () -> Unit
) {
    val spec = LocalFlactisTokens.current.themeSpec
    AssistChip(
        onClick = onClick,
        label = { Text(label) },
        leadingIcon = {
            Icon(
                icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = if (active) Color.White else spec.primary
            )
        },
        colors = AssistChipDefaults.assistChipColors(
            containerColor = if (active) spec.primary.copy(alpha = 0.28f) else spec.surface.copy(alpha = 0.75f),
            labelColor = spec.onBackground
        ),
        border = BorderStroke(1.dp, if (active) spec.primary else spec.borderGlow.copy(alpha = 0.35f))
    )
}

@Composable
private fun OrbStatePreviewStrip(
    currentState: OrbVisualState,
    onSelectState: (OrbVisualState) -> Unit
) {
    val spec = LocalFlactisTokens.current.themeSpec
    GlassCard {
        Text("Orb & Bar Visual States", style = MaterialTheme.typography.titleMedium, color = spec.primary)
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OrbVisualState.entries.forEach { state ->
                val selected = state == currentState
                AssistChip(
                    onClick = { onSelectState(state) },
                    label = { Text(state.label) },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = if (selected) spec.primary.copy(alpha = 0.28f) else spec.surfaceVariant.copy(alpha = 0.5f),
                        labelColor = if (selected) spec.primary else spec.onSurface
                    ),
                    border = BorderStroke(1.dp, if (selected) spec.primary else spec.borderGlow.copy(alpha = 0.25f))
                )
            }
        }
    }
}
