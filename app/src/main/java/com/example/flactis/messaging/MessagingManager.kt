package com.example.flactis.messaging

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Telephony
import android.telephony.SmsManager
import androidx.core.content.ContextCompat
import com.example.flactis.notifications.FlactisNotificationListenerService

enum class MessagingChannel(val label: String, val packageName: String?) {
    SMS("SMS", null),
    WHATSAPP("WhatsApp", "com.whatsapp"),
    TELEGRAM("Telegram", "org.telegram.messenger"),
    MESSENGER("Facebook Messenger", "com.facebook.orca")
}

data class SmsInboxItem(
    val address: String,
    val body: String,
    val timestamp: Long
)

class MessagingManager(context: Context) {
    private val appContext = context.applicationContext

    fun hasSendSmsPermission(): Boolean =
        ContextCompat.checkSelfPermission(appContext, Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED

    fun hasReadSmsPermission(): Boolean =
        ContextCompat.checkSelfPermission(appContext, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED

    fun isChannelInstalled(channel: MessagingChannel): Boolean {
        val pkg = channel.packageName ?: return true
        return appContext.packageManager.getLaunchIntentForPackage(pkg) != null
    }

    fun readRecentSmsOrNotifications(limit: Int = 5): Pair<Boolean, String> {
        if (hasReadSmsPermission()) {
            val items = mutableListOf<SmsInboxItem>()
            runCatching {
                appContext.contentResolver.query(
                    Telephony.Sms.Inbox.CONTENT_URI,
                    arrayOf(Telephony.Sms.ADDRESS, Telephony.Sms.BODY, Telephony.Sms.DATE),
                    null,
                    null,
                    "${Telephony.Sms.DATE} DESC"
                )?.use { cursor ->
                    val addrIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.ADDRESS)
                    val bodyIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.BODY)
                    val dateIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.DATE)
                    while (cursor.moveToNext() && items.size < limit) {
                        items += SmsInboxItem(
                            address = cursor.getString(addrIdx).orEmpty(),
                            body = cursor.getString(bodyIdx).orEmpty(),
                            timestamp = cursor.getLong(dateIdx)
                        )
                    }
                }
            }
            if (items.isNotEmpty()) {
                val summary = items.joinToString(". ") { "From ${it.address}: ${it.body.take(120)}" }
                return true to summary
            }
        }

        // Graceful fallback to Notification Reader when READ_SMS is not granted/permitted
        if (FlactisNotificationListenerService.isPermissionGranted(appContext)) {
            val recentMsgs = FlactisNotificationListenerService.notifications.value.take(limit)
            if (recentMsgs.isNotEmpty()) {
                val summary = recentMsgs.joinToString(". ") { "${it.appLabel} from ${it.title}: ${it.text}" }
                return true to summary
            }
        }
        return false to "Grant READ_SMS in Permission Center (or enable Notification Access for incoming messages) to read messages aloud."
    }

    fun sendOrLaunchMessage(
        channel: MessagingChannel,
        recipientNumberOrName: String,
        body: String
    ): Pair<Boolean, String> {
        val cleanBody = body.trim()
        val cleanRecipient = recipientNumberOrName.trim()
        if (cleanBody.isEmpty()) return false to "Message text is empty."

        return when (channel) {
            MessagingChannel.SMS -> sendSms(cleanRecipient, cleanBody)
            MessagingChannel.WHATSAPP -> sendWhatsApp(cleanRecipient, cleanBody)
            MessagingChannel.TELEGRAM -> launchAppShare(MessagingChannel.TELEGRAM, cleanBody)
            MessagingChannel.MESSENGER -> launchAppShare(MessagingChannel.MESSENGER, cleanBody)
        }
    }

    private fun sendSms(phoneNumber: String, body: String): Pair<Boolean, String> {
        val isPhoneLike = phoneNumber.any { it.isDigit() }
        if (isPhoneLike && hasSendSmsPermission()) {
            return runCatching {
                val smsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    appContext.getSystemService(SmsManager::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    SmsManager.getDefault()
                }
                val parts = smsManager.divideMessage(body)
                if (parts.size > 1) {
                    smsManager.sendMultipartTextMessage(phoneNumber, null, parts, null, null)
                } else {
                    smsManager.sendTextMessage(phoneNumber, null, body, null, null)
                }
                true to "SMS sent to $phoneNumber."
            }.getOrElse {
                openSmsComposer(phoneNumber, body)
            }
        }
        return openSmsComposer(phoneNumber, body)
    }

    private fun openSmsComposer(phoneNumber: String, body: String): Pair<Boolean, String> {
        val uri = Uri.parse("smsto:${Uri.encode(phoneNumber)}")
        val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
            putExtra("sms_body", body)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            appContext.startActivity(intent)
            true to "Opened SMS composer with your confirmed message."
        }.getOrElse {
            false to "No SMS app found on this device."
        }
    }

    private fun sendWhatsApp(phoneOrName: String, body: String): Pair<Boolean, String> {
        val digits = phoneOrName.filter { it.isDigit() || it == '+' }
        if (digits.length >= 7) {
            val cleanNumber = digits.removePrefix("+")
            val waUri = Uri.parse("https://wa.me/$cleanNumber?text=${Uri.encode(body)}")
            val intent = Intent(Intent.ACTION_VIEW, waUri).apply {
                setPackage("com.whatsapp")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (runCatching { appContext.startActivity(intent) }.isSuccess) {
                return true to "Opened WhatsApp chat with your message."
            }
        }
        return launchAppShare(MessagingChannel.WHATSAPP, body)
    }

    private fun launchAppShare(channel: MessagingChannel, body: String): Pair<Boolean, String> {
        val pkg = channel.packageName ?: return false to "Unsupported app."
        if (!isChannelInstalled(channel)) {
            return false to "${channel.label} is not installed on this device."
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, body)
            setPackage(pkg)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            appContext.startActivity(intent)
            true to "Opened ${channel.label} with your message ready to send."
        }.getOrElse {
            val launch = appContext.packageManager.getLaunchIntentForPackage(pkg)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (launch != null) {
                appContext.startActivity(launch)
                true to "Opened ${channel.label}."
            } else {
                false to "Could not open ${channel.label}."
            }
        }
    }

    fun openMessagingApp(channel: MessagingChannel): Pair<Boolean, String> {
        if (channel == MessagingChannel.SMS) {
            val intent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_APP_MESSAGING)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            return runCatching {
                appContext.startActivity(intent)
                true to "Opened SMS app."
            }.getOrElse { false to "No default SMS app found." }
        }
        val pkg = channel.packageName ?: return false to "Unknown messaging app."
        val launch = appContext.packageManager.getLaunchIntentForPackage(pkg)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        } ?: return false to "${channel.label} is not installed."
        return runCatching {
            appContext.startActivity(launch)
            true to "Opened ${channel.label}."
        }.getOrElse { false to "Could not open ${channel.label}." }
    }
}
