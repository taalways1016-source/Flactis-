package com.example.flactis.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.flactis.themes.AnimationLevel
import com.example.flactis.themes.BackgroundStyle
import com.example.ui.theme.LocalFlactisTokens
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun FlactisHolographicBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = LocalFlactisTokens.current
    val spec = tokens.themeSpec
    val animEnabled = tokens.animationLevel != AnimationLevel.MINIMAL

    val infiniteTransition = rememberInfiniteTransition(label = "bg_anim")
    val drift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (animEnabled) 18000 else 60000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bg_drift"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(spec.backgroundTop, spec.backgroundBottom)
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            when (tokens.backgroundStyle) {
                BackgroundStyle.EARTH_HORIZON -> drawEarthHorizon(spec.primary, spec.secondary, spec.tertiary, drift)
                BackgroundStyle.FLOWING_WAVE -> drawFlowingWaves(spec.primary, spec.secondary, drift)
                BackgroundStyle.VIOLET_NEBULA -> drawVioletNebula(spec.primary, spec.secondary, spec.tertiary, drift)
                BackgroundStyle.GEOMETRIC_FACETS -> drawGeometricFacets(spec.primary, spec.secondary)
                BackgroundStyle.SILVER_SILK -> drawSilverSilk(spec.primary, spec.secondary, drift)
                BackgroundStyle.CYBER_CONSTELLATION -> drawCyberNodes(spec.primary, spec.secondary, spec.tertiary, drift)
            }
        }
        content()
    }
}

private fun DrawScope.drawEarthHorizon(primary: Color, secondary: Color, tertiary: Color, drift: Float) {
    // Subtle star particles
    val stars = listOf(
        0.12f to 0.14f, 0.84f to 0.10f, 0.28f to 0.26f, 0.72f to 0.22f,
        0.45f to 0.12f, 0.91f to 0.34f, 0.08f to 0.42f, 0.62f to 0.38f,
        0.21f to 0.56f, 0.79f to 0.52f
    )
    stars.forEachIndexed { idx, (px, py) ->
        val alpha = 0.25f + 0.3f * sin((drift * 2f * PI + idx).toFloat()).let { (it + 1f) / 2f }
        drawCircle(
            color = primary.copy(alpha = alpha),
            radius = if (idx % 2 == 0) 2.2f else 1.5f,
            center = Offset(size.width * px, size.height * py)
        )
    }

    // Center ambient aura
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(secondary.copy(alpha = 0.18f), tertiary.copy(alpha = 0.08f), Color.Transparent),
            center = Offset(size.width * 0.5f, size.height * 0.45f),
            radius = size.minDimension * 0.68f
        ),
        center = Offset(size.width * 0.5f, size.height * 0.45f),
        radius = size.minDimension * 0.68f
    )

    // Glowing Earth horizon arc at bottom matching reference design
    val horizonCenter = Offset(size.width * 0.5f, size.height * 1.48f)
    val horizonRadius = size.width * 1.15f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.Transparent, primary.copy(alpha = 0.26f), secondary.copy(alpha = 0.10f), Color.Transparent),
            center = horizonCenter,
            radius = horizonRadius * 1.06f
        ),
        center = horizonCenter,
        radius = horizonRadius * 1.06f
    )
    drawCircle(
        color = primary.copy(alpha = 0.55f),
        radius = horizonRadius,
        center = horizonCenter,
        style = Stroke(width = 3.5f)
    )
}

private fun DrawScope.drawFlowingWaves(primary: Color, secondary: Color, drift: Float) {
    for (band in 0..2) {
        val path = Path()
        val baseY = size.height * (0.28f + band * 0.22f)
        path.moveTo(0f, baseY)
        val steps = 8
        for (i in 0..steps) {
            val x = (size.width / steps) * i
            val wave = sin((i * 0.9f) + drift * 3.14f + band) * (size.height * 0.055f)
            path.lineTo(x, baseY + wave.toFloat())
        }
        drawPath(
            path = path,
            brush = Brush.horizontalGradient(
                listOf(secondary.copy(alpha = 0.22f), primary.copy(alpha = 0.35f), Color.Transparent)
            ),
            style = Stroke(width = 36f - band * 8f)
        )
    }
}

