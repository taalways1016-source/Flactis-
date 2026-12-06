package com.example.flactis.floating

import android.annotation.SuppressLint
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import com.example.MainActivity
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs

enum class FloatingAssistantState(val label: String, val accentHex: String) {
    IDLE("Idle", "#00E5FF"),
    ACTIVATED("Activated", "#147DFF"),
    LISTENING("Listening...", "#00E5FF"),
    TRANSCRIBING("Transcribing...", "#64FFDA"),
    EXECUTING("Executing...", "#147DFF"),
    SPEAKING("Speaking...", "#895BFF"),
    ERROR("Error", "#FF5263")
}

class FlactisOverlayService : Service() {

    companion object {
        private val _isShowing = MutableStateFlow(false)
        val isShowing: StateFlow<Boolean> = _isShowing.asStateFlow()

        private val _orbStatusLabel = MutableStateFlow("Tap Orb")
        val orbStatusLabel: StateFlow<String> = _orbStatusLabel.asStateFlow()

        private val _transcriptPreview = MutableStateFlow("")
        val transcriptPreview: StateFlow<String> = _transcriptPreview.asStateFlow()

        private val _floatingState = MutableStateFlow(FloatingAssistantState.IDLE)
        val floatingState: StateFlow<FloatingAssistantState> = _floatingState.asStateFlow()

        private val _quickVoiceTrigger = MutableSharedFlow<Unit>(extraBufferCapacity = 4)
        val quickVoiceTrigger: SharedFlow<Unit> = _quickVoiceTrigger.asSharedFlow()

        private val _stopVoiceTrigger = MutableSharedFlow<Unit>(extraBufferCapacity = 4)
        val stopVoiceTrigger: SharedFlow<Unit> = _stopVoiceTrigger.asSharedFlow()

        fun canDrawOverlays(context: Context): Boolean = Settings.canDrawOverlays(context)

        fun openOverlayPermissionSettings(context: Context) {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:${context.packageName}")
            ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            runCatching { context.startActivity(intent) }
        }

        fun start(context: Context) {
            if (!canDrawOverlays(context)) return
            context.startService(Intent(context, FlactisOverlayService::class.java))
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, FlactisOverlayService::class.java))
        }

        fun updateOverlayState(
            state: FloatingAssistantState,
            label: String = state.label,
            transcript: String = _transcriptPreview.value
        ) {
            _floatingState.value = state
            _orbStatusLabel.value = label
            _transcriptPreview.value = transcript
        }

        fun updateStatusLabel(label: String) {
            _orbStatusLabel.value = label
        }
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private var windowManager: WindowManager? = null
    private var rootContainer: LinearLayout? = null
    private var expandedPanel: LinearLayout? = null
    private var statusTextView: TextView? = null
    private var transcriptTextView: TextView? = null
    private var micInterruptBtn: TextView? = null
    private var isExpanded = false

    private val refreshRunnable = object : Runnable {
        override fun run() {
            val st = _floatingState.value
            statusTextView?.text = _orbStatusLabel.value
            statusTextView?.setTextColor(Color.parseColor(st.accentHex))
            val preview = _transcriptPreview.value
            transcriptTextView?.apply {
                text = preview
                visibility = if (preview.isNotBlank()) View.VISIBLE else View.GONE
            }
            micInterruptBtn?.text = when (st) {
                FloatingAssistantState.LISTENING, FloatingAssistantState.SPEAKING -> "Interrupt"
                else -> "Speak"
            }
            if (_isShowing.value) {
                mainHandler.postDelayed(this, 350L)
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    @SuppressLint("ClickableViewAccessibility")
    override fun onCreate() {
        super.onCreate()
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }

        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        val density = resources.displayMetrics.density
        val orbSizePx = (58 * density).toInt()
        val padPx = (10 * density).toInt()

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (24 * density).toInt()
            y = (220 * density).toInt()
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val orbDrawable = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(Color.parseColor("#00E5FF"), Color.parseColor("#147DFF"), Color.parseColor("#895BFF"))
        ).apply {
            shape = GradientDrawable.OVAL
            setStroke((2 * density).toInt(), Color.parseColor("#C9D5E5"))
        }

        val orbButton = TextView(this).apply {
            text = "F"
            textSize = 21f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            background = orbDrawable
            elevation = 16f
            layoutParams = LinearLayout.LayoutParams(orbSizePx, orbSizePx)
            contentDescription = "FLACTIS Floating Orb"
        }

        val pillBg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 24 * density
            setColor(Color.parseColor("#EB07111F"))
            setStroke((1.5f * density).toInt(), Color.parseColor("#00E5FF"))
        }

        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = pillBg
            setPadding(padPx, padPx / 2, padPx, padPx / 2)
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { marginStart = (8 * density).toInt() }
        }

        val statusTv = TextView(this).apply {
            text = _orbStatusLabel.value
            textSize = 12f
            setTextColor(Color.parseColor("#00E5FF"))
        }
        statusTextView = statusTv

        val transcriptTv = TextView(this).apply {
            text = ""
            textSize = 11f
            maxLines = 2
            setTextColor(Color.parseColor("#C9D5E5"))
            visibility = View.GONE
        }
        transcriptTextView = transcriptTv

        val actionRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val micBtn = TextView(this).apply {
            text = "Speak"
            textSize = 12f
            setTextColor(Color.WHITE)
            setPadding(0, padPx / 2, padPx, padPx / 2)
            setOnClickListener {
                updateOverlayState(FloatingAssistantState.LISTENING, "Listening...")
                _quickVoiceTrigger.tryEmit(Unit)
                openDashboard(triggerVoice = true)
            }
        }
        micInterruptBtn = micBtn

        val stopBtn = TextView(this).apply {
            text = "Stop"
            textSize = 12f
            setTextColor(Color.parseColor("#FFD166"))
            setPadding(padPx / 2, padPx / 2, padPx, padPx / 2)
            setOnClickListener {
                _stopVoiceTrigger.tryEmit(Unit)
                updateOverlayState(FloatingAssistantState.IDLE, "Stopped")
            }
        }

        val openBtn = TextView(this).apply {
            text = "Open"
            textSize = 12f
            setTextColor(Color.parseColor("#C9D5E5"))
            setPadding(padPx / 2, padPx / 2, padPx, padPx / 2)
            setOnClickListener { openDashboard(triggerVoice = false) }
        }

        val minBtn = TextView(this).apply {
            text = "Min"
            textSize = 12f
            setTextColor(Color.parseColor("#9FB0C7"))
            setPadding(padPx / 2, padPx / 2, padPx, padPx / 2)
            setOnClickListener {
                isExpanded = false
                panel.visibility = View.GONE
            }
        }

        val closeBtn = TextView(this).apply {
            text = "Close"
            textSize = 12f
            setTextColor(Color.parseColor("#FF6B8A"))
            setPadding(padPx / 2, padPx / 2, padPx / 2, padPx / 2)
            setOnClickListener { stopSelf() }
        }

        actionRow.addView(micBtn)
        actionRow.addView(stopBtn)
        actionRow.addView(openBtn)
        actionRow.addView(minBtn)
        actionRow.addView(closeBtn)

        panel.addView(statusTv)
        panel.addView(transcriptTv)
        panel.addView(actionRow)

        var initialX = 0
        var initialY = 0
        var touchX = 0f
        var touchY = 0f
        var moved = false

        orbButton.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    touchX = event.rawX
                    touchY = event.rawY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - touchX).toInt()
                    val dy = (event.rawY - touchY).toInt()
                    if (abs(dx) > 8 || abs(dy) > 8) moved = true
                    params.x = initialX + dx
                    params.y = initialY + dy
                    runCatching { windowManager?.updateViewLayout(container, params) }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) {
                        isExpanded = !isExpanded
                        panel.visibility = if (isExpanded) View.VISIBLE else View.GONE
                    }
                    true
                }
                else -> false
            }
        }

        container.addView(orbButton)
        container.addView(panel)
        rootContainer = container
        expandedPanel = panel

        runCatching {
            windowManager?.addView(container, params)
            _isShowing.value = true
            mainHandler.post(refreshRunnable)
        }.onFailure {
            _isShowing.value = false
            stopSelf()
        }
    }

    private fun openDashboard(triggerVoice: Boolean) {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra("from_overlay_voice", triggerVoice)
        }
        startActivity(intent)
    }

    override fun onDestroy() {
        mainHandler.removeCallbacksAndMessages(null)
        rootContainer?.let { view ->
            runCatching { windowManager?.removeView(view) }
        }
        rootContainer = null
        expandedPanel = null
        _isShowing.value = false
        super.onDestroy()
    }
}
