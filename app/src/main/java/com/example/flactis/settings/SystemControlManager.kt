package com.example.flactis.settings

import android.Manifest
import android.app.ActivityManager
import android.app.NotificationManager
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.media.RingtoneManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.net.wifi.WifiManager
import android.nfc.NfcAdapter
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.os.StatFs
import android.provider.AlarmClock
import android.provider.Settings
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.roundToInt

data class BatterySnapshot(
    val levelPercent: Int = 0,
    val isCharging: Boolean = false,
    val temperatureCelsius: Float = 0f,
    val healthLabel: String = "Unknown",
    val pluggedSource: String = "Battery",
    val batterySaverOn: Boolean = false
)

data class VolumeSnapshot(
    val mediaCurrent: Int = 0,
    val mediaMax: Int = 15,
    val ringCurrent: Int = 0,
    val ringMax: Int = 7,
    val alarmCurrent: Int = 0,
    val alarmMax: Int = 7,
    val callCurrent: Int = 0,
    val callMax: Int = 5,
    val notificationCurrent: Int = 0,
    val notificationMax: Int = 7,
    val ringerModeLabel: String = "Normal",
    val dndEnabled: Boolean = false
) {
    val mediaPercent: Int get() = ((mediaCurrent * 100f) / mediaMax.coerceAtLeast(1)).roundToInt()
    val ringPercent: Int get() = ((ringCurrent * 100f) / ringMax.coerceAtLeast(1)).roundToInt()
    val alarmPercent: Int get() = ((alarmCurrent * 100f) / alarmMax.coerceAtLeast(1)).roundToInt()
    val callPercent: Int get() = ((callCurrent * 100f) / callMax.coerceAtLeast(1)).roundToInt()
    val notificationPercent: Int get() = ((notificationCurrent * 100f) / notificationMax.coerceAtLeast(1)).roundToInt()
}

data class ConnectivitySnapshot(
    val wifiEnabled: Boolean = false,
    val wifiConnected: Boolean = false,
    val cellularConnected: Boolean = false,
    val bluetoothEnabled: Boolean? = null,
    val airplaneModeOn: Boolean = false,
    val nfcSupported: Boolean = false,
    val nfcEnabled: Boolean = false
)

data class DisplaySnapshot(
    val brightnessPercent: Int = 50,
    val autoBrightnessEnabled: Boolean = false,
    val screenTimeoutSeconds: Int = 30,
    val autoRotationEnabled: Boolean = true,
    val fontScale: Float = 1.0f,
    val canWriteSystemSettings: Boolean = false
)

data class DeviceHealthSnapshot(
    val totalRamMb: Long = 0L,
    val availableRamMb: Long = 0L,
    val totalStorageGb: Float = 0f,
    val freeStorageGb: Float = 0f,
    val androidVersion: String = Build.VERSION.RELEASE ?: "10+",
    val sdkInt: Int = Build.VERSION.SDK_INT,
    val deviceModel: String = "${Build.MANUFACTURER} ${Build.MODEL}"
)

class SystemControlManager(context: Context) {
    private val appContext = context.applicationContext
    private val cameraManager = appContext.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val notificationManager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
    private val connectivityManager = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    private val wifiManager = appContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
    private val powerManager = appContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
    private val activityManager = appContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager

    private val _isTorchOn = MutableStateFlow(false)
    val isTorchOn: StateFlow<Boolean> = _isTorchOn.asStateFlow()

    private val torchCameraId: String? by lazy {
        runCatching {
            cameraManager?.cameraIdList?.firstOrNull { id ->
                val chars = cameraManager.getCameraCharacteristics(id)
                chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        }.getOrNull()
    }

    init {
        runCatching {
            cameraManager?.registerTorchCallback(object : CameraManager.TorchCallback() {
                override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
                    if (cameraId == torchCameraId) {
                        _isTorchOn.value = enabled
                    }
                }
            }, null)
        }
    }

