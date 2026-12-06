package com.example.flactis.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import com.example.flactis.accessibility.FlactisAccessibilityService
import com.example.flactis.floating.FlactisOverlayService
import com.example.flactis.notifications.FlactisNotificationListenerService
import com.example.flactis.security.FlactisSecurityManager
import com.example.flactis.ui.FlactisViewModel
import com.example.flactis.ui.components.FlactisActionButton
import com.example.flactis.ui.components.GlassCard
import com.example.flactis.ui.components.SectionHeader
import com.example.ui.theme.LocalFlactisTokens
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber

@Composable
fun SettingsDashboardScreen(
    viewModel: FlactisViewModel,
    initialFocusSection: String = "all",
    onNavigate: (String) -> Unit
) {
    val context = LocalContext.current
    val spec = LocalFlactisTokens.current.themeSpec
    val settings by viewModel.settingsState.collectAsStateWithLifecycle()
    val isContinuous by viewModel.isContinuousServiceRunning.collectAsStateWithLifecycle()
    val isOverlayShowing by viewModel.isOverlayShowing.collectAsStateWithLifecycle()
    val isAccessibilityOn by viewModel.isAccessibilityConnected.collectAsStateWithLifecycle()

    var wakePhraseInput by remember(settings.customWakePhrases) { mutableStateOf(settings.customWakePhrases.joinToString(", ")) }
    var newPinInput by remember { mutableStateOf("") }
    var voicePassphraseInput by remember(settings.enrolledVoicePhrase) { mutableStateOf(settings.enrolledVoicePhrase) }
    var settingsUnlockPin by remember { mutableStateOf("") }
    var settingsUnlocked by remember { mutableStateOf(!settings.lockSettingsWithPin || !settings.pinEnabled) }

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) viewModel.toggleContinuousListening(true)
    }

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {}

    if (!settingsUnlocked) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            GlassCard {
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = spec.primary, modifier = Modifier.size(40.dp))
                Spacer(Modifier.height(8.dp))
                Text("Settings Locked", style = MaterialTheme.typography.titleLarge)
                Text("Enter your FLACTIS PIN to modify system and security settings.", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = settingsUnlockPin,
                    onValueChange = { settingsUnlockPin = it },
                    label = { Text("PIN") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                FlactisActionButton(
                    text = "Unlock Settings",
                    onClick = {
                        if (viewModel.unlockWithPin(settingsUnlockPin)) {
                            settingsUnlocked = true
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (initialFocusSection != "security") {
            // 1. Studios & Dedicated Settings Hub
            item {
                GlassCard {
                    SectionHeader(title = "Studios & Engines", subtitle = "Customize voice, STT models, Fish Audio, and all 8 themes")
                    Spacer(Modifier.height(10.dp))
                    val studioRows = listOf(
                        Triple("Phone Control Hub (A–I Modules)", Icons.Rounded.Tune, "phone_control"),
                        Triple("Permission Center (13 Checks)", Icons.Rounded.Security, "permission_center"),
                        Triple("Smart Routines & Pipeline Inspector", Icons.Rounded.AutoAwesome, "routines"),
                        Triple("Theme Studio (8 Presets + Custom)", Icons.Rounded.Palette, "theme_studio"),
                        Triple("Voice Studio (Native + Fish Audio)", Icons.Rounded.RecordVoiceOver, "voice_studio"),
                        Triple("Speech Recognition & HF Proxy", Icons.Rounded.Tune, "speech_settings"),
                        Triple("Speech Model Manager (HF Bucket)", Icons.Rounded.CloudDownload, "model_manager"),
                        Triple("Fish Audio API Settings", Icons.Rounded.GraphicEq, "fish_audio"),
                        Triple("Conversation History", Icons.Rounded.History, "history"),
                        Triple("Diagnostics (12 System Checks)", Icons.Rounded.MedicalServices, "diagnostics"),
                        Triple("Battery Optimization Guide", Icons.Rounded.BatterySaver, "battery_guide"),
                        Triple("About FLACTIS & Onboarding", Icons.Rounded.Info, "about")
                    )
                    studioRows.forEach { (title, icon, route) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onNavigate(route) }
                                .padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(icon, contentDescription = null, tint = spec.primary, modifier = Modifier.size(20.dp))
                                Text(title, style = MaterialTheme.typography.titleMedium)
                            }
                            Text("Open", style = MaterialTheme.typography.labelSmall, color = spec.primary)
                        }
                    }
                }
            }

            // 2. Wake Phrases & Foreground Continuous Listening
            item {
                GlassCard {
                    SectionHeader(title = "Wake Word & Continuous Listening", subtitle = "Supports \"Hey Flactis\", \"Hi Flactis\", and custom wake phrases")
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Background Wake-Word Service", style = MaterialTheme.typography.titleMedium)
                            Text(
                                if (isContinuous) "Active in foreground notification" else "Off (manual orb/bar activation saves battery)",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                        Switch(
                            checked = isContinuous,
                            onCheckedChange = { enable ->
                                if (enable && !viewModel.hasRecordAudioPermission()) {
                                    micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                } else {
                                    viewModel.toggleContinuousListening(enable)
                                }
                            }
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = wakePhraseInput,
                        onValueChange = { wakePhraseInput = it },
                        label = { Text("Wake phrases (comma-separated)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(6.dp))
                    FlactisActionButton(
                        text = "Save Wake Phrases",
                        onClick = {
                            val list = wakePhraseInput.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                            viewModel.setWakePhrases(list)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // 3. Permissions, Floating Bubble & Accessibility
            item {
                GlassCard {
                    SectionHeader(title = "Permissions, Floating Bubble & Accessibility")
                    Spacer(Modifier.height(8.dp))
                    PermissionStatusRow("Microphone (Voice)", viewModel.hasRecordAudioPermission()) {
                        micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                    PermissionStatusRow("Contacts & Calls", viewModel.callsManager.hasContactsPermission()) {
                        onNavigate("calls")
                    }
                    PermissionStatusRow("Notifications Post (Android 13+)", true) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                    PermissionStatusRow("Floating Overlay Bubble", FlactisOverlayService.canDrawOverlays(context)) {
                        FlactisOverlayService.openOverlayPermissionSettings(context)
                    }
                    PermissionStatusRow("Accessibility Automation", isAccessibilityOn) {
                        FlactisAccessibilityService.openAccessibilitySettings(context)
                    }
                    PermissionStatusRow("Notification Reader Access", FlactisNotificationListenerService.isPermissionGranted(context)) {
                        FlactisNotificationListenerService.openNotificationListenerSettings(context)
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Floating Assistant Bubble", style = MaterialTheme.typography.titleMedium)
                            Text(if (isOverlayShowing) "Visible over other apps" else "Hidden", style = MaterialTheme.typography.labelSmall)
                        }
                        Switch(
                            checked = isOverlayShowing,
                            onCheckedChange = { enable ->
                                if (enable && !FlactisOverlayService.canDrawOverlays(context)) {
                                    FlactisOverlayService.openOverlayPermissionSettings(context)
                                } else {
                                    viewModel.toggleFloatingBubble(enable)
                                }
                            }
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    FlactisActionButton(
                        text = "Open Full Permission Center (13 Checks)",
                        icon = Icons.Rounded.Security,
                        onClick = { onNavigate("permission_center") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    FlactisActionButton(
                        text = "Battery Optimization Guide",
                        icon = Icons.Rounded.BatterySaver,
                        onClick = { onNavigate("battery_guide") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // 4. Privacy & Security Dashboard
        item {
            GlassCard {
                SectionHeader(
                    title = "Privacy & Security Controls",
                    subtitle = "PIN lock, optional voice passkey, Guest Mode & sensitive confirmations"
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newPinInput,
                        onValueChange = { newPinInput = it.filter { c -> c.isDigit() } },
                        label = { Text(if (settings.pinEnabled) "New PIN (blank disables)" else "Set 4+ digit PIN") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    FlactisActionButton(
                        text = "Save PIN",
                        icon = Icons.Rounded.Security,
                        onClick = {
                            viewModel.configurePin(newPinInput)
                            newPinInput = ""
                        }
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Lock Settings with PIN")
                    Switch(
                        checked = settings.lockSettingsWithPin,
                        onCheckedChange = {
                            viewModel.updateSecurityToggles(
                                lockSettings = it,
                                voiceVerification = settings.voiceVerificationEnabled,
                                enrolledPhrase = settings.enrolledVoicePhrase,
                                guestMode = settings.guestModeEnabled,
                                guestAllowedActions = settings.guestAllowedActions,
                                confirmSensitive = settings.confirmSensitiveCommands
                            )
                        }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Confirm Sensitive Commands")
                    Switch(
                        checked = settings.confirmSensitiveCommands,
                        onCheckedChange = {
                            viewModel.updateSecurityToggles(
                                lockSettings = settings.lockSettingsWithPin,
                                voiceVerification = settings.voiceVerificationEnabled,
                                enrolledPhrase = settings.enrolledVoicePhrase,
                                guestMode = settings.guestModeEnabled,
                                guestAllowedActions = settings.guestAllowedActions,
                                confirmSensitive = it
                            )
                        }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Optional Voice Passphrase Unlock")
                        Text("Convenience only; does NOT replace Android lock screen", style = MaterialTheme.typography.labelSmall)
                    }
                    Switch(
                        checked = settings.voiceVerificationEnabled,
                        onCheckedChange = {
                            viewModel.updateSecurityToggles(
                                lockSettings = settings.lockSettingsWithPin,
                                voiceVerification = it,
                                enrolledPhrase = voicePassphraseInput,
                                guestMode = settings.guestModeEnabled,
                                guestAllowedActions = settings.guestAllowedActions,
                                confirmSensitive = settings.confirmSensitiveCommands
                            )
                        }
                    )
                }
                OutlinedTextField(
                    value = voicePassphraseInput,
                    onValueChange = { voicePassphraseInput = it },
                    label = { Text("Enrolled voice passphrase") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Guest Mode (Restrict Actions)")
                    Switch(
                        checked = settings.guestModeEnabled,
                        onCheckedChange = {
                            viewModel.updateSecurityToggles(
                                lockSettings = settings.lockSettingsWithPin,
                                voiceVerification = settings.voiceVerificationEnabled,
                                enrolledPhrase = settings.enrolledVoicePhrase,
                                guestMode = it,
                                guestAllowedActions = settings.guestAllowedActions,
                                confirmSensitive = settings.confirmSensitiveCommands
                            )
                        }
                    )
                }
                if (settings.guestModeEnabled) {
                    Text("Allowed Guest Capabilities:", style = MaterialTheme.typography.labelLarge)
                    FlactisSecurityManager.allGuestActionCapabilities.forEach { (key, label) ->
                        val checked = key in settings.guestAllowedActions
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { allow ->
                                    val updated = settings.guestAllowedActions.toMutableSet()
                                    if (allow) updated.add(key) else updated.remove(key)
                                    viewModel.updateSecurityToggles(
                                        lockSettings = settings.lockSettingsWithPin,
                                        voiceVerification = settings.voiceVerificationEnabled,
                                        enrolledPhrase = settings.enrolledVoicePhrase,
                                        guestMode = settings.guestModeEnabled,
                                        guestAllowedActions = updated,
                                        confirmSensitive = settings.confirmSensitiveCommands
                                    )
                                }
                            )
                            Text(label, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlactisActionButton(
                        text = "Notifications Hub",
                        onClick = { onNavigate("notifications") },
                        modifier = Modifier.weight(1f)
                    )
                    FlactisActionButton(
                        text = "Memory Vault",
                        onClick = { onNavigate("memory") },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionStatusRow(
    title: String,
    granted: Boolean,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onAction)
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (granted) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = if (granted) SuccessGreen else WarningAmber,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(title, style = MaterialTheme.typography.bodyMedium)
        }
        Text(
            if (granted) "Granted" else "Configure",
            style = MaterialTheme.typography.labelSmall,
            color = if (granted) SuccessGreen else MaterialTheme.colorScheme.primary
        )
    }
}
