package com.example.flactis.reminders

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.AlarmClock
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.flactis.memory.FlactisDatabase
import com.example.flactis.memory.ReminderEntity
import com.example.flactis.memory.RepeatSchedule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

object ReminderScheduler {
    const val CHANNEL_ID = "flactis_reminders_channel"
    const val EXTRA_REMINDER_ID = "reminder_id"
    const val EXTRA_REMINDER_TITLE = "reminder_title"
    const val EXTRA_IS_ALARM = "is_alarm"

    fun ensureChannel(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.reminder_channel_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Scheduled FLACTIS reminders, routines, and alarms"
            enableVibration(true)
        }
        nm.createNotificationChannel(channel)
    }

    fun scheduleReminder(context: Context, reminder: ReminderEntity) {
        if (!reminder.isEnabled || reminder.isCompleted) return
        ensureChannel(context)
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val pendingIntent = buildPendingIntent(context, reminder)
        val triggerAt = reminder.triggerAtMillis.coerceAtLeast(System.currentTimeMillis() + 2_000L)

        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else true

        if (canExact) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        }
    }

    fun cancelReminder(context: Context, reminderId: Long) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, ReminderAlarmReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            reminderId.toInt(),
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_NO_CREATE
        )
        if (pi != null) alarmManager.cancel(pi)
    }

    fun createSystemClockAlarm(context: Context, hour: Int, minute: Int, label: String): Pair<Boolean, String> {
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hour.coerceIn(0, 23))
            putExtra(AlarmClock.EXTRA_MINUTES, minute.coerceIn(0, 59))
            putExtra(AlarmClock.EXTRA_MESSAGE, label.ifBlank { "FLACTIS Alarm" })
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true to "Opened Clock alarm setup for %02d:%02d.".format(hour, minute)
        }.getOrElse {
            false to "No Clock app handled system alarm creation."
        }
    }

    private fun buildPendingIntent(context: Context, reminder: ReminderEntity): PendingIntent {
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            putExtra(EXTRA_REMINDER_ID, reminder.id)
            putExtra(EXTRA_REMINDER_TITLE, reminder.title)
            putExtra(EXTRA_IS_ALARM, reminder.isAlarm)
        }
        return PendingIntent.getBroadcast(
            context,
            reminder.id.toInt(),
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }
}

class ReminderAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val reminderId = intent.getLongExtra(ReminderScheduler.EXTRA_REMINDER_ID, -1L)
        val title = intent.getStringExtra(ReminderScheduler.EXTRA_REMINDER_TITLE) ?: "FLACTIS Reminder"
        val isAlarm = intent.getBooleanExtra(ReminderScheduler.EXTRA_IS_ALARM, false)

        ReminderScheduler.ensureChannel(context)
        val openIntent = PendingIntent.getActivity(
            context,
            reminderId.toInt(),
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(if (isAlarm) "FLACTIS Alarm" else "FLACTIS Reminder")
            .setContentText(title)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openIntent)
            .build()

        val nm = context.getSystemService(NotificationManager::class.java)
        nm.notify(reminderId.toInt().coerceAtLeast(2000), notification)

        // Reschedule repeating reminders
        if (reminderId > 0L) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val dao = FlactisDatabase.getInstance(context).reminderDao()
                    val existing = dao.getReminderById(reminderId)
                    if (existing != null) {
                        val deltaMs = when (existing.repeatSchedule) {
                            RepeatSchedule.DAILY.name -> 24L * 3600_000L
                            RepeatSchedule.WEEKLY.name -> 7L * 24L * 3600_000L
                            RepeatSchedule.MONTHLY.name -> 30L * 24L * 3600_000L
                            else -> 0L
                        }
                        if (deltaMs > 0L) {
                            val next = existing.copy(triggerAtMillis = System.currentTimeMillis() + deltaMs)
                            dao.updateReminder(next)
                            ReminderScheduler.scheduleReminder(context, next)
                        } else {
                            dao.updateReminder(existing.copy(isCompleted = true))
                        }
                    }
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val active = FlactisDatabase.getInstance(context).reminderDao().getActiveRemindersOnce()
                active.forEach { ReminderScheduler.scheduleReminder(context, it) }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