    fun canWriteSystemSettings(): Boolean = Settings.System.canWrite(appContext)

    fun hasNotificationPolicyAccess(): Boolean =
        notificationManager?.isNotificationPolicyAccessGranted == true

    fun openWriteSettingsPermission() = openPackageScopedSettings(
        Settings.ACTION_MANAGE_WRITE_SETTINGS,
        "Opened Modify System Settings permission screen."
    )

    fun openDndPolicyPermission() = openSystemSettings(
        Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS,
        Settings.ACTION_SOUND_SETTINGS,
        "Opened Do Not Disturb access settings."
    )

    // --- FLASHLIGHT ---

    fun setFlashlight(enabled: Boolean): Pair<Boolean, String> {
        val camId = torchCameraId ?: return false to "No flashlight hardware detected on this device."
        return runCatching {
            cameraManager?.setTorchMode(camId, enabled)
            _isTorchOn.value = enabled
            true to if (enabled) "Flashlight turned on." else "Flashlight turned off."
        }.getOrElse { e ->
            false to "Unable to control flashlight: ${e.localizedMessage ?: "hardware busy"}"
        }
    }

    fun toggleFlashlight(): Pair<Boolean, String> = setFlashlight(!_isTorchOn.value)

    // --- CONNECTIVITY (A) ---

    fun getConnectivitySnapshot(): ConnectivitySnapshot {
        val wifiOn = runCatching { wifiManager?.isWifiEnabled == true }.getOrDefault(false)
        val caps = runCatching {
            connectivityManager?.activeNetwork?.let { connectivityManager.getNetworkCapabilities(it) }
        }.getOrNull()
        val wifiConn = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        val cellConn = caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true
        val airplane = runCatching {
            Settings.Global.getInt(appContext.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) == 1
        }.getOrDefault(false)

        val hasBtPerm = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
        val btEnabled = if (hasBtPerm) {
            runCatching {
                (appContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter?.isEnabled
            }.getOrNull()
        } else null

        val nfcAdapter = runCatching { NfcAdapter.getDefaultAdapter(appContext) }.getOrNull()

        return ConnectivitySnapshot(
            wifiEnabled = wifiOn,
            wifiConnected = wifiConn,
            cellularConnected = cellConn,
            bluetoothEnabled = btEnabled,
            airplaneModeOn = airplane,
            nfcSupported = nfcAdapter != null,
            nfcEnabled = nfcAdapter?.isEnabled == true
        )
    }

    fun handleWifiCommand(desiredOn: Boolean? = null): Pair<Boolean, String> {
        val snap = getConnectivitySnapshot()
        if (desiredOn != null && snap.wifiEnabled == desiredOn) {
            return true to if (desiredOn) "Wi-Fi is already turned on." else "Wi-Fi is already turned off."
        }
        val actionMsg = when (desiredOn) {
            true -> "Opened Wi-Fi panel to confirm turning Wi-Fi on (Android 10+ requires user toggle confirmation)."
            false -> "Opened Wi-Fi panel to confirm turning Wi-Fi off (Android 10+ requires user toggle confirmation)."
            null -> "Opened Android Wi-Fi quick panel."
        }
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            openSystemSettings(Settings.Panel.ACTION_WIFI, Settings.ACTION_WIFI_SETTINGS, actionMsg)
        } else {
            openSystemSettings(Settings.ACTION_WIFI_SETTINGS, Settings.ACTION_SETTINGS, actionMsg)
        }
    }

    fun openWifiPanel() = handleWifiCommand(null)

    fun openBluetoothSettings() = openSystemSettings(
        Settings.ACTION_BLUETOOTH_SETTINGS,
        Settings.ACTION_SETTINGS,
        "Opened Bluetooth settings."
    )

    fun openHotspotSettings() = openSystemSettings(
        "android.settings.TETHER_SETTINGS",
        Settings.ACTION_WIRELESS_SETTINGS,
        "Opened Hotspot & Tethering settings."
    )

