package com.example.flactis.notifications

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

data class CapturedNotification(
    val key: String,
    val packageName: String,
    val appLabel: String,
    val title: String,
    val text: String,
    val timestamp: Long,
    val isSensitive: Boolean
)

class FlactisNotificationListenerService : NotificationListenerService() {

    companion object {
        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

        private val _notifications = MutableStateFlow<List<CapturedNotification>>(emptyList())
        val notifications: StateFlow<List<CapturedNotification>> = _notifications.asStateFlow()

        private val _speakEvent = MutableSharedFlow<String>(extraBufferCapacity = 8)
        val speakEvent: SharedFlow<String> = _speakEvent.asSharedFlow()

        @Volatile var readerEnabled: Boolean = false
        @Volatile var privacyMode: Boolean = true
        @Volatile var readSensitive: Boolean = false
        @Volatile var allowedPackages: Set<String> = emptySet()
        @Volatile var mutedPackages: Set<String> = emptySet()

        private val sensitiveKeywords = listOf(
            "otp", "verification code", "one-time", "passcode", "pin", "password",
            "cvv", "bank", "balance", "transaction", "security code", "2fa"
        )

        fun isPermissionGranted(context: Context): Boolean {
            val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
                ?: return false
            val cn = ComponentName(context, FlactisNotificationListenerService::class.java).flattenToString()
            return flat.contains(cn)
        }

        fun openNotificationListenerSettings(context: Context) {
            val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(intent) }
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        _isConnected.value = true
    }

    override fun onListenerDisconnected() {
        _isConnected.value = false
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val notification = sbn?.notification ?: return
        val pkg = sbn.packageName ?: return
        if (pkg == packageName) return
        if ((notification.flags and Notification.FLAG_ONGOING_EVENT) != 0) return

        val extras = notification.extras
        val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val body = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        if (title.isEmpty() && body.isEmpty()) return

        val combined = "$title $body".lowercase()
        val isSensitive = notification.visibility == Notification.VISIBILITY_PRIVATE ||
            notification.visibility == Notification.VISIBILITY_SECRET ||
            sensitiveKeywords.any { combined.contains(it) }

        val appLabel = runCatching {
            val info = packageManager.getApplicationInfo(pkg, 0)
            packageManager.getApplicationLabel(info).toString()
        }.getOrDefault(pkg.substringAfterLast('.'))

        val item = CapturedNotification(
            key = sbn.key,
            packageName = pkg,
            appLabel = appLabel,
            title = title,
            text = if (isSensitive && !readSensitive) "[Sensitive content hidden]" else body,
            timestamp = sbn.postTime,
            isSensitive = isSensitive
        )

        _notifications.value = (listOf(item) + _notifications.value.filterNot { it.key == item.key }).take(40)

        if (!readerEnabled) return
        if (pkg in mutedPackages) return
        if (allowedPackages.isNotEmpty() && pkg !in allowedPackages) return
        if (isSensitive && !readSensitive) {
            _speakEvent.tryEmit("New sensitive notification from $appLabel. Content hidden by privacy rules.")
            return
        }

        val spoken = if (privacyMode) {
            "New notification from $appLabel from $title."
        } else {
            "Notification from $appLabel. $title says: $body"
        }
        _speakEvent.tryEmit(spoken)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        val key = sbn?.key ?: return
        _notifications.value = _notifications.value.filterNot { it.key == key }
    }
}
