package com.example.flactis.voice

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.flactis.core.FlactisLanguage
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

class FlactisVoiceService : Service() {

    companion object {
        const val CHANNEL_ID = "flactis_voice_channel"
        const val NOTIFICATION_ID = 1001
        const val ACTION_START_CONTINUOUS = "com.example.flactis.ACTION_START_CONTINUOUS"
        const val ACTION_STOP_CONTINUOUS = "com.example.flactis.ACTION_STOP_CONTINUOUS"
        const val EXTRA_LANGUAGE_CODE = "language_code"

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        private val _spokenEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
        val spokenEvents: SharedFlow<String> = _spokenEvents.asSharedFlow()

        fun start(context: Context, language: FlactisLanguage) {
            val intent = Intent(context, FlactisVoiceService::class.java).apply {
                action = ACTION_START_CONTINUOUS
                putExtra(EXTRA_LANGUAGE_CODE, language.code)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, FlactisVoiceService::class.java).apply {
                action = ACTION_STOP_CONTINUOUS
            }
            context.startService(intent)
        }
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private var speechManager: FlactisSpeechManager? = null
    private var activeLanguage: FlactisLanguage = FlactisLanguage.ENGLISH
    private var shouldContinue = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
        speechManager = FlactisSpeechManager(
            context = this,
            onFinalTranscript = { text ->
                _spokenEvents.tryEmit(text)
                scheduleNextCycle(650L)
            },
            onErrorMessage = {
                scheduleNextCycle(1500L)
            }
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP_CONTINUOUS -> {
                shouldContinue = false
                speechManager?.stopListening()
                _isRunning.value = false
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_START_CONTINUOUS, null -> {
                val hasMic = ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                if (!hasMic) {
                    _isRunning.value = false
                    stopSelf()
                    return START_NOT_STICKY
                }
                val code = intent?.getStringExtra(EXTRA_LANGUAGE_CODE)
                activeLanguage = FlactisLanguage.entries.firstOrNull { it.code == code }
                    ?: FlactisLanguage.ENGLISH
                shouldContinue = true
                _isRunning.value = true
                val notification = buildNotification()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(
                        NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
                    )
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }
                speechManager?.startListening(activeLanguage, preferOffline = true)
            }
        }
        return START_STICKY
    }

    private fun scheduleNextCycle(delayMs: Long) {
        if (!shouldContinue) return
        mainHandler.postDelayed({
            if (shouldContinue) {
                speechManager?.startListening(activeLanguage, preferOffline = true)
            }
        }, delayMs)
    }

    private fun createChannel() {
        val manager = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.voice_service_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Persistent status while FLACTIS continuous wake-word listening is active"
        }
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, FlactisVoiceService::class.java).apply { action = ACTION_STOP_CONTINUOUS },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("FLACTIS Listening Active")
            .setContentText("Say \"Hey Flactis\" or \"Hi Flactis\" to issue a command")
            .setOngoing(true)
            .setContentIntent(openIntent)
            .addAction(0, "Stop Listening", stopIntent)
            .build()
    }

    override fun onDestroy() {
        shouldContinue = false
        mainHandler.removeCallbacksAndMessages(null)
        speechManager?.stopListening()
        _isRunning.value = false
        super.onDestroy()
    }
}