    fun openMobileNetworkSettings() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        openSystemSettings(Settings.Panel.ACTION_INTERNET_CONNECTIVITY, Settings.ACTION_NETWORK_OPERATOR_SETTINGS, "Opened Mobile Network & Internet controls.")
    } else {
        openSystemSettings(Settings.ACTION_NETWORK_OPERATOR_SETTINGS, Settings.ACTION_WIRELESS_SETTINGS, "Opened Mobile Network settings.")
    }

    fun openAirplaneModeSettings() = openSystemSettings(
        Settings.ACTION_AIRPLANE_MODE_SETTINGS,
        Settings.ACTION_WIRELESS_SETTINGS,
        "Opened Airplane Mode settings (Android requires manual toggle for radio safety)."
    )

    fun openNfcSettings(): Pair<Boolean, String> {
        val nfc = runCatching { NfcAdapter.getDefaultAdapter(appContext) }.getOrNull()
            ?: return false to "NFC hardware is not available on this device."
        val state = if (nfc.isEnabled) "currently enabled" else "currently disabled"
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            openSystemSettings(Settings.Panel.ACTION_NFC, Settings.ACTION_NFC_SETTINGS, "Opened NFC panel ($state).")
        } else {
            openSystemSettings(Settings.ACTION_NFC_SETTINGS, Settings.ACTION_WIRELESS_SETTINGS, "Opened NFC settings ($state).")
        }
    }

    fun openNetworkSettings() = openSystemSettings(
        Settings.ACTION_WIRELESS_SETTINGS,
        Settings.ACTION_SETTINGS,
        "Opened Network & Internet settings."
    )

    fun openSimSettings() = openSystemSettings(
        "android.settings.MANAGE_ALL_SIM_PROFILES_SETTINGS",
        Settings.ACTION_DATA_ROAMING_SETTINGS,
        "Opened SIM & Mobile Data settings."
    )

    // --- DISPLAY (B) ---

    fun getDisplaySnapshot(): DisplaySnapshot {
        val brightness = getCurrentBrightnessPercent()
        val autoB = runCatching {
            Settings.System.getInt(appContext.contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE) ==
                Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
        }.getOrDefault(false)
        val timeoutMs = runCatching {
            Settings.System.getInt(appContext.contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, 30_000)
        }.getOrDefault(30_000)
        val autoRot = runCatching {
            Settings.System.getInt(appContext.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 1) == 1
        }.getOrDefault(true)
        val fontScale = runCatching {
            Settings.System.getFloat(appContext.contentResolver, Settings.System.FONT_SCALE, 1.0f)
        }.getOrDefault(1.0f)

        return DisplaySnapshot(
            brightnessPercent = brightness,
            autoBrightnessEnabled = autoB,
            screenTimeoutSeconds = (timeoutMs / 1000).coerceAtLeast(10),
            autoRotationEnabled = autoRot,
            fontScale = fontScale,
            canWriteSystemSettings = canWriteSystemSettings()
        )
    }

    fun getCurrentBrightnessPercent(): Int {
        val raw = runCatching {
            Settings.System.getInt(appContext.contentResolver, Settings.System.SCREEN_BRIGHTNESS)
        }.getOrDefault(128)
        return ((raw / 255f) * 100).roundToInt().coerceIn(1, 100)
    }

    fun setBrightnessPercent(percent: Int): Pair<Boolean, String> {
        if (!canWriteSystemSettings()) {
            openWriteSettingsPermission()
            return false to "Grant 'Modify system settings' permission to let FLACTIS adjust screen brightness directly."
        }
        val clamped = percent.coerceIn(1, 100)
        val value = ((clamped / 100f) * 255f).roundToInt().coerceIn(2, 255)
        return runCatching {
            Settings.System.putInt(
                appContext.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            )
            Settings.System.putInt(appContext.contentResolver, Settings.System.SCREEN_BRIGHTNESS, value)
            val verified = getCurrentBrightnessPercent()
            true to "Screen brightness set to $verified%."
        }.getOrElse {
            false to "Unable to write brightness setting: ${it.localizedMessage}"
        }
    }

    fun adjustBrightness(deltaPercent: Int): Pair<Boolean, String> {
        val current = getCurrentBrightnessPercent()
        return setBrightnessPercent((current + deltaPercent).coerceIn(5, 100))
    }

    fun setAutoBrightness(enabled: Boolean): Pair<Boolean, String> {
        if (!canWriteSystemSettings()) {
            openWriteSettingsPermission()
            return false to "Grant 'Modify system settings' permission to change Auto Brightness."
        }
        return runCatching {
            val mode = if (enabled) Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC else Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            Settings.System.putInt(appContext.contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE, mode)
            true to if (enabled) "Auto-brightness enabled." else "Auto-brightness disabled."
        }.getOrElse { false to "Could not change auto-brightness." }
    }

    fun setScreenTimeoutSeconds(seconds: Int): Pair<Boolean, String> {
        if (!canWriteSystemSettings()) {
            openWriteSettingsPermission()
            return false to "Grant 'Modify system settings' permission to change screen timeout."
        }
        val safeSec = seconds.coerceIn(15, 1800)
        return runCatching {
            Settings.System.putInt(appContext.contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, safeSec * 1000)
            val readBackSec = Settings.System.getInt(appContext.contentResolver, Settings.System.SCREEN_OFF_TIMEOUT) / 1000
            val label = if (readBackSec >= 60) "${readBackSec / 60} minute(s)" else "$readBackSec seconds"
            true to "Screen timeout set to $label."
        }.getOrElse { false to "Device restricted setting screen timeout." }
    }

    fun setAutoRotation(enabled: Boolean): Pair<Boolean, String> {
        if (!canWriteSystemSettings()) {
            openWriteSettingsPermission()
            return false to "Grant 'Modify system settings' permission to toggle screen auto-rotation."
        }
        return runCatching {
            Settings.System.putInt(appContext.contentResolver, Settings.System.ACCELEROMETER_ROTATION, if (enabled) 1 else 0)
            true to if (enabled) "Screen auto-rotation turned on." else "Screen auto-rotation locked off."
        }.getOrElse { false to "Could not update screen rotation setting." }
    }

    fun setFontScale(scale: Float): Pair<Boolean, String> {
        if (!canWriteSystemSettings()) {
            openWriteSettingsPermission()
            return false to "Grant 'Modify system settings' permission to change system font size."
        }
        val clamped = scale.coerceIn(0.85f, 1.35f)
        return runCatching {
            Settings.System.putFloat(appContext.contentResolver, Settings.System.FONT_SCALE, clamped)
            true to "System font scale updated to ${"%.2f".format(clamped)}x."
        }.getOrElse {
            openDisplaySizeSettings()
        }
    }

    fun openDisplaySettings() = openSystemSettings(Settings.ACTION_DISPLAY_SETTINGS, Settings.ACTION_SETTINGS, "Opened Android Display settings.")

    fun openDisplaySizeSettings() = openSystemSettings("android.settings.DISPLAY_SIZE_SETTINGS", Settings.ACTION_DISPLAY_SETTINGS, "Opened Display & Font Size settings.")

    fun openDarkModeSettings() = openSystemSettings(
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) Settings.ACTION_DISPLAY_SETTINGS else Settings.ACTION_DISPLAY_SETTINGS,
        Settings.ACTION_SETTINGS,
        "Updated FLACTIS theme mode and opened Android Dark Theme display settings (OS-wide dark mode requires system confirmation)."
    )

    fun openWallpaperSettings(): Pair<Boolean, String> {
        val intent = Intent(Intent.ACTION_SET_WALLPAPER).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        return runCatching {
            appContext.startActivity(Intent.createChooser(intent, "Choose Wallpaper").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
            true to "Opened Wallpaper picker."
        }.getOrElse {
            openSystemSettings(Settings.ACTION_DISPLAY_SETTINGS, Settings.ACTION_SETTINGS, "Opened Display settings for wallpaper.")
        }
    }

    // --- SOUND (C) ---

    fun getVolumeSnapshot(): VolumeSnapshot {
        val audio = audioManager ?: return VolumeSnapshot()
        val ringerLabel = when (audio.ringerMode) {
            AudioManager.RINGER_MODE_SILENT -> "Silent"
            AudioManager.RINGER_MODE_VIBRATE -> "Vibrate"
            else -> "Normal"
        }
        val dndOn = notificationManager?.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
        return VolumeSnapshot(
            mediaCurrent = audio.getStreamVolume(AudioManager.STREAM_MUSIC),
            mediaMax = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1),
            ringCurrent = audio.getStreamVolume(AudioManager.STREAM_RING),
            ringMax = audio.getStreamMaxVolume(AudioManager.STREAM_RING).coerceAtLeast(1),
            alarmCurrent = audio.getStreamVolume(AudioManager.STREAM_ALARM),
            alarmMax = audio.getStreamMaxVolume(AudioManager.STREAM_ALARM).coerceAtLeast(1),
            callCurrent = audio.getStreamVolume(AudioManager.STREAM_VOICE_CALL),
            callMax = audio.getStreamMaxVolume(AudioManager.STREAM_VOICE_CALL).coerceAtLeast(1),
            notificationCurrent = audio.getStreamVolume(AudioManager.STREAM_NOTIFICATION),
            notificationMax = audio.getStreamMaxVolume(AudioManager.STREAM_NOTIFICATION).coerceAtLeast(1),
            ringerModeLabel = ringerLabel,
            dndEnabled = dndOn
        )
    }

    fun adjustVolume(direction: Int, streamType: Int = AudioManager.STREAM_MUSIC, labelName: String = "Media"): Pair<Boolean, String> {
        val audio = audioManager ?: return false to "Audio service unavailable."
        return runCatching {
            audio.adjustStreamVolume(streamType, direction, AudioManager.FLAG_SHOW_UI)
            val newVol = audio.getStreamVolume(streamType)
            val maxVol = audio.getStreamMaxVolume(streamType).coerceAtLeast(1)
            val pct = ((newVol * 100f) / maxVol).roundToInt()
            val label = when (direction) {
                AudioManager.ADJUST_RAISE -> "$labelName volume increased to $pct%."
                AudioManager.ADJUST_LOWER -> "$labelName volume decreased to $pct%."
                AudioManager.ADJUST_MUTE -> "$labelName volume muted."
                AudioManager.ADJUST_UNMUTE -> "$labelName volume unmuted ($pct%)."
                else -> "$labelName volume updated to $pct%."
            }
            true to label
        }.getOrElse {
            false to "Could not adjust $labelName volume."
        }
    }

    fun setStreamVolume(stream: Int, value: Int) {
        runCatching {
            audioManager?.setStreamVolume(stream, value, AudioManager.FLAG_SHOW_UI)
        }
    }

    fun setVolumePercent(percent: Int, streamType: Int = AudioManager.STREAM_MUSIC, streamLabel: String = "Media"): Pair<Boolean, String> {
        val audio = audioManager ?: return false to "Audio service unavailable."
        val clampedPct = percent.coerceIn(0, 100)
        val maxVol = audio.getStreamMaxVolume(streamType).coerceAtLeast(1)
        val targetIndex = ((clampedPct / 100f) * maxVol).roundToInt().coerceIn(0, maxVol)
        return runCatching {
            audio.setStreamVolume(streamType, targetIndex, AudioManager.FLAG_SHOW_UI)
            val actualIndex = audio.getStreamVolume(streamType)
            val actualPct = ((actualIndex * 100f) / maxVol).roundToInt()
            true to "$streamLabel volume set to $actualPct%."
        }.getOrElse {
            false to "Could not change $streamLabel volume (Do Not Disturb or hardware policy may restrict ringer volume)."
        }
    }

    fun setRingerMode(mode: Int): Pair<Boolean, String> {
        val audio = audioManager ?: return false to "Audio service unavailable."
        if (mode == AudioManager.RINGER_MODE_SILENT && !hasNotificationPolicyAccess()) {
            openDndPolicyPermission()
            return false to "Grant 'Do Not Disturb access' so FLACTIS can switch the phone to Silent mode."
        }
        return runCatching {
            audio.ringerMode = mode
            val verified = audio.ringerMode == mode
            val label = when (mode) {
                AudioManager.RINGER_MODE_SILENT -> "Silent Mode enabled."
                AudioManager.RINGER_MODE_VIBRATE -> "Vibrate Mode enabled."
                else -> "Normal Ring mode restored."
            }
            if (verified) true to label else false to "Android DND policy prevented switching ringer mode."
        }.getOrElse {
            openDndPolicyPermission()
            false to "Permission needed in Do Not Disturb Access to modify Silent mode."
        }
    }

    fun setDoNotDisturb(enabled: Boolean): Pair<Boolean, String> {
        val nm = notificationManager ?: return false to "Notification service unavailable."
        if (!hasNotificationPolicyAccess()) {
            openDndPolicyPermission()
            return false to "Grant Do Not Disturb policy access in Android Settings to toggle DND."
        }
        return runCatching {
            val filter = if (enabled) NotificationManager.INTERRUPTION_FILTER_PRIORITY else NotificationManager.INTERRUPTION_FILTER_ALL
            nm.setInterruptionFilter(filter)
            true to if (enabled) "Do Not Disturb turned on." else "Do Not Disturb turned off."
        }.getOrElse {
            false to "Unable to toggle Do Not Disturb."
        }
    }

    fun openSoundSettings() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        openSystemSettings(Settings.Panel.ACTION_VOLUME, Settings.ACTION_SOUND_SETTINGS, "Opened Android Volume panel.")
    } else {
        openSystemSettings(Settings.ACTION_SOUND_SETTINGS, Settings.ACTION_SETTINGS, "Opened Sound settings.")
    }

    fun openRingtoneSettings(): Pair<Boolean, String> {
        val picker = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
            putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_RINGTONE)
            putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Select Phone Ringtone")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            appContext.startActivity(picker)
            true to "Opened Ringtone picker."
        }.getOrElse {
            openSystemSettings(Settings.ACTION_SOUND_SETTINGS, Settings.ACTION_SETTINGS, "Opened Sound & Ringtone settings.")
        }
    }

    // --- DEVICE MANAGEMENT & TELEMETRY (F) ---

    fun getBatterySnapshot(): BatterySnapshot {
        val saverOn = runCatching { powerManager?.isPowerSaveMode == true }.getOrDefault(false)
        val intent = appContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            ?: return BatterySnapshot(batterySaverOn = saverOn)
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        val pct = if (level >= 0) (level * 100) / scale else 0
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
        val tempTenths = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0)
        val healthCode = intent.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_UNKNOWN)
        val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
        val healthLabel = when (healthCode) {
            BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheat"
            BatteryManager.BATTERY_HEALTH_DEAD -> "Dead"
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over Voltage"
            BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
            else -> "Normal"
        }
        val source = when (plugged) {
            BatteryManager.BATTERY_PLUGGED_AC -> "AC Charger"
            BatteryManager.BATTERY_PLUGGED_USB -> "USB"
            BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless"
            else -> "Battery"
        }
        return BatterySnapshot(
            levelPercent = pct,
            isCharging = isCharging,
            temperatureCelsius = tempTenths / 10f,
            healthLabel = healthLabel,
            pluggedSource = source,
            batterySaverOn = saverOn
        )
    }

    fun getDeviceHealthSnapshot(): DeviceHealthSnapshot {
        val memInfo = ActivityManager.MemoryInfo()
        activityManager?.getMemoryInfo(memInfo)
        val stat = StatFs(Environment.getDataDirectory().path)
        val gbDiv = 1024f * 1024f * 1024f
        return DeviceHealthSnapshot(
            totalRamMb = memInfo.totalMem / (1024L * 1024L),
            availableRamMb = memInfo.availMem / (1024L * 1024L),
            totalStorageGb = stat.totalBytes / gbDiv,
            freeStorageGb = stat.availableBytes / gbDiv
        )
    }

    fun openBatterySettings() = openSystemSettings(Intent.ACTION_POWER_USAGE_SUMMARY, Settings.ACTION_BATTERY_SAVER_SETTINGS, "Opened Battery settings.")
    fun openBatterySaverSettings() = openSystemSettings(Settings.ACTION_BATTERY_SAVER_SETTINGS, Intent.ACTION_POWER_USAGE_SUMMARY, "Opened Battery Saver settings.")
    fun openStorageSettings() = openSystemSettings(Settings.ACTION_INTERNAL_STORAGE_SETTINGS, Settings.ACTION_SETTINGS, "Opened Storage settings.")
    fun openLocationSettings() = openSystemSettings(Settings.ACTION_LOCATION_SOURCE_SETTINGS, Settings.ACTION_SETTINGS, "Opened Location settings.")
    fun openDateTimeSettings() = openSystemSettings(Settings.ACTION_DATE_SETTINGS, Settings.ACTION_SETTINGS, "Opened Date & Time settings.")
    fun openDeviceSettings() = openSystemSettings(Settings.ACTION_SETTINGS, Settings.ACTION_DEVICE_INFO_SETTINGS, "Opened Android Device Settings.")
    fun openAlarmsApp() = openSystemSettings(AlarmClock.ACTION_SHOW_ALARMS, Settings.ACTION_DATE_SETTINGS, "Opened Clock & Alarms.")

    fun openBatteryOptimizationSettings(): Pair<Boolean, String> {
        val specific = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = Uri.parse("package:${appContext.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            appContext.startActivity(specific)
            true to "Opened battery optimization prompt for FLACTIS."
        }.getOrElse {
            openSystemSettings(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        }
    }

    fun openAppDetailsSettings(packageName: String = appContext.packageName) =
        openPackageScopedSettings(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "Opened App Info & Permissions screen.", packageName)

    fun openAllAppsPermissionsSettings() = openSystemSettings(
        Settings.ACTION_APPLICATION_SETTINGS,
        Settings.ACTION_SETTINGS,
        "Opened Applications & Permissions settings."
    )

    fun openSystemSettings(
        action: String,
        fallbackAction: String = Settings.ACTION_SETTINGS,
        successMessage: String = "Opened Android Settings."
    ): Pair<Boolean, String> {
        val primary = Intent(action).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        return runCatching {
            appContext.startActivity(primary)
            true to successMessage
        }.getOrElse {
            runCatching {
                appContext.startActivity(Intent(fallbackAction).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
                true to successMessage
            }.getOrElse {
                false to "Unable to open this system settings screen on your device."
            }
        }
    }

    private fun openPackageScopedSettings(
        action: String,
        successMsg: String,
        packageName: String = appContext.packageName
    ): Pair<Boolean, String> {
        val intent = Intent(action).apply {
            data = Uri.parse("package:$packageName")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            appContext.startActivity(intent)
            true to successMsg
        }.getOrElse {
            openSystemSettings(Settings.ACTION_SETTINGS)
        }
    }

    fun openWeatherShortcut(): Pair<Boolean, String> {
        val weatherIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=weather")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            appContext.startActivity(weatherIntent)
            true to "Opening local weather forecast in your browser."
        }.getOrElse {
            false to "No browser available to open weather forecast."
        }
    }
}
