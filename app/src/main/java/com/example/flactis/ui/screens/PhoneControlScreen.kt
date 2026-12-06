package com.example.flactis.ui.screens

import android.media.AudioManager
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BrightnessMedium
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Nfc
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.flactis.themes.ThemeAppearanceMode
import com.example.flactis.ui.FlactisViewModel
import com.example.flactis.ui.components.FlactisActionButton
import com.example.flactis.ui.components.GlassCard
import com.example.flactis.ui.components.SectionHeader
import com.example.ui.theme.LocalFlactisTokens
import com.example.ui.theme.WarningAmber
import kotlin.math.roundToInt

@Composable
fun PhoneControlScreen(
    viewModel: FlactisViewModel,
    onNavigate: (String) -> Unit
) {
    val spec = LocalFlactisTokens.current.themeSpec
    val conn by viewModel.connectivitySnapshot.collectAsStateWithLifecycle()
    val disp by viewModel.displaySnapshot.collectAsStateWithLifecycle()
    val vol by viewModel.volumeSnapshot.collectAsStateWithLifecycle()
    val bat by viewModel.batterySnapshot.collectAsStateWithLifecycle()
    val health by viewModel.deviceHealthSnapshot.collectAsStateWithLifecycle()
    val isTorchOn by viewModel.isTorchOn.collectAsStateWithLifecycle()
    val settings by viewModel.settingsState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.refreshSystemTelemetry()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Live Device Telemetry Status Panel (Module F)
        item {
            GlassCard(borderColor = spec.primary) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionHeader(
                        title = "Phone Control & Live Telemetry",
                        subtitle = "${health.deviceModel} • Android ${health.androidVersion}",
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { viewModel.refreshSystemTelemetry() },
                        modifier = Modifier.testTag("refresh_telemetry_btn")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh Telemetry", tint = spec.primary)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TelemetryMiniStat(
                        icon = Icons.Rounded.BatteryChargingFull,
                        title = "Battery",
                        value = "${bat.levelPercent}% • ${bat.healthLabel}",
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryMiniStat(
                        icon = Icons.Rounded.Memory,
                        title = "Free RAM",
                        value = "${health.availableRamMb} / ${health.totalRamMb} MB",
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryMiniStat(
                        icon = Icons.Rounded.Storage,
                        title = "Storage",
                        value = "${"%.1f".format(health.freeStorageGb)} / ${"%.0f".format(health.totalStorageGb)} GB",
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlactisActionButton(
                        text = "Permission Center",
                        onClick = { onNavigate("permission_center") },
                        modifier = Modifier.weight(1f).testTag("open_permission_center_btn")
                    )
                    FlactisActionButton(
                        text = "Smart Routines",
                        onClick = { onNavigate("routines") },
                        modifier = Modifier.weight(1f).testTag("open_routines_btn")
                    )
                }
            }
        }

        // 2. Connectivity (Module A)
        item {
            GlassCard {
                SectionHeader(
                    title = "Connectivity Controls",
                    subtitle = "Wi-Fi: ${if (conn.wifiEnabled) "On" else "Off"} • BT: ${conn.bluetoothEnabled?.let { if (it) "On" else "Off" } ?: "Permission"} • Airplane: ${if (conn.airplaneModeOn) "On" else "Off"}"
                )
                Spacer(Modifier.height(8.dp))
                val tiles = listOf(
                    ControlTileSpec("Wi-Fi Panel", Icons.Rounded.Wifi) { viewModel.systemControlManager.openWifiPanel() },
                    ControlTileSpec("Bluetooth", Icons.Rounded.Bluetooth) { viewModel.systemControlManager.openBluetoothSettings() },
                    ControlTileSpec("Hotspot", Icons.Rounded.WifiTethering) { viewModel.systemControlManager.openHotspotSettings() },
                    ControlTileSpec("Mobile Data", Icons.Rounded.SignalCellularAlt) { viewModel.systemControlManager.openMobileNetworkSettings() },
                    ControlTileSpec("Airplane Mode", Icons.Rounded.AirplanemodeActive) { viewModel.systemControlManager.openAirplaneModeSettings() },
                    ControlTileSpec("NFC", Icons.Rounded.Nfc) { viewModel.systemControlManager.openNfcSettings() },
                    ControlTileSpec("SIM Settings", Icons.Rounded.SimCard) { viewModel.systemControlManager.openSimSettings() },
                    ControlTileSpec(if (isTorchOn) "Torch ON" else "Flashlight", Icons.Rounded.FlashlightOn) {
                        viewModel.systemControlManager.toggleFlashlight()
                    }
                )
                tiles.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { tile ->
                            FlactisActionButton(
                                text = tile.label,
                                icon = tile.icon,
                                onClick = tile.onClick,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // 3. Display Controls (Module B)
        item {
            GlassCard {
                SectionHeader(
                    title = "Display & Appearance",
                    subtitle = "Brightness: ${disp.brightnessPercent}% • Timeout: ${disp.screenTimeoutSeconds}s • Rotation: ${if (disp.autoRotationEnabled) "Auto" else "Locked"}"
                )
                if (!disp.canWriteSystemSettings) {
                    Spacer(Modifier.height(6.dp))
                    FlactisActionButton(
                        text = "Grant 'Modify System Settings' for Direct Brightness",
                        icon = Icons.Rounded.BrightnessMedium,
                        onClick = { viewModel.systemControlManager.openWriteSettingsPermission() },
                        modifier = Modifier.fillMaxWidth().testTag("grant_write_settings_btn")
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text("Screen Brightness: ${disp.brightnessPercent}%", style = MaterialTheme.typography.labelLarge)
                Slider(
                    value = disp.brightnessPercent.toFloat(),
                    onValueChange = {
                        viewModel.systemControlManager.setBrightnessPercent(it.roundToInt())
                        viewModel.refreshSystemTelemetry()
                    },
                    valueRange = 5f..100f
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Auto Brightness")
                    Switch(
                        checked = disp.autoBrightnessEnabled,
                        onCheckedChange = {
                            viewModel.systemControlManager.setAutoBrightness(it)
                            viewModel.refreshSystemTelemetry()
                        }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Auto Screen Rotation")
                    Switch(
                        checked = disp.autoRotationEnabled,
                        onCheckedChange = {
                            viewModel.systemControlManager.setAutoRotation(it)
                            viewModel.refreshSystemTelemetry()
                        }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Dark Mode Preference")
                    Switch(
                        checked = settings.appearanceMode != ThemeAppearanceMode.FORCE_LIGHT,
                        onCheckedChange = { dark ->
                            viewModel.setAppearanceMode(if (dark) ThemeAppearanceMode.FORCE_DARK else ThemeAppearanceMode.FORCE_LIGHT)
                        }
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text("Screen Timeout Presets", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(15 to "15s", 30 to "30s", 60 to "1m", 120 to "2m", 300 to "5m").forEach { (sec, label) ->
                        FilterChip(
                            selected = disp.screenTimeoutSeconds == sec,
                            onClick = {
                                viewModel.systemControlManager.setScreenTimeoutSeconds(sec)
                                viewModel.refreshSystemTelemetry()
                            },
                            label = { Text(label) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlactisActionButton(
                        text = "Wallpaper",
                        icon = Icons.Rounded.Wallpaper,
                        onClick = { viewModel.systemControlManager.openWallpaperSettings() },
                        modifier = Modifier.weight(1f)
                    )
                    FlactisActionButton(
                        text = "Display & Font Size",
                        icon = Icons.Rounded.DarkMode,
                        onClick = { viewModel.systemControlManager.openDisplaySizeSettings() },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 4. Sound & Ringer Controls (Module C)
        item {
            GlassCard {
                SectionHeader(
                    title = "Sound, Volume & Do Not Disturb",
                    subtitle = "Ringer: ${vol.ringerModeLabel} • DND: ${if (vol.dndEnabled) "On" else "Off"}"
                )
                if (!viewModel.systemControlManager.hasNotificationPolicyAccess()) {
                    Spacer(Modifier.height(6.dp))
                    FlactisActionButton(
                        text = "Grant DND Access for Silent & Do Not Disturb",
                        icon = Icons.Rounded.DoNotDisturbOn,
                        onClick = { viewModel.systemControlManager.openDndPolicyPermission() },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        AudioManager.RINGER_MODE_NORMAL to "Normal",
                        AudioManager.RINGER_MODE_VIBRATE to "Vibrate",
                        AudioManager.RINGER_MODE_SILENT to "Silent"
                    ).forEach { (mode, label) ->
                        FilterChip(
                            selected = vol.ringerModeLabel == label,
                            onClick = {
                                viewModel.systemControlManager.setRingerMode(mode)
                                viewModel.refreshSystemTelemetry()
                            },
                            label = { Text(label) }
                        )
                    }
                    FilterChip(
                        selected = vol.dndEnabled,
                        onClick = {
                            viewModel.systemControlManager.setDoNotDisturb(!vol.dndEnabled)
                            viewModel.refreshSystemTelemetry()
                        },
                        label = { Text(if (vol.dndEnabled) "DND: On" else "DND: Off") }
                    )
                }
                Spacer(Modifier.height(8.dp))
                VolumeStreamSlider("Media Volume", vol.mediaPercent) {
                    viewModel.systemControlManager.setVolumePercent(it, AudioManager.STREAM_MUSIC, "Media")
                    viewModel.refreshSystemTelemetry()
                }
                VolumeStreamSlider("Ringtone Volume", vol.ringPercent) {
                    viewModel.systemControlManager.setVolumePercent(it, AudioManager.STREAM_RING, "Ringtone")
                    viewModel.refreshSystemTelemetry()
                }
                VolumeStreamSlider("Call Volume", vol.callPercent) {
                    viewModel.systemControlManager.setVolumePercent(it, AudioManager.STREAM_VOICE_CALL, "Call")
                    viewModel.refreshSystemTelemetry()
                }
                VolumeStreamSlider("Alarm Volume", vol.alarmPercent) {
                    viewModel.systemControlManager.setVolumePercent(it, AudioManager.STREAM_ALARM, "Alarm")
                    viewModel.refreshSystemTelemetry()
                }
                VolumeStreamSlider("Notification Volume", vol.notificationPercent) {
                    viewModel.systemControlManager.setVolumePercent(it, AudioManager.STREAM_NOTIFICATION, "Notification")
                    viewModel.refreshSystemTelemetry()
                }
                Spacer(Modifier.height(6.dp))
                FlactisActionButton(
                    text = "Open Ringtone Picker",
                    icon = Icons.Rounded.VolumeUp,
                    onClick = { viewModel.systemControlManager.openRingtoneSettings() },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // 5. Camera, Device & Accessibility Quick Controls (Modules F, G, H, I)
        item {
            GlassCard {
                SectionHeader(
                    title = "Camera, Navigation & Accessibility",
                    subtitle = "Hardware camera actions, Maps, Screenshot & Android system actions"
                )
                Spacer(Modifier.height(8.dp))
                val actions = listOf(
                    ControlTileSpec("Open Camera", Icons.Rounded.CameraAlt) { viewModel.cameraMediaManager.openCamera() },
                    ControlTileSpec("Record Video", Icons.Rounded.Videocam) { viewModel.cameraMediaManager.recordVideo() },
                    ControlTileSpec("Screenshot", Icons.Rounded.Screenshot) { viewModel.submitCommand("take screenshot") },
                    ControlTileSpec("Lock Screen", Icons.Rounded.Lock) { viewModel.submitCommand("lock screen") },
                    ControlTileSpec("Go Home", Icons.Rounded.Home) { viewModel.submitCommand("go home") },
                    ControlTileSpec("Recent Apps", Icons.Rounded.ViewCarousel) { viewModel.submitCommand("recent apps") },
                    ControlTileSpec("Quick Settings", Icons.Rounded.Tune) { viewModel.submitCommand("open quick settings") },
                    ControlTileSpec("Notif Panel", Icons.Rounded.Notifications) { viewModel.submitCommand("open notifications panel") },
                    ControlTileSpec("Google Maps", Icons.Rounded.Map) { viewModel.browserManager.openGoogleMaps() },
                    ControlTileSpec("Power Menu", Icons.Rounded.PowerSettingsNew) { viewModel.submitCommand("restart phone") },
                    ControlTileSpec("Device Settings", Icons.Rounded.Settings) { viewModel.systemControlManager.openDeviceSettings() },
                    ControlTileSpec("Battery Saver", Icons.Rounded.BatteryChargingFull) { viewModel.systemControlManager.openBatterySaverSettings() }
                )
                actions.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { tile ->
                            FlactisActionButton(
                                text = tile.label,
                                icon = tile.icon,
                                onClick = tile.onClick,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class ControlTileSpec(
    val label: String,
    val icon: ImageVector,
    val onClick: () -> Unit
)

@Composable
private fun TelemetryMiniStat(
    icon: ImageVector,
    title: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val spec = LocalFlactisTokens.current.themeSpec
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = spec.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, spec.borderGlow.copy(alpha = 0.25f))
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(icon, contentDescription = title, tint = spec.primary, modifier = Modifier.size(18.dp))
            Text(title, style = MaterialTheme.typography.labelSmall, color = spec.onSurface)
            Text(value, style = MaterialTheme.typography.labelMedium, color = spec.onBackground)
        }
    }
}

@Composable
private fun VolumeStreamSlider(
    label: String,
    percent: Int,
    onChangePercent: (Int) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text("$label: $percent%", style = MaterialTheme.typography.labelSmall)
        Slider(
            value = percent.toFloat(),
            onValueChange = { onChangePercent(it.roundToInt()) },
            valueRange = 0f..100f
        )
    }
}
