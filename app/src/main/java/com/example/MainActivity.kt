package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.flactis.themes.ThemeAppearanceMode
import com.example.flactis.ui.FlactisRootApp
import com.example.flactis.ui.FlactisViewModel
import com.example.ui.theme.FlactisTheme

class MainActivity : ComponentActivity() {
    private val viewModel: FlactisViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleOverlayIntent(intent)

        setContent {
            val activeSpec by viewModel.activeThemeSpec.collectAsStateWithLifecycle()
            val settings by viewModel.settingsState.collectAsStateWithLifecycle()

            val forceDark = when (settings.appearanceMode) {
                ThemeAppearanceMode.THEME_DEFAULT -> null
                ThemeAppearanceMode.FORCE_DARK -> true
                ThemeAppearanceMode.FORCE_LIGHT -> false
            }

            FlactisTheme(
                themeSpec = activeSpec,
                forceDarkOverride = forceDark,
                orbAppearance = settings.orbAppearance,
                buttonStyle = settings.buttonStyle,
                cardStyle = settings.cardStyle,
                iconStyle = settings.iconStyle,
                waveformStyle = settings.waveformStyle,
                fontChoice = settings.fontChoice,
                animationLevel = settings.animationLevel,
                backgroundOverride = settings.backgroundOverride,
                surfaceAlpha = settings.surfaceAlpha,
                glowIntensity = settings.glowIntensity,
                borderRadiusDp = settings.borderRadiusDp,
                fontScale = settings.fontScale,
                animationSpeedMultiplier = settings.animationSpeedMultiplier
            ) {
                FlactisRootApp(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleOverlayIntent(intent)
    }

    private fun handleOverlayIntent(intent: Intent?) {
        if (intent?.getBooleanExtra("from_overlay_voice", false) == true ||
            intent?.action == Intent.ACTION_VOICE_COMMAND
        ) {
            if (viewModel.hasRecordAudioPermission()) {
                viewModel.startVoiceListening()
            }
        }
    }
}
