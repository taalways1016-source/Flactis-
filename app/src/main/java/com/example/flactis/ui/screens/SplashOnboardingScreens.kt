package com.example.flactis.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.flactis.accessibility.FlactisAccessibilityService
import com.example.flactis.commands.PersonalityMode
import com.example.flactis.core.FlactisLanguage
import com.example.flactis.floating.FlactisOverlayService
import com.example.flactis.notifications.FlactisNotificationListenerService
import com.example.flactis.ui.FlactisViewModel
import com.example.flactis.ui.OrbVisualState
import com.example.flactis.ui.components.FlactisActionButton
import com.example.flactis.ui.components.FlactisBrandLogo
import com.example.flactis.ui.components.GlassCard
import com.example.flactis.ui.components.HolographicOrb
import com.example.flactis.ui.components.SectionHeader
import com.example.ui.theme.LocalFlactisTokens
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber

@Composable
fun SplashScreen(onContinue: () -> Unit) {
    val spec = LocalFlactisTokens.current.themeSpec
    val anim = rememberInfiniteTransition(label = "splash")
    val pulse by anim.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "splash_pulse"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        BoxScaleWrapper(pulse) {
            HolographicOrb(
                orbState = OrbVisualState.WAKE_UP,
                audioLevel = 0.4f,
                onClick = onContinue,
                size = 170.dp
            )
        }
        Spacer(Modifier.height(20.dp))
        FlactisBrandLogo(compact = false)
        Spacer(Modifier.height(10.dp))
        Text(
            text = "Fully Local Automated Command & Task Intelligence System",
            style = MaterialTheme.typography.bodyMedium,
            color = spec.onSurface,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun BoxScaleWrapper(scale: Float, content: @Composable () -> Unit) {
    androidx.compose.foundation.layout.Box(modifier = Modifier.scale(scale)) { content() }
}

@Composable
fun OnboardingFlowScreen(viewModel: FlactisViewModel) {
    val context = LocalContext.current
    val spec = LocalFlactisTokens.current.themeSpec
    val settings by viewModel.settingsState.collectAsStateWithLifecycle()
    val isAccessibilityOn by viewModel.isAccessibilityConnected.collectAsStateWithLifecycle()

    var step by remember { mutableIntStateOf(0) }

    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    val contactsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        viewModel.refreshContactsAndCalls()
    }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Step ${step + 1} of 3",
                    style = MaterialTheme.typography.labelLarge,
                    color = spec.primary
                )
                TextButton(onClick = { viewModel.completeOnboarding() }) {
                    Text("Skip Setup", color = spec.onSurface)
                }
            }

            when (step) {
                0 -> {
                    FlactisBrandLogo(modifier = Modifier.fillMaxWidth())
                    GlassCard {
                        SectionHeader(
                            title = "Welcome to FLACTIS",
                            subtitle = "Private, futuristic voice control for your Android phone"
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "• Wake phrases: \"Hey Flactis\" and \"Hi Flactis\"\n" +
                                "• Real phone control: Apps, Calls, SMS/WhatsApp, Torch, Music, Reminders, Browser & Accessibility\n" +
                                "• Supports English and Urdu (اردو) script natively — zero AI chatbot or mandatory cloud keys\n" +
                                "• 8 futuristic themes + Bar Awakening interface",
                            style = MaterialTheme.typography.bodyMedium,
                            color = spec.onSurface
                        )
                    }
                }
                1 -> {
                    GlassCard {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Translate, contentDescription = null, tint = spec.primary)
                            Text("Select Speech Language", style = MaterialTheme.typography.titleLarge)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Urdu always outputs in proper Urdu script (اردو), never Hindi/Devanagari.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = spec.onSurface
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FlactisLanguage.entries.forEach { lang ->
                                FilterChip(
                                    selected = settings.language == lang,
                                    onClick = { viewModel.setLanguage(lang) },
                                    label = { Text(lang.label) }
                                )
                            }
                        }
                    }

                    GlassCard {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Psychology, contentDescription = null, tint = spec.primary)
                            Text("Assistant Personality Style", style = MaterialTheme.typography.titleLarge)
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PersonalityMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = settings.personalityMode == mode,
                                    onClick = { viewModel.setPersonalityMode(mode) },
                                    label = { Text(mode.label) }
                                )
                            }
                        }
                    }
                }
                else -> {
                    GlassCard {
                        SectionHeader(
                            title = "Permissions Setup",
                            subtitle = "Grant only the permissions you want FLACTIS to automate"
                        )
                        Spacer(Modifier.height(10.dp))
                        OnboardingPermRow("Microphone (Voice Commands)", Icons.Rounded.Mic, viewModel.hasRecordAudioPermission()) {
                            micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                        OnboardingPermRow("Contacts & Calling", Icons.Rounded.Mic, viewModel.callsManager.hasContactsPermission()) {
                            contactsLauncher.launch(Manifest.permission.READ_CONTACTS)
                        }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            OnboardingPermRow("Notifications Post", Icons.Rounded.NotificationsActive, true) {
                                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        }
                        OnboardingPermRow("Floating Assistant Overlay", Icons.Rounded.Layers, FlactisOverlayService.canDrawOverlays(context)) {
                            FlactisOverlayService.openOverlayPermissionSettings(context)
                        }
                        OnboardingPermRow("Accessibility Automation", Icons.Rounded.AccessibilityNew, isAccessibilityOn) {
                            FlactisAccessibilityService.openAccessibilitySettings(context)
                        }
                        OnboardingPermRow("Notification Reader Access", Icons.Rounded.NotificationsActive, FlactisNotificationListenerService.isPermissionGranted(context)) {
                            FlactisNotificationListenerService.openNotificationListenerSettings(context)
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (step > 0) {
                FlactisActionButton(
                    text = "Back",
                    onClick = { step -= 1 },
                    modifier = Modifier.weight(1f)
                )
            }
            FlactisActionButton(
                text = if (step < 2) "Next" else "Launch FLACTIS",
                onClick = {
                    if (step < 2) step += 1 else viewModel.completeOnboarding()
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("onboarding_next_button")
            )
        }
    }
}

@Composable
private fun OnboardingPermRow(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    granted: Boolean,
    onAction: () -> Unit
) {
    val spec = LocalFlactisTokens.current.themeSpec
    Surface(
        onClick = onAction,
        shape = RoundedCornerShape(14.dp),
        color = spec.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, if (granted) SuccessGreen.copy(alpha = 0.5f) else spec.borderGlow.copy(alpha = 0.25f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(icon, contentDescription = null, tint = spec.primary, modifier = Modifier.size(20.dp))
                Text(title, style = MaterialTheme.typography.bodyMedium)
            }
            Icon(
                imageVector = if (granted) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                contentDescription = if (granted) "Granted" else "Configure",
                tint = if (granted) SuccessGreen else WarningAmber,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