private fun DrawScope.drawVioletNebula(primary: Color, secondary: Color, tertiary: Color, drift: Float) {
    val c1 = Offset(size.width * (0.35f + 0.15f * drift), size.height * 0.32f)
    val c2 = Offset(size.width * (0.68f - 0.12f * drift), size.height * 0.65f)
    drawCircle(
        brush = Brush.radialGradient(
            listOf(primary.copy(alpha = 0.32f), tertiary.copy(alpha = 0.12f), Color.Transparent),
            center = c1,
            radius = size.minDimension * 0.72f
        ),
        center = c1,
        radius = size.minDimension * 0.72f
    )
    drawCircle(
        brush = Brush.radialGradient(
            listOf(secondary.copy(alpha = 0.20f), Color.Transparent),
            center = c2,
            radius = size.minDimension * 0.55f
        ),
        center = c2,
        radius = size.minDimension * 0.55f
    )
}

private fun DrawScope.drawGeometricFacets(primary: Color, secondary: Color) {
    val gridPoints = listOf(
        Offset(0f, size.height * 0.15f),
        Offset(size.width * 0.38f, size.height * 0.24f),
        Offset(size.width * 0.82f, size.height * 0.12f),
        Offset(size.width, size.height * 0.36f),
        Offset(size.width * 0.22f, size.height * 0.62f),
        Offset(size.width * 0.68f, size.height * 0.72f),
        Offset(0f, size.height * 0.88f),
        Offset(size.width, size.height * 0.92f)
    )
    val pairs = listOf(0 to 1, 1 to 2, 2 to 3, 1 to 4, 4 to 5, 5 to 3, 4 to 6, 5 to 7)
    pairs.forEach { (a, b) ->
        drawLine(
            color = primary.copy(alpha = 0.12f),
            start = gridPoints[a],
            end = gridPoints[b],
            strokeWidth = 1.6f
        )
    }
    gridPoints.forEach { pt ->
        drawCircle(color = secondary.copy(alpha = 0.25f), radius = 3.5f, center = pt)
    }
}

private fun DrawScope.drawSilverSilk(primary: Color, secondary: Color, drift: Float) {
    val c = Offset(size.width * 0.5f, size.height * (0.35f + 0.08f * drift))
    drawCircle(
        brush = Brush.radialGradient(
            listOf(primary.copy(alpha = 0.14f), secondary.copy(alpha = 0.08f), Color.Transparent),
            center = c,
            radius = size.maxDimension * 0.6f
        ),
        center = c,
        radius = size.maxDimension * 0.6f
    )
    drawFlowingWaves(primary.copy(alpha = 0.35f), secondary.copy(alpha = 0.35f), drift)
}

private fun DrawScope.drawCyberNodes(primary: Color, secondary: Color, tertiary: Color, drift: Float) {
    val cols = 4
    val rows = 6
    val nodes = mutableListOf<Offset>()
    for (r in 0 until rows) {
        for (c in 0 until cols) {
            val x = size.width * ((c + 0.5f) / cols) + sin((r + drift * 2f).toFloat()) * 18f
            val y = size.height * ((r + 0.5f) / rows) + cos((c + drift * 2f).toFloat()) * 18f
            nodes += Offset(x, y)
        }
    }
    for (i in nodes.indices) {
        if (i + 1 < nodes.size && (i + 1) % cols != 0) {
            drawLine(primary.copy(alpha = 0.10f), nodes[i], nodes[i + 1], strokeWidth = 1.2f)
        }
        if (i + cols < nodes.size) {
            drawLine(secondary.copy(alpha = 0.10f), nodes[i], nodes[i + cols], strokeWidth = 1.2f)
        }
        drawCircle(
            color = if (i % 5 == 0) tertiary.copy(alpha = 0.35f) else primary.copy(alpha = 0.28f),
            radius = 2.5f,
            center = nodes[i]
        )
    }
}
