package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.flactis.themes.AnimationLevel
import com.example.flactis.themes.BackgroundStyle
import com.example.flactis.themes.ButtonStyle
import com.example.flactis.themes.CardStyle
import com.example.flactis.themes.FlactisThemeSpec
import com.example.flactis.themes.FontChoice
import com.example.flactis.themes.IconStyle
import com.example.flactis.themes.OrbAppearance
import com.example.flactis.themes.ThemeJsonLoader
import com.example.flactis.themes.WaveformStyle

data class FlactisVisualTokens(
    val themeSpec: FlactisThemeSpec,
    val orbAppearance: OrbAppearance,
    val buttonStyle: ButtonStyle,
    val cardStyle: CardStyle,
    val iconStyle: IconStyle,
    val waveformStyle: WaveformStyle,
    val fontChoice: FontChoice,
    val animationLevel: AnimationLevel,
    val backgroundStyle: BackgroundStyle,
    val isDark: Boolean,
    val surfaceAlpha: Float = 0.80f,
    val glowIntensity: Float = 0.70f,
    val borderRadiusDp: Float = 20f,
    val fontScale: Float = 1.0f,
    val animationSpeedMultiplier: Float = 1.0f
)

val LocalFlactisTokens = staticCompositionLocalOf {
    val defaultSpec = ThemeJsonLoader.defaultThemes().first()
    FlactisVisualTokens(
        themeSpec = defaultSpec,
        orbAppearance = OrbAppearance.HOLOGRAM_RINGS,
        buttonStyle = ButtonStyle.GLASS_GLOW,
        cardStyle = CardStyle.GLASS_BLUR,
        iconStyle = IconStyle.NEON_GLOW,
        waveformStyle = WaveformStyle.DUAL_TONE_WAVE,
        fontChoice = FontChoice.SPACE_GROTESK,
        animationLevel = AnimationLevel.HIGH,
        backgroundStyle = defaultSpec.backgroundType,
        isDark = true
    )
}

