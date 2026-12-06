package com.example.flactis.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.flactis.ui.OrbVisualState
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.LocalFlactisTokens
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Glowing "Bar Awakening" capsule inspired by the FLACTIS Bar interface:
 * Supports Activation Bar ("Get Flactis |"), Listening waveform, Processing particles,
 * Responding energy wave, Speaking dual-tone wave, and Error retry pill states.
 */
@Composable
fun FlactisActivationBar(
    orbState: OrbVisualState,
    audioLevel: Float,
    statusText: String,
    onMicClick: () -> Unit,
    onStopClick: () -> Unit,
    onRetryClick: () -> Unit,
    onConfirmDoneClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val tokens = LocalFlactisTokens.current
    val spec = tokens.themeSpec
    val anim = rememberInfiniteTransition(label = "activation_bar")
    val phase by anim.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            tween((1400 / tokens.animationSpeedMultiplier.coerceIn(0.5f, 2f)).toInt(), easing = LinearEasing)
        ),
        label = "bar_phase"
    )
    val cursorAlpha by anim.animateFloat(
        initialValue = 0.15f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(650), repeatMode = RepeatMode.Reverse),
        label = "cursor"
    )

    val borderBrush = when (orbState) {
        OrbVisualState.ERROR -> Brush.horizontalGradient(listOf(spec.primary, ErrorRed))
        OrbVisualState.SPEAKING -> Brush.horizontalGradient(listOf(spec.primary, spec.tertiary))
        else -> Brush.horizontalGradient(listOf(spec.primary, spec.secondary, spec.tertiary))
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(
                Brush.horizontalGradient(
                    listOf(
                        spec.backgroundTop.copy(alpha = 0.92f),
                        spec.surface.copy(alpha = tokens.surfaceAlpha.coerceIn(0.55f, 0.95f)),
                        spec.backgroundTop.copy(alpha = 0.92f)
                    )
                ),
                CircleShape
            )
            .border((1.4f + tokens.glowIntensity * 0.8f).dp, borderBrush, CircleShape)
            .clickable {
                when (orbState) {
                    OrbVisualState.LISTENING, OrbVisualState.SPEAKING -> onStopClick()
                    OrbVisualState.ERROR -> onRetryClick()
                    else -> onMicClick()
                }
            }
            .padding(horizontal = 8.dp, vertical = 7.dp)
            .testTag("flactis_activation_bar")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left glowing FLACTIS F emblem orb
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .border(
                        width = 1.8.dp,
                        brush = Brush.sweepGradient(listOf(spec.primary, spec.tertiary, spec.secondary, spec.primary)),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.flactis_f_icon_1796516999268),
                    contentDescription = "FLACTIS Bar Emblem",
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
            }

            Spacer(Modifier.width(10.dp))

            // Middle state-specific label & holographic visualization
            AnimatedContent(
                targetState = orbState,
                modifier = Modifier.weight(1f),
                label = "bar_middle"
            ) { state ->
                when (state) {
                    OrbVisualState.IDLE, OrbVisualState.LOCKED, OrbVisualState.SLEEP -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = buildAnnotatedString {
                                    withStyle(SpanStyle(color = spec.onSurface)) { append("Get ") }
                                    withStyle(SpanStyle(color = spec.onBackground, fontWeight = FontWeight.Bold)) {
                                        append("Flactis")
                                    }
                                    withStyle(
                                        SpanStyle(
                                            color = spec.primary.copy(alpha = cursorAlpha),
                                            fontWeight = FontWeight.Bold
                                        )
                                    ) {
                                        append(" |")
                                    }
                                },
                                fontSize = 18.sp
                            )
                        }
                    }

                    OrbVisualState.LISTENING, OrbVisualState.WAKE_UP -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Listening...",
                                style = MaterialTheme.typography.bodyLarge,
                                color = spec.onBackground,
                                maxLines = 1
                            )
                            Canvas(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(26.dp)
                            ) {
                                val bars = 19
                                val step = size.width / bars
                                val mid = size.height / 2f
                                for (i in 0 until bars) {
                                    val x = step * i + step / 2f
                                    val envelope = 1f - kotlin.math.abs((i - bars / 2f) / (bars / 2f)) * 0.55f
                                    val w = sin(phase * 1.4f + i * 0.55f).let { (it + 1f) / 2f }
                                    val amp = (0.28f + 0.72f * maxOf(audioLevel, w * 0.75f)) * envelope
                                    val half = (size.height * 0.45f) * amp
                                    drawLine(
                                        color = spec.primary,
                                        start = Offset(x, mid - half),
                                        end = Offset(x, mid + half),
                                        strokeWidth = 3.2f,
                                        cap = StrokeCap.Round
                                    )
                                }
                            }
                        }
                    }

                    OrbVisualState.PROCESSING, OrbVisualState.EXECUTING -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = if (state == OrbVisualState.EXECUTING) "Here's what I found..." else "Processing...",
                                style = MaterialTheme.typography.bodyLarge,
                                color = spec.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Canvas(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(26.dp)
                            ) {
                                if (state == OrbVisualState.PROCESSING) {
                                    for (i in 0 until 14) {
                                        val px = ((i + 0.5f) / 14f) * size.width
                                        val py = size.height * (0.5f + 0.32f * sin(phase + i * 0.9f))
                                        drawCircle(
                                            color = if (i % 2 == 0) spec.primary else spec.tertiary,
                                            radius = (2f + (i % 3) * 1.1f),
                                            center = Offset(px, py)
                                        )
                                    }
                                } else {
                                    val path = Path().apply {
                                        moveTo(0f, size.height * 0.6f)
                                        cubicTo(
                                            size.width * 0.3f, size.height * 0.1f,
                                            size.width * 0.65f, size.height * 0.9f,
                                            size.width, size.height * 0.35f
                                        )
                                    }
                                    drawPath(
                                        path = path,
                                        brush = Brush.horizontalGradient(listOf(spec.primary, spec.secondary, spec.tertiary)),
                                        style = Stroke(width = 3.5f, cap = StrokeCap.Round)
                                    )
                                }
                            }
                        }
                    }

                    OrbVisualState.SPEAKING -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Speaking...",
                                style = MaterialTheme.typography.bodyLarge,
                                color = spec.onBackground,
                                maxLines = 1
                            )
                            Canvas(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(26.dp)
                            ) {
                                val bars = 20
                                val step = size.width / bars
                                val mid = size.height / 2f
                                for (i in 0 until bars) {
                                    val x = step * i + step / 2f
                                    val w = sin(phase * 1.8f + i * 0.5f).let { (it + 1f) / 2f }
                                    val half = (size.height * 0.45f) * (0.25f + 0.75f * w)
                                    val color = if (i < bars / 2) spec.primary else spec.tertiary
                                    drawLine(
                                        color = color,
                                        start = Offset(x, mid - half),
                                        end = Offset(x, mid + half),
                                        strokeWidth = 3.2f,
                                        cap = StrokeCap.Round
                                    )
                                }
                            }
                        }
                    }

                    OrbVisualState.ERROR -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = "Error",
                                tint = ErrorRed,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = statusText.ifBlank { "Sorry, I didn't catch that." },
                                style = MaterialTheme.typography.bodyMedium,
                                color = spec.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.width(8.dp))

            // Right circular state control button
            val rightBorder = if (orbState == OrbVisualState.ERROR) ErrorRed else spec.primary
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(
                        if (orbState == OrbVisualState.ERROR) ErrorRed.copy(alpha = 0.16f)
                        else spec.primary.copy(alpha = 0.14f)
                    )
                    .border(1.4.dp, rightBorder.copy(alpha = 0.85f), CircleShape)
                    .clickable {
                        when (orbState) {
                            OrbVisualState.LISTENING, OrbVisualState.SPEAKING -> onStopClick()
                            OrbVisualState.ERROR -> onRetryClick()
                            OrbVisualState.EXECUTING -> onConfirmDoneClick()
                            else -> onMicClick()
                        }
                    }
                    .testTag("activation_bar_action_button"),
                contentAlignment = Alignment.Center
            ) {
                when (orbState) {
                    OrbVisualState.LISTENING, OrbVisualState.SPEAKING -> Icon(
                        imageVector = Icons.Rounded.Stop,
                        contentDescription = "Stop",
                        tint = spec.onBackground,
                        modifier = Modifier.size(20.dp)
                    )
                    OrbVisualState.PROCESSING -> {
                        Canvas(modifier = Modifier.size(22.dp)) {
                            val dots = 10
                            val radius = size.minDimension * 0.36f
                            for (i in 0 until dots) {
                                val ang = (i * (360f / dots) * PI / 180.0) + phase
                                val alpha = 0.25f + 0.75f * ((i + 1f) / dots)
                                drawCircle(
                                    color = spec.primary.copy(alpha = alpha),
                                    radius = 2.4f,
                                    center = Offset(
                                        size.width / 2f + cos(ang).toFloat() * radius,
                                        size.height / 2f + sin(ang).toFloat() * radius
                                    )
                                )
                            }
                        }
                    }
                    OrbVisualState.EXECUTING -> Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Done",
                        tint = spec.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    OrbVisualState.ERROR -> Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Retry",
                        tint = ErrorRed,
                        modifier = Modifier.size(20.dp)
                    )
                    else -> Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = "Speak",
                        tint = spec.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
