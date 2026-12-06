package com.example.flactis.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.flactis.themes.ButtonStyle
import com.example.flactis.themes.CardStyle
import com.example.ui.theme.LocalFlactisTokens
import com.example.ui.theme.OrbitronFontFamily

@Composable
fun FlactisBrandLogo(
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val tokens = LocalFlactisTokens.current
    val spec = tokens.themeSpec

    if (compact) {
        Row(
            modifier = modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.flactis_f_icon_1796516999268),
                contentDescription = "FLACTIS Logo",
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .border(1.5.dp, spec.primary.copy(alpha = (0.4f + tokens.glowIntensity * 0.5f).coerceIn(0.2f, 1f)), CircleShape),
                contentScale = ContentScale.Crop
            )
            Text(
                text = "FLACTIS",
                fontFamily = OrbitronFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                letterSpacing = 2.5.sp,
                color = spec.onBackground
            )
        }
    } else {
        Column(
            modifier = modifier,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .clip(CircleShape)
                    .border(
                        width = 2.dp,
                        brush = Brush.linearGradient(listOf(spec.primary, spec.secondary, spec.tertiary)),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.flactis_f_icon_1796516999268),
                    contentDescription = "FLACTIS F Emblem",
                    modifier = Modifier.size(74.dp),
                    contentScale = ContentScale.Crop
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "FLACTIS",
                fontFamily = OrbitronFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 28.sp,
                letterSpacing = 4.sp,
                color = spec.onBackground
            )
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = spec.onBackground.copy(alpha = 0.9f))) {
                        append("Your Voice. ")
                    }
                    withStyle(SpanStyle(color = spec.primary, fontWeight = FontWeight.SemiBold)) {
                        append("Your Phone. Your Rules.")
                    }
                },
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp? = null,
    borderColor: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val tokens = LocalFlactisTokens.current
    val spec = tokens.themeSpec
    val effectiveRadius = cornerRadius ?: tokens.borderRadiusDp.dp
    val shape = RoundedCornerShape(effectiveRadius)

    val glowAlpha = if (tokens.isDark) {
        (0.18f + tokens.glowIntensity * 0.45f).coerceIn(0.12f, 0.85f)
    } else {
        (0.15f + tokens.glowIntensity * 0.3f).coerceIn(0.12f, 0.65f)
    }
    val effectiveBorder = borderColor ?: spec.borderGlow.copy(alpha = glowAlpha)
    val baseAlpha = tokens.surfaceAlpha.coerceIn(0.35f, 0.98f)

    val bgBrush = when (tokens.cardStyle) {
        CardStyle.GLASS_BLUR -> Brush.linearGradient(
            colors = listOf(
                spec.surface.copy(alpha = baseAlpha),
                spec.surfaceVariant.copy(alpha = (baseAlpha * 0.78f).coerceIn(0.3f, 0.95f))
            )
        )
        CardStyle.NEON_BORDER -> Brush.linearGradient(
            colors = listOf(
                spec.backgroundTop.copy(alpha = (baseAlpha * 0.88f).coerceIn(0.35f, 0.95f)),
                spec.surface.copy(alpha = (baseAlpha * 0.72f).coerceIn(0.3f, 0.92f))
            )
        )
        CardStyle.FLAT_DARK -> Brush.linearGradient(
            colors = listOf(
                spec.surface.copy(alpha = 0.95f),
                spec.surface.copy(alpha = 0.95f)
            )
        )
    }

    val borderWidth = if (tokens.cardStyle == CardStyle.NEON_BORDER) 1.5.dp else 1.dp
    val clickMod = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier

    Surface(
        modifier = modifier
            .clip(shape)
            .background(bgBrush, shape)
            .border(borderWidth, effectiveBorder, shape)
            .then(clickMod),
        color = Color.Transparent,
        shape = shape
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content
        )
    }
}

@Composable
fun FlactisActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true
) {
    val tokens = LocalFlactisTokens.current
    val spec = tokens.themeSpec
    val btnRadius = (tokens.borderRadiusDp * 0.8f).coerceIn(8f, 28f).dp
    when (tokens.buttonStyle) {
        ButtonStyle.GLASS_GLOW -> {
            OutlinedButton(
                onClick = onClick,
                enabled = enabled,
                modifier = modifier,
                shape = RoundedCornerShape(btnRadius),
                border = BorderStroke(
                    (1.0f + tokens.glowIntensity * 0.6f).dp,
                    Brush.horizontalGradient(listOf(spec.primary, spec.secondary))
                ),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = spec.surface.copy(alpha = tokens.surfaceAlpha.coerceIn(0.4f, 0.92f)),
                    contentColor = spec.onBackground
                ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
            ) {
                if (icon != null) {
                    Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = spec.primary)
                    Spacer(Modifier.width(8.dp))
                }
                Text(text, style = MaterialTheme.typography.labelLarge)
            }
        }
        ButtonStyle.NEON_OUTLINE -> {
            OutlinedButton(
                onClick = onClick,
                enabled = enabled,
                modifier = modifier,
                shape = RoundedCornerShape(btnRadius),
                border = BorderStroke((1.4f + tokens.glowIntensity * 0.8f).dp, spec.primary),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = Color.Transparent,
                    contentColor = spec.primary
                ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
            ) {
                if (icon != null) {
                    Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                }
                Text(text, style = MaterialTheme.typography.labelLarge)
            }
        }
        ButtonStyle.SOLID_PILL -> {
            Button(
                onClick = onClick,
                enabled = enabled,
                modifier = modifier,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = spec.primary,
                    contentColor = if (tokens.isDark) Color(0xFF06111F) else Color.White
                ),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp)
            ) {
                if (icon != null) {
                    Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                }
                Text(text, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