@Composable
fun FlactisTheme(
    themeSpec: FlactisThemeSpec = ThemeJsonLoader.defaultThemes().first(),
    forceDarkOverride: Boolean? = null,
    orbAppearance: OrbAppearance = OrbAppearance.HOLOGRAM_RINGS,
    buttonStyle: ButtonStyle = ButtonStyle.GLASS_GLOW,
    cardStyle: CardStyle = CardStyle.GLASS_BLUR,
    iconStyle: IconStyle = IconStyle.NEON_GLOW,
    waveformStyle: WaveformStyle = WaveformStyle.DUAL_TONE_WAVE,
    fontChoice: FontChoice = FontChoice.SPACE_GROTESK,
    animationLevel: AnimationLevel = AnimationLevel.HIGH,
    backgroundOverride: BackgroundStyle? = null,
    surfaceAlpha: Float = 0.80f,
    glowIntensity: Float = 0.70f,
    borderRadiusDp: Float = 20f,
    fontScale: Float = 1.0f,
    animationSpeedMultiplier: Float = 1.0f,
    content: @Composable () -> Unit
) {
    val effectiveDark = forceDarkOverride ?: themeSpec.isDark
    val effectiveSpec = if (effectiveDark == themeSpec.isDark) {
        themeSpec
    } else if (effectiveDark) {
        themeSpec.copy(
            isDark = true,
            backgroundTop = Color(0xFF050E1E),
            backgroundBottom = Color(0xFF091833),
            surface = Color(0xFF0C2144),
            surfaceVariant = Color(0xFF123061),
            onBackground = Color.White,
            onSurface = Color(0xFFC9D5E5)
        )
    } else {
        themeSpec.copy(
            isDark = false,
            backgroundTop = Color(0xFFEDF4FF),
            backgroundBottom = Color(0xFFFFFFFF),
            surface = Color(0xFFFFFFFF),
            surfaceVariant = Color(0xFFDCE8FA),
            onBackground = Color(0xFF07111F),
            onSurface = Color(0xFF2A3E5C)
        )
    }

    val colorScheme = if (effectiveDark) {
        darkColorScheme(
            primary = effectiveSpec.primary,
            onPrimary = Color(0xFF04101E),
            secondary = effectiveSpec.secondary,
            onSecondary = Color.White,
            tertiary = effectiveSpec.tertiary,
            onTertiary = Color.White,
            background = effectiveSpec.backgroundTop,
            onBackground = effectiveSpec.onBackground,
            surface = effectiveSpec.surface,
            onSurface = effectiveSpec.onSurface,
            surfaceVariant = effectiveSpec.surfaceVariant,
            onSurfaceVariant = effectiveSpec.onSurface.copy(alpha = 0.85f),
            outline = effectiveSpec.borderGlow.copy(alpha = (0.25f + glowIntensity * 0.45f).coerceIn(0.15f, 0.9f)),
            error = ErrorRed,
            onError = Color.White
        )
    } else {
        lightColorScheme(
            primary = effectiveSpec.primary,
            onPrimary = Color.White,
            secondary = effectiveSpec.secondary,
            onSecondary = Color.White,
            tertiary = effectiveSpec.tertiary,
            onTertiary = Color.White,
            background = effectiveSpec.backgroundTop,
            onBackground = effectiveSpec.onBackground,
            surface = effectiveSpec.surface,
            onSurface = effectiveSpec.onSurface,
            surfaceVariant = effectiveSpec.surfaceVariant,
            onSurfaceVariant = effectiveSpec.onSurface.copy(alpha = 0.85f),
            outline = effectiveSpec.borderGlow.copy(alpha = (0.20f + glowIntensity * 0.35f).coerceIn(0.15f, 0.8f)),
            error = ErrorRed,
            onError = Color.White
        )
    }

    val bodyFamily = when (fontChoice) {
        FontChoice.SPACE_GROTESK -> SpaceGroteskFontFamily
        FontChoice.ORBITRON_TECH -> OrbitronFontFamily
        FontChoice.JETBRAINS_MONO -> JetBrainsMonoFontFamily
        FontChoice.SYSTEM_CLEAN -> FontFamily.SansSerif
    }
    val headingFamily = when (fontChoice) {
        FontChoice.SYSTEM_CLEAN -> FontFamily.SansSerif
        FontChoice.JETBRAINS_MONO -> JetBrainsMonoFontFamily
        else -> OrbitronFontFamily
    }
    val scale = fontScale.coerceIn(0.85f, 1.3f)
    val scaledTypography = Typography(
        displayLarge = Typography.displayLarge.copy(fontFamily = headingFamily, fontSize = (32f * scale).sp),
        headlineMedium = Typography.headlineMedium.copy(fontFamily = headingFamily, fontSize = (24f * scale).sp),
        titleLarge = Typography.titleLarge.copy(fontFamily = headingFamily, fontSize = (18f * scale).sp),
        titleMedium = Typography.titleMedium.copy(fontFamily = bodyFamily, fontSize = (16f * scale).sp),
        bodyLarge = Typography.bodyLarge.copy(fontFamily = bodyFamily, fontSize = (15f * scale).sp),
        bodyMedium = Typography.bodyMedium.copy(fontFamily = bodyFamily, fontSize = (14f * scale).sp),
        labelLarge = Typography.labelLarge.copy(fontFamily = bodyFamily, fontSize = (14f * scale).sp),
        labelSmall = Typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontSize = (11f * scale).sp)
    )

    val rad = borderRadiusDp.coerceIn(6f, 32f)
    val dynamicShapes = Shapes(
        small = RoundedCornerShape((rad * 0.6f).dp),
        medium = RoundedCornerShape(rad.dp),
        large = RoundedCornerShape((rad * 1.2f).dp),
        extraLarge = RoundedCornerShape((rad * 1.5f).dp)
    )

    val tokens = FlactisVisualTokens(
        themeSpec = effectiveSpec,
        orbAppearance = orbAppearance,
        buttonStyle = buttonStyle,
        cardStyle = cardStyle,
        iconStyle = iconStyle,
        waveformStyle = waveformStyle,
        fontChoice = fontChoice,
        animationLevel = animationLevel,
        backgroundStyle = backgroundOverride ?: effectiveSpec.backgroundType,
        isDark = effectiveDark,
        surfaceAlpha = surfaceAlpha.coerceIn(0.35f, 0.98f),
        glowIntensity = glowIntensity.coerceIn(0f, 1f),
        borderRadiusDp = rad,
        fontScale = scale,
        animationSpeedMultiplier = animationSpeedMultiplier.coerceIn(0.5f, 2.0f)
    )

    CompositionLocalProvider(LocalFlactisTokens provides tokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = scaledTypography,
            shapes = dynamicShapes,
            content = content
        )
    }
}
