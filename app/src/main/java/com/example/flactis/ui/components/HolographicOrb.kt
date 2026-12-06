package com.example.flactis.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.flactis.themes.AnimationLevel
import com.example.flactis.themes.OrbAppearance
import com.example.flactis.ui.OrbVisualState
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.LocalFlactisTokens
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun HolographicOrb(
    orbState: OrbVisualState,
    audioLevel: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 210.dp
) {
    val tokens = LocalFlactisTokens.current
    val spec = tokens.themeSpec
    val levelFactor = when (tokens.animationLevel) {
        AnimationLevel.HIGH -> 1f
        AnimationLevel.BALANCED -> 1.4f
        AnimationLevel.MINIMAL -> 3.5f
    }
    val animSpeedMultiplier = (levelFactor / tokens.animationSpeedMultiplier.coerceIn(0.5f, 2.0f))

    val infiniteTransition = rememberInfiniteTransition(label = "orb_transition")
    val rotationAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = (when (orbState) {
                    OrbVisualState.PROCESSING, OrbVisualState.EXECUTING -> 2200
                    OrbVisualState.LISTENING, OrbVisualState.WAKE_UP -> 4000
                    OrbVisualState.SLEEP -> 14000
                    else -> 7500
                } * animSpeedMultiplier).toInt(),
                easing = LinearEasing
            )
        ),
        label = "orb_rotation"
    )

    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = (when (orbState) {
                    OrbVisualState.LISTENING, OrbVisualState.SPEAKING -> 750
                    OrbVisualState.WAKE_UP -> 550
                    OrbVisualState.ERROR -> 450
                    else -> 2200
                } * animSpeedMultiplier).toInt(),
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_pulse"
    )

    val reactiveBoost by animateFloatAsState(
        targetValue = if (orbState == OrbVisualState.LISTENING) audioLevel * 0.18f else 0f,
        animationSpec = tween(120),
        label = "audio_boost"
    )

    val activePrimary = when (orbState) {
        OrbVisualState.ERROR -> ErrorRed
        OrbVisualState.LOCKED -> spec.secondary.copy(alpha = 0.7f)
        OrbVisualState.SLEEP -> spec.onSurface.copy(alpha = 0.45f)
        OrbVisualState.SPEAKING -> spec.tertiary
        else -> spec.primary
    }
    val activeSecondary = when (orbState) {
        OrbVisualState.ERROR -> ErrorRed.copy(alpha = 0.6f)
        OrbVisualState.SPEAKING -> spec.primary
        else -> spec.secondary
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .testTag("central_orb")
            .semantics { contentDescription = "FLACTIS Assistant Orb, state ${orbState.label}" }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = activePrimary),
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val baseR = (this.size.minDimension / 2f) * 0.56f * (pulse + reactiveBoost)

            // Outer ambient halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        activePrimary.copy(alpha = if (orbState == OrbVisualState.SLEEP) 0.12f else 0.40f),
                        activeSecondary.copy(alpha = 0.18f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = this.size.minDimension / 2f
                ),
                center = center,
                radius = this.size.minDimension / 2f
            )

            // Appearance-specific orbital geometry
            when (tokens.orbAppearance) {
                OrbAppearance.HOLOGRAM_RINGS -> {
                    // Tilted orbital ellipses matching Image 2
                    for (ringIdx in 0..2) {
                        val tilt = when (ringIdx) {
                            0 -> -22f + rotationAngle * 0.2f
                            1 -> 26f - rotationAngle * 0.35f
                            else -> 88f + rotationAngle * 0.5f
                        }
                        rotate(degrees = tilt, pivot = center) {
                            val rx = baseR * (1.42f + ringIdx * 0.10f)
                            val ry = baseR * (0.48f + ringIdx * 0.08f)
                            drawOval(
                                brush = Brush.linearGradient(
                                    listOf(activePrimary, activeSecondary, spec.tertiary)
                                ),
                                topLeft = Offset(center.x - rx, center.y - ry),
                                size = Size(rx * 2f, ry * 2f),
                                style = Stroke(width = if (orbState == OrbVisualState.PROCESSING) 4.2f else 2.8f)
                            )
                        }
                    }
                }
                OrbAppearance.NEBULA_CORE -> {
                    rotate(degrees = rotationAngle, pivot = center) {
                        for (i in 0 until 6) {
                            val angleRad = (i * 60f) * (PI / 180.0)
                            val px = center.x + cos(angleRad).toFloat() * baseR * 1.1f
                            val py = center.y + sin(angleRad).toFloat() * baseR * 1.1f
                            drawCircle(
                                brush = Brush.radialGradient(
                                    listOf(activePrimary.copy(alpha = 0.45f), Color.Transparent),
                                    center = Offset(px, py),
                                    radius = baseR * 0.7f
                                ),
                                center = Offset(px, py),
                                radius = baseR * 0.7f
                            )
                        }
                    }
                }
                OrbAppearance.PULSE_WAVE -> {
                    for (r in 1..3) {
                        val ringRadius = baseR * (1.05f + r * 0.22f)
                        drawCircle(
                            color = activePrimary.copy(alpha = 0.55f / r),
                            radius = ringRadius,
                            center = center,
                            style = Stroke(width = 3f)
                        )
                    }
                }
                OrbAppearance.CYBER_GRID -> {
                    rotate(degrees = rotationAngle * 0.6f, pivot = center) {
                        drawArc(
                            color = activePrimary,
                            startAngle = 0f,
                            sweepAngle = 110f,
                            useCenter = false,
                            topLeft = Offset(center.x - baseR * 1.38f, center.y - baseR * 1.38f),
                            size = Size(baseR * 2.76f, baseR * 2.76f),
                            style = Stroke(width = 4f, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = activeSecondary,
                            startAngle = 180f,
                            sweepAngle = 110f,
                            useCenter = false,
                            topLeft = Offset(center.x - baseR * 1.38f, center.y - baseR * 1.38f),
                            size = Size(baseR * 2.76f, baseR * 2.76f),
                            style = Stroke(width = 4f, cap = StrokeCap.Round)
                        )
                    }
                }
            }

            // Wake-up / Executing starburst rays
            if (orbState == OrbVisualState.EXECUTING || orbState == OrbVisualState.WAKE_UP) {
                val rays = 12
                for (i in 0 until rays) {
                    val ang = ((i * (360f / rays)) + rotationAngle) * (PI / 180.0)
                    val start = Offset(
                        center.x + cos(ang).toFloat() * baseR * 0.85f,
                        center.y + sin(ang).toFloat() * baseR * 0.85f
                    )
                    val end = Offset(
                        center.x + cos(ang).toFloat() * baseR * 1.55f,
                        center.y + sin(ang).toFloat() * baseR * 1.55f
                    )
                    drawLine(
                        color = activePrimary.copy(alpha = 0.65f),
                        start = start,
                        end = end,
                        strokeWidth = 2.6f,
                        cap = StrokeCap.Round
                    )
                }
            }

            // Inner glowing energy sphere
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (orbState == OrbVisualState.SLEEP) 0.25f else 0.92f),
                        activePrimary.copy(alpha = 0.85f),
                        activeSecondary.copy(alpha = 0.55f),
                        spec.backgroundTop.copy(alpha = 0.85f)
                    ),
                    center = Offset(center.x - baseR * 0.22f, center.y - baseR * 0.22f),
                    radius = baseR * 1.15f
                ),
                center = center,
                radius = baseR * 0.86f
            )

            // Crisp specular rim
            drawCircle(
                color = activePrimary.copy(alpha = 0.85f),
                radius = baseR * 0.88f,
                center = center,
                style = Stroke(width = 2.5f)
            )

            // Speaking / Voice activity waveform inside orb
            if (orbState == OrbVisualState.SPEAKING || orbState == OrbVisualState.LISTENING) {
                val barCount = 9
                val span = baseR * 1.1f
                val step = span / (barCount - 1)
                for (i in 0 until barCount) {
                    val x = center.x - span / 2f + i * step
                    val phase = sin((rotationAngle * 0.08f + i * 0.9f)).let { (it + 1f) / 2f }
                    val amp = if (orbState == OrbVisualState.LISTENING) {
                        (0.25f + audioLevel * 0.75f) * phase
                    } else {
                        0.3f + 0.65f * phase
                    }
                    val halfH = baseR * 0.42f * amp
                    drawLine(
                        color = Color.White.copy(alpha = 0.92f),
                        start = Offset(x, center.y - halfH),
                        end = Offset(x, center.y + halfH),
                        strokeWidth = 4f,
                        cap = StrokeCap.Round
                    )
                }
            }

            // Orbiting energy particles
            if (tokens.animationLevel != AnimationLevel.MINIMAL && orbState != OrbVisualState.SLEEP) {
                for (p in 0..4) {
                    val pAng = (rotationAngle + p * 72f) * (PI / 180.0)
                    val px = center.x + cos(pAng).toFloat() * baseR * 1.48f
                    val py = center.y + sin(pAng).toFloat() * baseR * 1.12f
                    drawCircle(
                        color = if (p % 2 == 0) activePrimary else spec.tertiary,
                        radius = 3.5f,
                        center = Offset(px, py)
                    )
                }
            }
        }

        // Icon overlay for Error / Locked states
        when (orbState) {
            OrbVisualState.ERROR -> Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = "Error state",
                tint = Color.White,
                modifier = Modifier.size(44.dp)
            )
            OrbVisualState.LOCKED -> Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = "Locked state",
                tint = Color.White,
                modifier = Modifier.size(40.dp)
            )
            else -> Unit
        }
    }
}

@Composable
fun VoiceActivityWaveform(
    isActive: Boolean,
    audioLevel: Float,
    modifier: Modifier = Modifier
) {
    val tokens = LocalFlactisTokens.current
    val spec = tokens.themeSpec
    val infiniteTransition = rememberInfiniteTransition(label = "wave")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing)),
        label = "wave_phase"
    )

    Canvas(modifier = modifier) {
        val bars = 18
        val step = size.width / bars
        val midY = size.height / 2f
        for (i in 0 until bars) {
            val x = step * i + step / 2f
            val wave = sin(phase + i * 0.55f).let { (it + 1f) / 2f }
            val factor = if (isActive) (0.28f + 0.72f * maxOf(audioLevel, wave * 0.7f)) else 0.14f
            val halfH = (size.height * 0.44f) * factor
            drawLine(
                color = if (isActive) spec.primary else spec.onSurface.copy(alpha = 0.45f),
                start = Offset(x, midY - halfH),
                end = Offset(x, midY + halfH),
                strokeWidth = 3.2f,
                cap = StrokeCap.Round
            )
        }
    }
}
