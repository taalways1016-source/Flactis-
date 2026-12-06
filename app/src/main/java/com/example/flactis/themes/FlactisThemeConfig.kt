package com.example.flactis.themes

import android.content.Context
import androidx.compose.ui.graphics.Color
import org.json.JSONArray
import org.json.JSONObject

enum class OrbAppearance(val label: String) {
    HOLOGRAM_RINGS("Hologram Rings"),
    NEBULA_CORE("Nebula Core"),
    PULSE_WAVE("Pulse Wave"),
    CYBER_GRID("Cyber Grid")
}

enum class ButtonStyle(val label: String) {
    GLASS_GLOW("Glass Glow"),
    NEON_OUTLINE("Neon Outline"),
    SOLID_PILL("Solid Pill")
}

enum class CardStyle(val label: String) {
    GLASS_BLUR("Glass Frosted"),
    NEON_BORDER("Neon Border"),
    FLAT_DARK("Minimal Matte")
}

enum class IconStyle(val label: String) {
    NEON_GLOW("Neon Glow"),
    OUTLINED("Crisp Outlined"),
    FILLED_CAPSULE("Filled Capsule")
}

enum class WaveformStyle(val label: String) {
    DUAL_TONE_WAVE("Dual-Tone Wave"),
    QUANTUM_BARS("Quantum Bars"),
    PARTICLE_SPARKS("Particle Sparks")
}

enum class FontChoice(val label: String) {
    SPACE_GROTESK("Space Grotesk"),
    ORBITRON_TECH("Orbitron Sci-Fi"),
    JETBRAINS_MONO("JetBrains Mono"),
    SYSTEM_CLEAN("System Clean")
}

enum class AnimationLevel(val label: String) {
    HIGH("Full Holographic"),
    BALANCED("Balanced"),
    MINIMAL("Battery Saver")
}

enum class BackgroundStyle(val label: String) {
    EARTH_HORIZON("Earth Horizon"),
    FLOWING_WAVE("Flowing Wave"),
    VIOLET_NEBULA("Violet Nebula"),
    GEOMETRIC_FACETS("Geometric Facets"),
    SILVER_SILK("Silver Silk"),
    CYBER_CONSTELLATION("Cyber Nodes")
}

enum class ThemeAppearanceMode(val label: String) {
    THEME_DEFAULT("Theme Default"),
    FORCE_DARK("Force Dark"),
    FORCE_LIGHT("Force Light")
}

data class FlactisThemeSpec(
    val id: String,
    val name: String,
    val isDark: Boolean,
    val backgroundType: BackgroundStyle,
    val backgroundTop: Color,
    val backgroundBottom: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val primary: Color,
    val secondary: Color,
    val tertiary: Color,
    val onBackground: Color,
    val onSurface: Color,
    val borderGlow: Color,
    val isCustom: Boolean = false
)

data class CustomThemeRecord(
    val id: String,
    val name: String,
    val isDark: Boolean = true,
    val backgroundType: BackgroundStyle = BackgroundStyle.EARTH_HORIZON,
    val primaryHex: String = "#00E5FF",
    val secondaryHex: String = "#147DFF",
    val tertiaryHex: String = "#895BFF",
    val surfaceHex: String = "#0C2144",
    val bgTopHex: String = "#050E1E",
    val bgBottomHex: String = "#091833"
) {
    fun toThemeSpec(): FlactisThemeSpec = FlactisThemeSpec(
        id = id,
        name = name,
        isDark = isDark,
        backgroundType = backgroundType,
        backgroundTop = ThemeJsonLoader.parseHexColor(bgTopHex),
        backgroundBottom = ThemeJsonLoader.parseHexColor(bgBottomHex),
        surface = ThemeJsonLoader.parseHexColor(surfaceHex),
        surfaceVariant = ThemeJsonLoader.parseHexColor(surfaceHex).copy(alpha = 0.85f),
        primary = ThemeJsonLoader.parseHexColor(primaryHex),
        secondary = ThemeJsonLoader.parseHexColor(secondaryHex),
        tertiary = ThemeJsonLoader.parseHexColor(tertiaryHex),
        onBackground = if (isDark) Color.White else Color(0xFF07111F),
        onSurface = if (isDark) Color(0xFFC9D5E5) else Color(0xFF2A3E5C),
        borderGlow = ThemeJsonLoader.parseHexColor(primaryHex),
        isCustom = true
    )

    companion object {
        fun fromJsonArrayString(raw: String): List<CustomThemeRecord> {
            if (raw.isBlank() || raw == "[]") return emptyList()
            return runCatching {
                val arr = JSONArray(raw)
                (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    val bg = BackgroundStyle.entries.firstOrNull { it.name == o.optString("backgroundType") }
                        ?: BackgroundStyle.EARTH_HORIZON
                    CustomThemeRecord(
                        id = o.getString("id"),
                        name = o.getString("name"),
                        isDark = o.optBoolean("isDark", true),
                        backgroundType = bg,
                        primaryHex = o.optString("primaryHex", "#00E5FF"),
                        secondaryHex = o.optString("secondaryHex", "#147DFF"),
                        tertiaryHex = o.optString("tertiaryHex", "#895BFF"),
                        surfaceHex = o.optString("surfaceHex", "#0C2144"),
                        bgTopHex = o.optString("bgTopHex", "#050E1E"),
                        bgBottomHex = o.optString("bgBottomHex", "#091833")
                    )
                }
            }.getOrDefault(emptyList())
        }

        fun toJsonArrayString(records: List<CustomThemeRecord>): String {
            val arr = JSONArray()
            records.forEach { r ->
                arr.put(
                    JSONObject().apply {
                        put("id", r.id)
                        put("name", r.name)
                        put("isDark", r.isDark)
                        put("backgroundType", r.backgroundType.name)
                        put("primaryHex", r.primaryHex)
                        put("secondaryHex", r.secondaryHex)
                        put("tertiaryHex", r.tertiaryHex)
                        put("surfaceHex", r.surfaceHex)
                        put("bgTopHex", r.bgTopHex)
                        put("bgBottomHex", r.bgBottomHex)
                    }
                )
            }
            return arr.toString()
        }
    }
}

