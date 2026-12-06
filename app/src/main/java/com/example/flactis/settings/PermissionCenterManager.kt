package com.example.flactis.settings

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.example.flactis.accessibility.FlactisAccessibilityService
import com.example.flactis.floating.FlactisOverlayService
import com.example.flactis.notifications.FlactisNotificationListenerService

enum class PermissionKind {
    RUNTIME,
    SPECIAL_SETTINGS
}

data class FlactisPermissionStatus(
    val id: String,
    val title: String,
    val rationale: String,
    val granted: Boolean,
    val kind: PermissionKind,
    val runtimePermissions: List<String> = emptyList(),
    val androidNote: String? = null
)

class PermissionCenterManager(
    private val context: Context,
    private val systemControlManager: SystemControlManager
) {
    private fun hasPerm(permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    fun collectAllStatuses(): List<FlactisPermissionStatus> {
        val postNotifGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            hasPerm(Manifest.permission.POST_NOTIFICATIONS)
        } else true

        val btGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            hasPerm(Manifest.permission.BLUETOOTH_CONNECT)
        } else true

        return listOf(
            FlactisPermissionStatus(
                id = "mic",
                title = "Microphone (Voice & Wake Word)",
                rationale = "Required for voice commands, speech recognition, and continuous wake-word listening.",
                granted = hasPerm(Manifest.permission.RECORD_AUDIO),
                kind = PermissionKind.RUNTIME,
                runtimePermissions = listOf(Manifest.permission.RECORD_AUDIO)
            ),
            FlactisPermissionStatus(
                id = "write_settings",
                title = "Modify System Settings (Display & Timeout)",
                rationale = "Lets FLACTIS directly set screen brightness, auto-brightness, screen timeout, auto-rotation, and font scale.",
                granted = systemControlManager.canWriteSystemSettings(),
                kind = PermissionKind.SPECIAL_SETTINGS
            ),
            FlactisPermissionStatus(
                id = "dnd_policy",
                title = "Do Not Disturb Access (Silent & DND)",
                rationale = "Required by Android to switch between Normal, Vibrate, Silent, and Do Not Disturb modes.",
                granted = systemControlManager.hasNotificationPolicyAccess(),
                kind = PermissionKind.SPECIAL_SETTINGS
            ),
            FlactisPermissionStatus(
                id = "accessibility",
                title = "Accessibility Service (Screen & App Control)",
                rationale = "Enables hands-free Home, Recents, Back, Notifications Shade, Quick Settings, Lock Screen, Screenshot, Scroll, Tap, Voice Typing, and Text Selection.",
                granted = FlactisAccessibilityService.isConnected.value,
                kind = PermissionKind.SPECIAL_SETTINGS
            ),
            FlactisPermissionStatus(
                id = "notifications_listener",
                title = "Notification Reader Access",
                rationale = "Reads incoming alerts and message previews aloud with Privacy Mode & OTP protection.",
                granted = FlactisNotificationListenerService.isPermissionGranted(context),
                kind = PermissionKind.SPECIAL_SETTINGS
            ),
            FlactisPermissionStatus(
                id = "overlay",
                title = "Floating Assistant Bubble (Display Over Apps)",
                rationale = "Shows the interactive FLACTIS floating orb over any running app.",
                granted = FlactisOverlayService.canDrawOverlays(context),
                kind = PermissionKind.SPECIAL_SETTINGS
            ),
            FlactisPermissionStatus(
                id = "contacts",
                title = "Contacts (Read & Manage)",
                rationale = "Allows calling contacts by name, opening contact cards, and opening pre-filled contact creation.",
                granted = hasPerm(Manifest.permission.READ_CONTACTS) && hasPerm(Manifest.permission.WRITE_CONTACTS),
                kind = PermissionKind.RUNTIME,
                runtimePermissions = listOf(Manifest.permission.READ_CONTACTS, Manifest.permission.WRITE_CONTACTS)
            ),
            FlactisPermissionStatus(
                id = "phone",
                title = "Phone Calls & Call Log",
                rationale = "Places direct calls (or opens dialer) and enables redial & recent call lookups.",
                granted = hasPerm(Manifest.permission.CALL_PHONE) && hasPerm(Manifest.permission.READ_CALL_LOG),
                kind = PermissionKind.RUNTIME,
                runtimePermissions = listOf(Manifest.permission.CALL_PHONE, Manifest.permission.READ_CALL_LOG)
            ),
            FlactisPermissionStatus(
                id = "sms",
                title = "SMS Messaging (Send & Read Inbox)",
                rationale = "Sends confirmed SMS directly and reads recent SMS inbox messages when permitted.",
                granted = hasPerm(Manifest.permission.SEND_SMS) && hasPerm(Manifest.permission.READ_SMS),
                kind = PermissionKind.RUNTIME,
                runtimePermissions = listOf(Manifest.permission.SEND_SMS, Manifest.permission.READ_SMS),
                androidNote = "On Android 13+ sideloaded APKs, enable 'Allow restricted settings' in App Info if SMS toggles appear grayed out."
            ),
            FlactisPermissionStatus(
                id = "camera",
                title = "Camera & Media Capture",
                rationale = "Controls camera flashlight hardware and launches photo/video camera modes.",
                granted = hasPerm(Manifest.permission.CAMERA),
                kind = PermissionKind.RUNTIME,
                runtimePermissions = listOf(Manifest.permission.CAMERA)
            ),
            FlactisPermissionStatus(
                id = "bluetooth",
                title = "Nearby Devices / Bluetooth Status",
                rationale = "Reads Bluetooth adapter on/off state cleanly on Android 12+.",
                granted = btGranted,
                kind = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PermissionKind.RUNTIME else PermissionKind.SPECIAL_SETTINGS,
                runtimePermissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) listOf(Manifest.permission.BLUETOOTH_CONNECT) else emptyList()
            ),
            FlactisPermissionStatus(
                id = "location",
                title = "Approximate Location",
                rationale = "Supports location-aware navigation shortcuts while respecting Android foreground location policies.",
                granted = hasPerm(Manifest.permission.ACCESS_COARSE_LOCATION),
                kind = PermissionKind.RUNTIME,
                runtimePermissions = listOf(Manifest.permission.ACCESS_COARSE_LOCATION)
            ),
            FlactisPermissionStatus(
                id = "post_notif",
                title = "Post Notifications & Alarms",
                rationale = "Required for background wake-word service notification and scheduled reminders.",
                granted = postNotifGranted,
                kind = PermissionKind.RUNTIME,
                runtimePermissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) listOf(Manifest.permission.POST_NOTIFICATIONS) else emptyList()
            )
        )
    }

    fun openSpecialPermissionScreen(id: String) {
        when (id) {
            "write_settings" -> systemControlManager.openWriteSettingsPermission()
            "dnd_policy" -> systemControlManager.openDndPolicyPermission()
            "accessibility" -> FlactisAccessibilityService.openAccessibilitySettings(context)
            "notifications_listener" -> FlactisNotificationListenerService.openNotificationListenerSettings(context)
            "overlay" -> FlactisOverlayService.openOverlayPermissionSettings(context)
            else -> systemControlManager.openAppDetailsSettings()
        }
    }
}