object ThemeJsonLoader {
    fun loadThemes(context: Context): List<FlactisThemeSpec> {
        return runCatching {
            val jsonText = context.assets.open("themes.json").bufferedReader().use { it.readText() }
            parseThemesJson(jsonText)
        }.getOrElse { defaultThemes() }
    }

    fun parseThemesJson(jsonText: String): List<FlactisThemeSpec> {
        val root = JSONObject(jsonText)
        val arr = root.getJSONArray("themes")
        val result = mutableListOf<FlactisThemeSpec>()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val bgName = obj.optString("backgroundType", "EARTH_HORIZON")
            val bgStyle = BackgroundStyle.entries.firstOrNull { it.name == bgName } ?: BackgroundStyle.EARTH_HORIZON
            result += FlactisThemeSpec(
                id = obj.getString("id"),
                name = obj.getString("name"),
                isDark = obj.getBoolean("isDark"),
                backgroundType = bgStyle,
                backgroundTop = parseHexColor(obj.getString("backgroundTop")),
                backgroundBottom = parseHexColor(obj.getString("backgroundBottom")),
                surface = parseHexColor(obj.getString("surface")),
                surfaceVariant = parseHexColor(obj.getString("surfaceVariant")),
                primary = parseHexColor(obj.getString("primary")),
                secondary = parseHexColor(obj.getString("secondary")),
                tertiary = parseHexColor(obj.getString("tertiary")),
                onBackground = parseHexColor(obj.getString("onBackground")),
                onSurface = parseHexColor(obj.getString("onSurface")),
                borderGlow = parseHexColor(obj.getString("borderGlow"))
            )
        }
        return if (result.isEmpty()) defaultThemes() else result
    }

    fun mapLegacyThemeId(id: String): String = when (id) {
        "midnight_cyan" -> "holographic_blue"
        "violet_hologram" -> "cyberpunk_violet"
        "electric_blue" -> "holographic_blue"
        "silver_light" -> "arctic_white"
        "neon_cyber" -> "neon_green"
        "minimal_dark" -> "midnight_black"
        else -> id
    }

    fun parseHexColor(hex: String): Color {
        val cleaned = hex.trim().removePrefix("#")
        val value = cleaned.toLongOrNull(16) ?: 0x00E5FFL
        val argb = if (cleaned.length <= 6) (0xFF000000L or value) else value
        return Color(argb)
    }

    fun colorToHex(color: Color): String {
        val r = (color.red * 255).toInt().coerceIn(0, 255)
        val g = (color.green * 255).toInt().coerceIn(0, 255)
        val b = (color.blue * 255).toInt().coerceIn(0, 255)
        return "#%02X%02X%02X".format(r, g, b)
    }

    fun defaultThemes(): List<FlactisThemeSpec> = listOf(
        FlactisThemeSpec(
            id = "holographic_blue",
            name = "Holographic Blue",
            isDark = true,
            backgroundType = BackgroundStyle.EARTH_HORIZON,
            backgroundTop = Color(0xFF050E1E),
            backgroundBottom = Color(0xFF091833),
            surface = Color(0xFF0C2144),
            surfaceVariant = Color(0xFF123061),
            primary = Color(0xFF00E5FF),
            secondary = Color(0xFF147DFF),
            tertiary = Color(0xFF895BFF),
            onBackground = Color(0xFFFFFFFF),
            onSurface = Color(0xFFC9D5E5),
            borderGlow = Color(0xFF00E5FF)
        ),
        FlactisThemeSpec(
            id = "cyberpunk_violet",
            name = "Cyberpunk Violet",
            isDark = true,
            backgroundType = BackgroundStyle.VIOLET_NEBULA,
            backgroundTop = Color(0xFF0B061A),
            backgroundBottom = Color(0xFF190B3A),
            surface = Color(0xFF21114D),
            surfaceVariant = Color(0xFF2F196B),
            primary = Color(0xFF9D6BFF),
            secondary = Color(0xFF00E5FF),
            tertiary = Color(0xFFFF2EB6),
            onBackground = Color(0xFFFFFFFF),
            onSurface = Color(0xFFDDD4F7),
            borderGlow = Color(0xFF9D6BFF)
        ),
        FlactisThemeSpec(
            id = "neon_green",
            name = "Neon Green",
            isDark = true,
            backgroundType = BackgroundStyle.CYBER_CONSTELLATION,
            backgroundTop = Color(0xFF04110B),
            backgroundBottom = Color(0xFF082217),
            surface = Color(0xFF0C2D1F),
            surfaceVariant = Color(0xFF12422E),
            primary = Color(0xFF00FFA3),
            secondary = Color(0xFF00E5FF),
            tertiary = Color(0xFF5BFF89),
            onBackground = Color(0xFFFFFFFF),
            onSurface = Color(0xFFC6F3DF),
            borderGlow = Color(0xFF00FFA3)
        ),
        FlactisThemeSpec(
            id = "arctic_white",
            name = "Arctic White",
            isDark = false,
            backgroundType = BackgroundStyle.SILVER_SILK,
            backgroundTop = Color(0xFFEDF4FF),
            backgroundBottom = Color(0xFFFFFFFF),
            surface = Color(0xFFFFFFFF),
            surfaceVariant = Color(0xFFDCE8FA),
            primary = Color(0xFF147DFF),
            secondary = Color(0xFF00B8D9),
            tertiary = Color(0xFF895BFF),
            onBackground = Color(0xFF07111F),
            onSurface = Color(0xFF2A3E5C),
            borderGlow = Color(0xFF147DFF)
        ),
        FlactisThemeSpec(
            id = "midnight_black",
            name = "Midnight Black",
            isDark = true,
            backgroundType = BackgroundStyle.GEOMETRIC_FACETS,
            backgroundTop = Color(0xFF04060A),
            backgroundBottom = Color(0xFF0A0F18),
            surface = Color(0xFF101724),
            surfaceVariant = Color(0xFF192336),
            primary = Color(0xFFC9D5E5),
            secondary = Color(0xFF147DFF),
            tertiary = Color(0xFF00E5FF),
            onBackground = Color(0xFFFFFFFF),
            onSurface = Color(0xFF9FB0C7),
            borderGlow = Color(0xFFC9D5E5)
        ),
        FlactisThemeSpec(
            id = "quantum_cyan",
            name = "Quantum Cyan",
            isDark = true,
            backgroundType = BackgroundStyle.FLOWING_WAVE,
            backgroundTop = Color(0xFF04131D),
            backgroundBottom = Color(0xFF072536),
            surface = Color(0xFF0B3247),
            surfaceVariant = Color(0xFF104561),
            primary = Color(0xFF00F0FF),
            secondary = Color(0xFF00A3FF),
            tertiary = Color(0xFF64FFDA),
            onBackground = Color(0xFFFFFFFF),
            onSurface = Color(0xFFC7F4FA),
            borderGlow = Color(0xFF00F0FF)
        ),
        FlactisThemeSpec(
            id = "royal_gold",
            name = "Royal Gold",
            isDark = true,
            backgroundType = BackgroundStyle.GEOMETRIC_FACETS,
            backgroundTop = Color(0xFF100C05),
            backgroundBottom = Color(0xFF1E1608),
            surface = Color(0xFF281E0B),
            surfaceVariant = Color(0xFF3B2B10),
            primary = Color(0xFFFFD166),
            secondary = Color(0xFFFF9F1C),
            tertiary = Color(0xFF00E5FF),
            onBackground = Color(0xFFFFFFFF),
            onSurface = Color(0xFFEFE2C4),
            borderGlow = Color(0xFFFFD166)
        ),
        FlactisThemeSpec(
            id = "rose_quartz",
            name = "Rose Quartz",
            isDark = true,
            backgroundType = BackgroundStyle.VIOLET_NEBULA,
            backgroundTop = Color(0xFF170712),
            backgroundBottom = Color(0xFF2B0D22),
            surface = Color(0xFF38122D),
            surfaceVariant = Color(0xFF4D1A3E),
            primary = Color(0xFFFF6BAE),
            secondary = Color(0xFFB967FF),
            tertiary = Color(0xFF00E5FF),
            onBackground = Color(0xFFFFFFFF),
            onSurface = Color(0xFFF7D4E6),
            borderGlow = Color(0xFFFF6BAE)
        )
    )
}
