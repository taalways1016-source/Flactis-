package com.example.flactis.commands

import com.example.flactis.wakeword.WakePhraseEngine

class RuleBasedCommandEngine {

    private data class PatternRule(
        val intent: CommandIntent,
        val category: CommandCategory,
        val patterns: List<Regex>,
        val baseConfidence: Float = 0.91f,
        val extractor: (MatchResult, String) -> Map<String, String> = { _, _ -> emptyMap() }
    )

    private val rules: List<PatternRule> = listOf(
        // Stop speaking & Assistant lock
        PatternRule(
            intent = CommandIntent.STOP_SPEAKING,
            category = CommandCategory.GENERAL,
            patterns = listOf(
                Regex("^(stop speaking|be quiet|silence|shut up|chup|khamosh|چپ ہو جاؤ|بولنا بند کرو)$", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.96f
        ),
        PatternRule(
            intent = CommandIntent.LOCK_ASSISTANT,
            category = CommandCategory.GENERAL,
            patterns = listOf(
                Regex("^(lock flactis|lock assistant|lock yourself|assistant lock karo)$", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.95f
        ),

        // Smart Routines (explicit triggers + built-ins)
        PatternRule(
            intent = CommandIntent.RUN_ROUTINE,
            category = CommandCategory.AUTOMATION_MEMORY,
            patterns = listOf(
                Regex("^(?:run|start|activate|execute)\\s+(?:the\\s+)?(.+?)\\s+routine$", RegexOption.IGNORE_CASE),
                Regex("^(good morning|sleep mode|driving mode|good night|صبح بخیر|رات کا موڈ|ڈرائیونگ موڈ)$", RegexOption.IGNORE_CASE),
                Regex("^routine\\s+(.+)$", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.94f,
            extractor = { m, _ -> mapOf("routineName" to m.groupValues[1].trim()) }
        ),

        // Flashlight
        PatternRule(
            intent = CommandIntent.FLASHLIGHT_ON,
            category = CommandCategory.DEVICE_MANAGEMENT,
            patterns = listOf(
                Regex(".*(?:turn on|switch on|enable|start|open|jalao|on karo|آن کرو).*(?:flashlight|torch|flash|roshni|ٹارچ).*", RegexOption.IGNORE_CASE),
                Regex(".*(?:flashlight|torch|ٹارچ).*(?:on|enable|آن|جلاؤ).*", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.95f
        ),
        PatternRule(
            intent = CommandIntent.FLASHLIGHT_OFF,
            category = CommandCategory.DEVICE_MANAGEMENT,
            patterns = listOf(
                Regex(".*(?:turn off|switch off|disable|stop|close|bujhao|band karo|off karo|بند کرو|آف کرو).*(?:flashlight|torch|flash|roshni|ٹارچ).*", RegexOption.IGNORE_CASE),
                Regex(".*(?:flashlight|torch|ٹارچ).*(?:off|disable|بند|آف).*", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.95f
        ),
        PatternRule(
            intent = CommandIntent.FLASHLIGHT_TOGGLE,
            category = CommandCategory.DEVICE_MANAGEMENT,
            patterns = listOf(
                Regex("^(flashlight|torch|toggle flashlight|toggle torch|ٹارچ)$", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.89f
        ),

        // Time, Date, Battery, Storage, RAM, Weather
        PatternRule(
            intent = CommandIntent.TIME_DATE,
            category = CommandCategory.DEVICE_MANAGEMENT,
            patterns = listOf(
                Regex(".*(?:what time|current time|time is it|what is the date|today'?s date|waqt kya|tareekh|ٹائم|وقت کیا|تاریخ).*", RegexOption.IGNORE_CASE),
                Regex("^(time|date|waqt|وقت)$", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.92f
        ),
        PatternRule(
            intent = CommandIntent.BATTERY_STATUS,
            category = CommandCategory.DEVICE_MANAGEMENT,
            patterns = listOf(
                Regex(".*(?:battery level|battery status|battery health|how much battery|battery percentage|battery check|بیٹری کتنی|بیٹری کا اسٹیٹس|بیٹری ہیلتھ).*", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.93f
        ),
        PatternRule(
            intent = CommandIntent.DEVICE_STORAGE_INFO,
            category = CommandCategory.DEVICE_MANAGEMENT,
            patterns = listOf(
                Regex(".*(?:storage info|storage status|free storage|how much storage|available storage|اسٹوریج).*", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.92f
        ),
        PatternRule(
            intent = CommandIntent.DEVICE_RAM_INFO,
            category = CommandCategory.DEVICE_MANAGEMENT,
            patterns = listOf(
                Regex(".*(?:ram info|ram status|free ram|memory info|available ram|ریم).*", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.92f
        ),
        PatternRule(
            intent = CommandIntent.WEATHER_SHORTCUT,
            category = CommandCategory.INTERNET_NAV,
            patterns = listOf(
                Regex(".*\\b(?:weather|forecast|mausam)\\b.*", RegexOption.IGNORE_CASE),
                Regex(".*موسم.*")
            ),
            baseConfidence = 0.90f
        ),

        // Sound (C) - Exact stream %, Silent, Vibrate, DND, Ringtone
        PatternRule(
            intent = CommandIntent.SOUND_SILENT_MODE,
            category = CommandCategory.SOUND,
            patterns = listOf(
                Regex(".*(?:silent mode|set phone to silent|make phone silent|سائلنٹ موڈ|فون سائلنٹ).*", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.93f
        ),
        PatternRule(
            intent = CommandIntent.SOUND_VIBRATE_MODE,
            category = CommandCategory.SOUND,
            patterns = listOf(
                Regex(".*(?:vibrate mode|vibration mode|set phone to vibrate|وائبریٹ).*", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.93f
        ),
        PatternRule(
            intent = CommandIntent.SOUND_NORMAL_MODE,
            category = CommandCategory.SOUND,
            patterns = listOf(
                Regex(".*(?:normal mode|normal ring|unmute ringer|رنگ موڈ نارمل).*", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.92f
        ),
        PatternRule(
            intent = CommandIntent.SOUND_DND,
            category = CommandCategory.SOUND,
            patterns = listOf(
                Regex(".*(?:do not disturb|dnd|ڈو ناٹ ڈسٹرب).*", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.93f,
            extractor = { _, raw ->
                val lower = raw.lowercase()
                val enable = !(lower.contains("off") || lower.contains("disable") || raw.contains("بند") || raw.contains("آف"))
                mapOf("enabled" to enable.toString())
            }
        ),
        PatternRule(
            intent = CommandIntent.SETTINGS_RINGTONE,
            category = CommandCategory.SOUND,
            patterns = listOf(
                Regex(".*(?:ringtone settings|change ringtone|select ringtone|رنگ ٹون).*", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.91f
        ),
        PatternRule(
            intent = CommandIntent.SOUND_SET_VOLUME,
            category = CommandCategory.SOUND,
            patterns = listOf(
                Regex(".*(?:media|call|alarm|notification|ringtone|ring|میڈیا|کال|الارم|نوٹیفکیشن)?\\s*(?:volume|awaaz|awaz|آواز|والیوم).*", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.93f,
            extractor = { _, raw ->
                val lower = raw.lowercase()
                val pct = CommandNumberAndSplitter.extractPercent(raw)
                val stream = when {
                    lower.contains("call") || raw.contains("کال") -> "CALL"
                    lower.contains("alarm") || raw.contains("الارم") -> "ALARM"
                    lower.contains("notification") || raw.contains("نوٹیفکیشن") -> "NOTIFICATION"
                    lower.contains("ring") || raw.contains("رنگ") -> "RING"
                    else -> "MEDIA"
                }
                if (pct != null) mapOf("stream" to stream, "percent" to pct.toString())
                else emptyMap()
            }
        ),
        PatternRule(
            intent = CommandIntent.VOLUME_UP,
            category = CommandCategory.SOUND,
            patterns = listOf(
                Regex(".*(?:volume up|increase volume|turn up volume|louder|awaaz barhao|awaz zyada|آواز بڑھاؤ|آواز تیز|والیوم زیادہ).*", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.93f
        ),
        PatternRule(
            intent = CommandIntent.VOLUME_DOWN,
            category = CommandCategory.SOUND,
            patterns = listOf(
                Regex(".*(?:volume down|decrease volume|turn down volume|lower volume|quieter|awaaz kam|آواز کم|والیوم کم).*", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.93f
        ),
        PatternRule(
            intent = CommandIntent.VOLUME_MUTE,
            category = CommandCategory.SOUND,
            patterns = listOf(
                Regex(".*(?:mute volume|mute audio|mute sound|awaaz band|آواز بند|میوٹ).*", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.92f
        ),
        PatternRule(
            intent = CommandIntent.SETTINGS_SOUND,
            category = CommandCategory.SOUND,
            patterns = listOf(
                Regex(".*\\b(?:sound settings|audio settings|volume panel)\\b.*", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.90f
        ),

        // Display (B)
        PatternRule(
            intent = CommandIntent.DISPLAY_DARK_MODE,
            category = CommandCategory.DISPLAY,
            patterns = listOf(
                Regex(".*(?:dark mode|night mode|light mode|ڈارک موڈ|نائٹ موڈ).*", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.94f,
            extractor = { _, raw ->
                val lower = raw.lowercase()
                val enable = when {
                    lower.contains("light mode") -> false
                    lower.contains("off") || lower.contains("disable") || raw.contains("بند") || raw.contains("آف") -> false
                    else -> true
                }
                mapOf("enabled" to enable.toString())
            }
        ),
        PatternRule(
            intent = CommandIntent.DISPLAY_AUTO_BRIGHTNESS,
            category = CommandCategory.DISPLAY,
            patterns = listOf(
                Regex(".*(?:auto brightness|automatic brightness|آٹو برائٹنس).*", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.93f,
            extractor = { _, raw ->
                val lower = raw.lowercase()
                val enable = !(lower.contains("off") || lower.contains("disable") || raw.contains("بند") || raw.contains("آف"))
                mapOf("enabled" to enable.toString())
            }
        ),
        PatternRule(
            intent = CommandIntent.DISPLAY_BRIGHTNESS_SET,
            category = CommandCategory.DISPLAY,
            patterns = listOf(
                Regex(".*(?:brightness|برائٹنس|روشنی).*", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.93f,
            extractor = { _, raw ->
                val pct = CommandNumberAndSplitter.extractPercent(raw)
                if (pct != null) mapOf("percent" to pct.toString()) else emptyMap()
            }
        ),
        PatternRule(
            intent = CommandIntent.DISPLAY_BRIGHTNESS_ADJUST,
            category = CommandCategory.DISPLAY,
            patterns = listOf(
                Regex(".*(?:brightness up|increase brightness|brighter|roshni barhao|روشنی بڑھاؤ|روشنی تیز).*", RegexOption.IGNORE_CASE),
                Regex(".*(?:brightness down|decrease brightness|dimmer|dim screen|roshni kam|روشنی کم).*", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.92f,
            extractor = { _, raw ->
                val lower = raw.lowercase()
                val down = lower.contains("down") || lower.contains("decrease") || lower.contains("dim") ||
                    lower.contains("kam") || raw.contains("کم")
                mapOf("delta" to if (down) "-20" else "20")
            }
        ),
        PatternRule(
            intent = CommandIntent.DISPLAY_TIMEOUT_SET,
            category = CommandCategory.DISPLAY,
            patterns = listOf(
                Regex(".*(?:screen timeout|sleep timeout|display timeout|اسکرین ٹائم آؤٹ).*", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.92f,
            extractor = { _, raw ->
                val sec = CommandNumberAndSplitter.extractTimeoutSeconds(raw)
                if (sec != null) mapOf("seconds" to sec.toString()) else emptyMap()
            }
        ),
        PatternRule(
            intent = CommandIntent.DISPLAY_ROTATION,
            category = CommandCategory.DISPLAY,
            patterns = listOf(
                Regex(".*(?:auto rotate|auto rotation|screen rotation|portrait lock|روٹیشن).*", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.92f,
            extractor = { _, raw ->
                val lower = raw.lowercase()
                val enable = !(lower.contains("off") || lower.contains("disable") || lower.contains("lock") || raw.contains("بند"))
                mapOf("enabled" to enable.toString())
            }
        ),
        PatternRule(
            intent = CommandIntent.SETTINGS_WALLPAPER,
            category = CommandCategory.DISPLAY,
            patterns = listOf(
                Regex(".*(?:wallpaper|change wallpaper|وال پیپر).*", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.91f
        ),
        PatternRule(
            intent = CommandIntent.SETTINGS_DISPLAY_SIZE,
            category = CommandCategory.DISPLAY,
            patterns = listOf(
                Regex(".*(?:display size|screen zoom|اسکرین سائز).*", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.90f
        ),
        PatternRule(
            intent = CommandIntent.SETTINGS_FONT_SIZE,
            category = CommandCategory.DISPLAY,
            patterns = listOf(
                Regex(".*(?:font size|text size|bigger text|smaller text|فونٹ سائز).*", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.90f,
            extractor = { _, raw ->
                val lower = raw.lowercase()
                val scale = when {
                    lower.contains("large") || lower.contains("bigger") || raw.contains("بڑا") -> "1.20"
                    lower.contains("small") || raw.contains("smaller") || raw.contains("چھوٹا") -> "0.90"
                    lower.contains("default") || lower.contains("normal") -> "1.00"
                    else -> ""
                }
                if (scale.isNotEmpty()) mapOf("scale" to scale) else emptyMap()
            }
        ),
        PatternRule(
            intent = CommandIntent.SETTINGS_DISPLAY,
            category = CommandCategory.DISPLAY,
            patterns = listOf(
                Regex(".*\\b(?:display settings|screen settings)\\b.*", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.90f
        ),

        // Connectivity (A)
        PatternRule(
            intent = CommandIntent.SETTINGS_WIFI,
            category = CommandCategory.CONNECTIVITY,
            patterns = listOf(
                Regex(".*(?:wi-fi|wifi|وائی فائی).*", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.92f,
            extractor = { _, raw ->
                val lower = raw.lowercase()
                val action = when {
                    lower.contains("off") || lower.contains("disable") || raw.contains("بند") || raw.contains("آف") -> "off"
                    lower.contains("on") || lower.contains("enable") || raw.contains("آن") -> "on"
                    else -> "panel"
                }
                mapOf("action" to action)
            }
        ),
        PatternRule(
            intent = CommandIntent.SETTINGS_BLUETOOTH,
            category = CommandCategory.CONNECTIVITY,
            patterns = listOf(
                Regex(".*(?:bluetooth|بلوٹوتھ).*", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.92f
        ),
        PatternRule(
            intent = CommandIntent.SETTINGS_HOTSPOT,
            category = CommandCategory.CONNECTIVITY,
            patterns = listOf(
                Regex(".*(?:hotspot|tethering|ہاٹ اسپاٹ).*", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.91f
        ),
        PatternRule(
            intent = CommandIntent.SETTINGS_AIRPLANE,
            category = CommandCategory.CONNECTIVITY,
            patterns = listOf(
                Regex(".*(?:airplane mode|flight mode|ہوائی جہاز موڈ).*", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.92f
        ),
        PatternRule(
            intent = CommandIntent.SETTINGS_NFC,
            category = CommandCategory.CONNECTIVITY,
            patterns = listOf(
                Regex(".*\\bnfc\\b.*", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.91f
        ),
        PatternRule(
            intent = CommandIntent.SETTINGS_SIM,
            category = CommandCategory.CONNECTIVITY,
            patterns = listOf(
                Regex(".*\\b(?:sim settings|sim card settings|dual sim)\\b.*", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.90f
        ),
        PatternRule(
            intent = CommandIntent.SETTINGS_MOBILE_NETWORK,
            category = CommandCategory.CONNECTIVITY,
            patterns = listOf(
                Regex(".*(?:mobile network|mobile data|cellular|موبائل ڈیٹا).*", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.91f
        ),
        PatternRule(
            intent = CommandIntent.SETTINGS_NETWORK,
            category = CommandCategory.CONNECTIVITY,
            patterns = listOf(
                Regex(".*\\b(?:network settings|internet settings|wireless settings)\\b.*", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.90f
        ),

        // Device Management (F) & Accessibility System Controls (H) & Camera/Screenshots (G)
        PatternRule(
            intent = CommandIntent.DEVICE_SCREENSHOT,
            category = CommandCategory.CAMERA_MEDIA,
            patterns = listOf(
                Regex(".*(?:take a screenshot|take screenshot|screenshot|اسکرین شاٹ).*", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.94f
        ),
        PatternRule(
            intent = CommandIntent.DEVICE_SCREEN_RECORD,
            category = CommandCategory.CAMERA_MEDIA,
            patterns = listOf(
                Regex(".*(?:screen record|record screen|screen recording|اسکرین ریکارڈنگ).*", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.92f
        ),
        PatternRule(
            intent = CommandIntent.CAMERA_RECORD_VIDEO,
            category = CommandCategory.CAMERA_MEDIA,
            patterns = listOf(
                Regex(".*(?:record video|take video|shoot video|ویڈیو ریکارڈ).*", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.93f
        ),
        PatternRule(
            intent = CommandIntent.CAMERA_TAKE_PHOTO,
            category = CommandCategory.CAMERA_MEDIA,
            patterns = listOf(
                Regex(".*(?:take a photo|take photo|take picture|capture photo|فوٹو کھینچو|تصویر بناؤ).*", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.93f
        ),
        PatternRule(
            intent = CommandIntent.CAMERA_OPEN,
            category = CommandCategory.CAMERA_MEDIA,
            patterns = listOf(
                Regex(".*(?:open camera|launch camera|start camera|کیمرہ کھولو).*", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.94f
        ),
        PatternRule(
            intent = CommandIntent.DEVICE_LOCK_SCREEN,
            category = CommandCategory.DEVICE_MANAGEMENT,
            patterns = listOf(
                Regex("^(?:lock screen|lock phone|lock the screen|lock device|فون لاک کرو|اسکرین لاک کرو)$", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.94f
        ),
        PatternRule(
            intent = CommandIntent.DEVICE_POWER_MENU,
            category = CommandCategory.DEVICE_MANAGEMENT,
            patterns = listOf(
                Regex(".*(?:restart phone|reboot phone|shutdown phone|power off|power menu|فون ری اسٹارٹ|بند کرو فون).*", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.92f
        ),
        PatternRule(
            intent = CommandIntent.SETTINGS_BATTERY_SAVER,
            category = CommandCategory.DEVICE_MANAGEMENT,
            patterns = listOf(
                Regex(".*(?:battery saver|power saving|low power mode|بیٹری سیور).*", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.91f
        ),
        PatternRule(
            intent = CommandIntent.SETTINGS_BATTERY,
            category = CommandCategory.DEVICE_MANAGEMENT,
            patterns = listOf(
                Regex(".*\\b(?:battery settings|battery usage)\\b.*", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.90f
        ),
        PatternRule(
            intent = CommandIntent.SETTINGS_LOCATION,
            category = CommandCategory.DEVICE_MANAGEMENT,
            patterns = listOf(
                Regex(".*(?:location settings|gps settings|turn on location|لوکیشن سیٹنگز).*", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.91f
        ),
        PatternRule(
            intent = CommandIntent.SETTINGS_DATE_TIME,
            category = CommandCategory.DEVICE_MANAGEMENT,
            patterns = listOf(
                Regex(".*(?:date and time|time settings|date settings|تاریخ اور وقت کی سیٹنگز).*", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.91f
        ),
        PatternRule(
            intent = CommandIntent.SETTINGS_APP_PERMISSIONS,
            category = CommandCategory.DEVICE_MANAGEMENT,
            patterns = listOf(
                Regex(".*(?:app permissions|permission settings|permissions manager|پرمیشنز).*", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.91f
        ),
        PatternRule(
            intent = CommandIntent.DEVICE_SETTINGS,
            category = CommandCategory.DEVICE_MANAGEMENT,
            patterns = listOf(
                Regex("^(?:open settings|device settings|phone settings|system settings|سیٹنگز کھولو)$", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.93f
        ),

        // Accessibility Navigation (H)
        PatternRule(
            intent = CommandIntent.ACCESS_GO_HOME,
            category = CommandCategory.ACCESSIBILITY,
            patterns = listOf(
                Regex("^(?:go home|home screen|navigate home|ہوم اسکرین)$", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.94f
        ),
        PatternRule(
            intent = CommandIntent.ACCESS_RECENTS,
            category = CommandCategory.ACCESSIBILITY,
            patterns = listOf(
                Regex(".*(?:recent apps|switch app|switch between apps|app switcher|حالیہ ایپس).*", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.92f
        ),
        PatternRule(
            intent = CommandIntent.ACCESS_NOTIFICATIONS_SHADE,
            category = CommandCategory.ACCESSIBILITY,
            patterns = listOf(
                Regex(".*(?:open notifications panel|show notifications panel|pull down notifications|notification shade).*", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.92f
        ),
        PatternRule(
            intent = CommandIntent.ACCESS_QUICK_SETTINGS,
            category = CommandCategory.ACCESSIBILITY,
            patterns = listOf(
                Regex(".*(?:open quick settings|quick settings|control center|کوئیک سیٹنگز).*", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.92f
        ),
        PatternRule(
            intent = CommandIntent.ACCESS_SELECT_TEXT,
            category = CommandCategory.ACCESSIBILITY,
            patterns = listOf(
                Regex(".*(?:select text|select all text|highlight text).*", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.91f
        ),

        // Maps, Navigation & Share (I)
        PatternRule(
            intent = CommandIntent.MAPS_NAVIGATE,
            category = CommandCategory.INTERNET_NAV,
            patterns = listOf(
                Regex("^(?:navigate to|directions to|take me to|route to)\\s+(.+)$", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.93f,
            extractor = { m, _ -> mapOf("destination" to m.groupValues[1].trim()) }
        ),
        PatternRule(
            intent = CommandIntent.MAPS_OPEN,
            category = CommandCategory.INTERNET_NAV,
            patterns = listOf(
                Regex("^(?:open|launch)\\s+(?:google\\s+)?maps$", RegexOption.IGNORE_CASE),
                Regex("^(?:search maps|find on maps|maps search)\\s+(?:for\\s+)?(.+)$", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.94f,
            extractor = { m, _ -> mapOf("query" to m.groupValues.getOrNull(1).orEmpty().trim()) }
        ),
        PatternRule(
            intent = CommandIntent.SHARE_CONTENT,
            category = CommandCategory.INTERNET_NAV,
            patterns = listOf(
                Regex("^(?:share|share text|share message)\\s+(.+)$", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.90f,
            extractor = { m, _ -> mapOf("content" to m.groupValues[1].trim()) }
        ),

        // Chrome & Browser Automation (I)
        PatternRule(
            intent = CommandIntent.BROWSER_SEARCH,
            category = CommandCategory.INTERNET_NAV,
            patterns = listOf(
                Regex("^(?:open chrome and )?(?:search google|google search|search chrome|search the web|search web|search on google|google)\\s+(?:for\\s+)?(.+)$", RegexOption.IGNORE_CASE),
                Regex("^(?:open chrome and )?search\\s+(?:for\\s+)?(.+)$", RegexOption.IGNORE_CASE),
                Regex("^(.+)\\s+(?:google par search karo|search karo)$", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.92f,
            extractor = { match, _ -> mapOf("query" to match.groupValues[1].trim()) }
        ),
        PatternRule(
            intent = CommandIntent.BROWSER_OPEN_URL,
            category = CommandCategory.INTERNET_NAV,
            patterns = listOf(
                Regex("^(?:open website|go to website|go to|open url|browse|enter url)\\s+(.+)$", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.91f,
            extractor = { match, _ -> mapOf("url" to match.groupValues[1].trim()) }
        ),
        PatternRule(
            intent = CommandIntent.BROWSER_OPEN_CHROME,
            category = CommandCategory.INTERNET_NAV,
            patterns = listOf(
                Regex("^(open|launch|start)\\s+(chrome|browser|google chrome)$", RegexOption.IGNORE_CASE),
                Regex("^(chrome|browser)\\s+(open|kholo)$", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.94f
        ),
        PatternRule(
            intent = CommandIntent.BROWSER_SCROLL,
            category = CommandCategory.ACCESSIBILITY,
            patterns = listOf(
                Regex("^(scroll|swipe)\\s+(up|down)$", RegexOption.IGNORE_CASE),
                Regex("^(نیچے اسکرول کرو|اوپر اسکرول کرو)$")
            ),
            baseConfidence = 0.91f,
            extractor = { match, raw ->
                val dir = if (match.groupValues.size > 2 && match.groupValues[2].isNotBlank()) {
                    match.groupValues[2].lowercase()
                } else if (raw.contains("اوپر")) "up" else "down"
                mapOf("direction" to dir)
            }
        ),
        PatternRule(
            intent = CommandIntent.BROWSER_CLICK,
            category = CommandCategory.ACCESSIBILITY,
            patterns = listOf(
                Regex("^(?:click|tap|press)\\s+(?:on\\s+)?(.+)$", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.89f,
            extractor = { match, _ -> mapOf("target" to match.groupValues[1].trim()) }
        ),
        PatternRule(
            intent = CommandIntent.BROWSER_TYPE,
            category = CommandCategory.ACCESSIBILITY,
            patterns = listOf(
                Regex("^(?:type|enter|write|voice type)\\s+(.+?)(?:\\s+into\\s+search.*)?$", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.88f,
            extractor = { match, _ -> mapOf("text" to match.groupValues[1].trim()) }
        ),
        PatternRule(
            intent = CommandIntent.BROWSER_READ_PAGE,
            category = CommandCategory.ACCESSIBILITY,
            patterns = listOf(
                Regex(".*(?:read page|read screen|read this page|read text aloud|safha parho|اسکرین پڑھو).*", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.92f
        ),
        PatternRule(
            intent = CommandIntent.BROWSER_BACK,
            category = CommandCategory.ACCESSIBILITY,
            patterns = listOf(
                Regex("^(go back|back|previous page|navigate back|peeche jao|پیچھے جاؤ)$", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.92f
        ),
        PatternRule(
            intent = CommandIntent.BROWSER_NEW_TAB,
            category = CommandCategory.INTERNET_NAV,
            patterns = listOf(
                Regex(".*\\b(new tab|open tab|switch tab)\\b.*", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.88f
        ),

        // YouTube controls
        PatternRule(
            intent = CommandIntent.YOUTUBE_SEARCH,
            category = CommandCategory.CAMERA_MEDIA,
            patterns = listOf(
                Regex("^(?:open youtube and )?(?:search youtube|youtube search|search videos?|find video|play video|search song on youtube)\\s+(?:for\\s+)?(.+)$", RegexOption.IGNORE_CASE),
                Regex("^search\\s+(.+)\\s+on youtube$", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.93f,
            extractor = { match, _ -> mapOf("query" to match.groupValues[1].trim()) }
        ),
        PatternRule(
            intent = CommandIntent.YOUTUBE_OPEN,
            category = CommandCategory.APPS,
            patterns = listOf(
                Regex("^(open|launch|start)\\s+youtube$", RegexOption.IGNORE_CASE),
                Regex("^(youtube\\s+(?:open|kholo)|یوٹیوب کھولو)$", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.95f
        ),
        PatternRule(
            intent = CommandIntent.YOUTUBE_SCROLL,
            category = CommandCategory.CAMERA_MEDIA,
            patterns = listOf(
                Regex(".*\\b(scroll shorts|next short|scroll youtube|scroll videos)\\b.*", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.89f
        ),
        PatternRule(
            intent = CommandIntent.YOUTUBE_LIKE,
            category = CommandCategory.CAMERA_MEDIA,
            patterns = listOf(Regex("^(like video|like this video|thumbs up)$", RegexOption.IGNORE_CASE))
        ),
        PatternRule(
            intent = CommandIntent.YOUTUBE_DISLIKE,
            category = CommandCategory.CAMERA_MEDIA,
            patterns = listOf(Regex("^(dislike video|dislike this video|thumbs down)$", RegexOption.IGNORE_CASE))
        ),
        PatternRule(
            intent = CommandIntent.YOUTUBE_COMMENT,
            category = CommandCategory.CAMERA_MEDIA,
            patterns = listOf(Regex("^comment(?: on video)?(?: saying)?\\s+(.+)$", RegexOption.IGNORE_CASE)),
            extractor = { match, _ -> mapOf("comment" to match.groupValues[1].trim()) }
        ),
        PatternRule(
            intent = CommandIntent.YOUTUBE_SUBSCRIBE,
            category = CommandCategory.CAMERA_MEDIA,
            patterns = listOf(Regex("^(subscribe|unsubscribe)(?: channel| to this channel)?$", RegexOption.IGNORE_CASE)),
            extractor = { match, _ -> mapOf("action" to match.groupValues[1].lowercase()) }
        ),

        // Messaging & Communication (D)
        PatternRule(
            intent = CommandIntent.READ_SMS,
            category = CommandCategory.COMMUNICATION,
            patterns = listOf(
                Regex(".*(?:read sms|read text messages|read recent sms|check sms|ایس ایم ایس پڑھو).*", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.92f
        ),
        PatternRule(
            intent = CommandIntent.OPEN_WHATSAPP,
            category = CommandCategory.COMMUNICATION,
            patterns = listOf(
                Regex("^(?:open|launch|start)\\s+whatsapp$", RegexOption.IGNORE_CASE),
                Regex("^واٹس ایپ کھولو$")
            ),
            baseConfidence = 0.95f
        ),
        PatternRule(
            intent = CommandIntent.SEND_MESSAGE,
            category = CommandCategory.COMMUNICATION,
            patterns = listOf(
                Regex("^(?:send|write|compose)\\s+(?:a\\s+)?(?:(whatsapp|telegram|messenger|sms|text)\\s+)?(?:message|sms|text)\\s+(?:to\\s+)?(.+?)\\s+(?:saying|that|:)\\s+(.+)$", RegexOption.IGNORE_CASE),
                Regex("^(?:send|message|text|whatsapp|telegram)\\s+(.+?)\\s+(?:a\\s+message\\s+)?(?:saying|that)\\s+(.+)$", RegexOption.IGNORE_CASE),
                Regex("^(.+?)\\s+ko\\s+message\\s+bhejo\\s+(.+)$", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.93f,
            extractor = { match, raw ->
                when (match.groupValues.size) {
                    4 -> mapOf(
                        "channel" to match.groupValues[1].ifBlank { "SMS" }.uppercase(),
                        "recipient" to match.groupValues[2].trim(),
                        "body" to match.groupValues[3].trim()
                    )
                    else -> {
                        val channel = when {
                            raw.contains("whatsapp", ignoreCase = true) -> "WHATSAPP"
                            raw.contains("telegram", ignoreCase = true) -> "TELEGRAM"
                            raw.contains("messenger", ignoreCase = true) -> "MESSENGER"
                            else -> "SMS"
                        }
                        mapOf(
                            "channel" to channel,
                            "recipient" to match.groupValues[1].trim(),
                            "body" to match.groupValues[2].trim()
                        )
                    }
                }
            }
        ),
        PatternRule(
            intent = CommandIntent.READ_NOTIFICATIONS,
            category = CommandCategory.COMMUNICATION,
            patterns = listOf(
                Regex(".*(?:read notifications|read my messages|any new notifications|check notifications|notifications parho|نوٹیفکیشن پڑھو).*", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.91f
        ),

        // Contacts & Phone Calls (D)
        PatternRule(
            intent = CommandIntent.OPEN_CONTACT_DETAILS,
            category = CommandCategory.COMMUNICATION,
            patterns = listOf(
                Regex("^(?:open contact|show contact|view contact|contact details for)\\s+(.+)$", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.92f,
            extractor = { m, _ -> mapOf("contact" to m.groupValues[1].trim()) }
        ),
        PatternRule(
            intent = CommandIntent.ADD_CONTACT,
            category = CommandCategory.COMMUNICATION,
            patterns = listOf(
                Regex("^(?:add|create|new|save|manage)\\s+contact(?:s)?(?:\\s+(.+))?$", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.91f,
            extractor = { m, _ -> mapOf("name" to m.groupValues.getOrNull(1).orEmpty().trim()) }
        ),
        PatternRule(
            intent = CommandIntent.REDIAL,
            category = CommandCategory.COMMUNICATION,
            patterns = listOf(Regex("^(redial|call last number|call back|dobara call karo)$", RegexOption.IGNORE_CASE)),
            baseConfidence = 0.93f
        ),
        PatternRule(
            intent = CommandIntent.SHOW_CALL_LOG,
            category = CommandCategory.COMMUNICATION,
            patterns = listOf(Regex(".*\\b(call history|recent calls|call log|missed calls)\\b.*", RegexOption.IGNORE_CASE)),
            baseConfidence = 0.91f
        ),
        PatternRule(
            intent = CommandIntent.CALL_NUMBER,
            category = CommandCategory.COMMUNICATION,
            patterns = listOf(Regex("^(?:call|dial|ring|phone)\\s+([+0-9][0-9\\s-]{4,})$", RegexOption.IGNORE_CASE)),
            baseConfidence = 0.96f,
            extractor = { match, _ -> mapOf("number" to match.groupValues[1].replace(Regex("[\\s-]"), "")) }
        ),
        PatternRule(
            intent = CommandIntent.CALL_CONTACT,
            category = CommandCategory.COMMUNICATION,
            patterns = listOf(
                Regex("^(?:call|dial|ring|phone)\\s+(.+)$", RegexOption.IGNORE_CASE),
                Regex("^(.+?)\\s+ko\\s+call\\s+karo$", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.92f,
            extractor = { match, _ -> mapOf("contact" to match.groupValues[1].trim()) }
        ),

        // Music controls (G)
        PatternRule(
            intent = CommandIntent.MUSIC_SEARCH,
            category = CommandCategory.CAMERA_MEDIA,
            patterns = listOf(Regex("^(?:play song|play music|search song|search music|play track|gaana chalao)\\s+(.+)$", RegexOption.IGNORE_CASE)),
            extractor = { match, _ -> mapOf("query" to match.groupValues[1].trim()) }
        ),
        PatternRule(
            intent = CommandIntent.MUSIC_PLAY,
            category = CommandCategory.CAMERA_MEDIA,
            patterns = listOf(Regex("^(play music|resume music|play audio|resume playback|music chalao)$", RegexOption.IGNORE_CASE))
        ),
        PatternRule(
            intent = CommandIntent.MUSIC_PAUSE,
            category = CommandCategory.CAMERA_MEDIA,
            patterns = listOf(Regex("^(pause music|stop music|pause audio|pause playback|music roko)$", RegexOption.IGNORE_CASE))
        ),
        PatternRule(
            intent = CommandIntent.MUSIC_NEXT,
            category = CommandCategory.CAMERA_MEDIA,
            patterns = listOf(Regex("^(next song|next track|skip song|skip track|agla gaana)$", RegexOption.IGNORE_CASE))
        ),
        PatternRule(
            intent = CommandIntent.MUSIC_PREV,
            category = CommandCategory.CAMERA_MEDIA,
            patterns = listOf(Regex("^(previous song|previous track|last song|pichla gaana)$", RegexOption.IGNORE_CASE))
        ),

        // Social media
        PatternRule(
            intent = CommandIntent.SOCIAL_OPEN_INSTAGRAM,
            category = CommandCategory.APPS,
            patterns = listOf(Regex("^(open|launch|start)\\s+instagram$", RegexOption.IGNORE_CASE)),
            baseConfidence = 0.95f
        ),
        PatternRule(
            intent = CommandIntent.SOCIAL_OPEN_FACEBOOK,
            category = CommandCategory.APPS,
            patterns = listOf(Regex("^(open|launch|start)\\s+facebook$", RegexOption.IGNORE_CASE)),
            baseConfidence = 0.95f
        ),
        PatternRule(
            intent = CommandIntent.SOCIAL_SCROLL,
            category = CommandCategory.ACCESSIBILITY,
            patterns = listOf(Regex(".*\\b(scroll feed|scroll reels|scroll instagram|scroll facebook)\\b.*", RegexOption.IGNORE_CASE))
        ),
        PatternRule(
            intent = CommandIntent.SOCIAL_LIKE,
            category = CommandCategory.ACCESSIBILITY,
            patterns = listOf(Regex("^(like post|like this post|like reel)$", RegexOption.IGNORE_CASE))
        ),
        PatternRule(
            intent = CommandIntent.SOCIAL_FOLLOW,
            category = CommandCategory.ACCESSIBILITY,
            patterns = listOf(Regex("^(follow|unfollow)(?: user| profile| account)?$", RegexOption.IGNORE_CASE)),
            extractor = { match, _ -> mapOf("action" to match.groupValues[1].lowercase()) }
        ),

        // Files & Gallery (G)
        PatternRule(
            intent = CommandIntent.FILES_OPEN_GALLERY,
            category = CommandCategory.CAMERA_MEDIA,
            patterns = listOf(Regex(".*(?:open my gallery|open gallery|show photos|show images|open photos|تصویریں کھولو|گیلری کھولو).*", RegexOption.IGNORE_CASE)),
            baseConfidence = 0.93f
        ),
        PatternRule(
            intent = CommandIntent.FILES_OPEN_DOWNLOADS,
            category = CommandCategory.DEVICE_MANAGEMENT,
            patterns = listOf(Regex(".*\\b(open downloads|show downloads|my downloads)\\b.*", RegexOption.IGNORE_CASE))
        ),
        PatternRule(
            intent = CommandIntent.FILES_OPEN_DOCUMENTS,
            category = CommandCategory.DEVICE_MANAGEMENT,
            patterns = listOf(Regex(".*\\b(open documents|show documents|my files|open files|file manager)\\b.*", RegexOption.IGNORE_CASE))
        ),

        // Reminders, Alarms, Timers, Memory Notes
        PatternRule(
            intent = CommandIntent.TIMER_START,
            category = CommandCategory.AUTOMATION_MEMORY,
            patterns = listOf(Regex("^(?:set|start)\\s+(?:a\\s+)?timer\\s+(?:for\\s+)?(\\d+)\\s*(seconds?|secs?|minutes?|mins?|hours?|hrs?)$", RegexOption.IGNORE_CASE)),
            baseConfidence = 0.94f,
            extractor = { match, _ -> mapOf("amount" to match.groupValues[1], "unit" to match.groupValues[2].lowercase()) }
        ),
        PatternRule(
            intent = CommandIntent.ALARM_CREATE,
            category = CommandCategory.AUTOMATION_MEMORY,
            patterns = listOf(
                Regex("^(?:set|create)\\s+(?:an\\s+)?alarm\\s+(?:for\\s+|at\\s+)?(.+)$", RegexOption.IGNORE_CASE),
                Regex(".*\\b(open alarms|show alarms)\\b.*", RegexOption.IGNORE_CASE)
            ),
            extractor = { match, _ -> mapOf("timeText" to (match.groupValues.getOrNull(1)?.trim() ?: "")) }
        ),
        PatternRule(
            intent = CommandIntent.REMINDER_CREATE,
            category = CommandCategory.AUTOMATION_MEMORY,
            patterns = listOf(
                Regex("^(?:remind me|create reminder|add reminder|set reminder)\\s*(.*)$", RegexOption.IGNORE_CASE),
                Regex(".*\\b(yaad dilana|reminder lagao)\\b(.*)$", RegexOption.IGNORE_CASE)
            ),
            extractor = { match, _ -> mapOf("title" to match.groupValues[1].trim().ifEmpty { "Personal Reminder" }) }
        ),
        PatternRule(
            intent = CommandIntent.MEMORY_ADD_NOTE,
            category = CommandCategory.AUTOMATION_MEMORY,
            patterns = listOf(Regex("^(?:take note|save note|add note|note down|remember that|note karo)\\s+(.+)$", RegexOption.IGNORE_CASE)),
            extractor = { match, _ -> mapOf("content" to match.groupValues[1].trim()) }
        ),
        PatternRule(
            intent = CommandIntent.MEMORY_SEARCH,
            category = CommandCategory.AUTOMATION_MEMORY,
            patterns = listOf(Regex("^(?:search notes|find note|search memory|find reminder)\\s+(.+)$", RegexOption.IGNORE_CASE)),
            extractor = { match, _ -> mapOf("query" to match.groupValues[1].trim()) }
        ),

        // App Control (E)
        PatternRule(
            intent = CommandIntent.SEARCH_APPS,
            category = CommandCategory.APPS,
            patterns = listOf(Regex("^(?:search apps|find app|search installed apps)(?:\\s+(?:for\\s+)?(.+))?$", RegexOption.IGNORE_CASE)),
            extractor = { m, _ -> mapOf("query" to m.groupValues.getOrNull(1).orEmpty().trim()) }
        ),
        PatternRule(
            intent = CommandIntent.CLOSE_APP_INFO,
            category = CommandCategory.APPS,
            patterns = listOf(Regex("^(?:close|force stop|kill)\\s+(?:app\\s+)?(.+)$", RegexOption.IGNORE_CASE)),
            extractor = { m, _ -> mapOf("appName" to m.groupValues[1].trim()) }
        ),
        PatternRule(
            intent = CommandIntent.OPEN_APP_SETTINGS,
            category = CommandCategory.APPS,
            patterns = listOf(Regex("^(?:open app info|open app settings|app info for|app settings for)\\s+(.+)$", RegexOption.IGNORE_CASE)),
            extractor = { match, _ -> mapOf("appName" to match.groupValues[1].trim()) }
        ),
        PatternRule(
            intent = CommandIntent.UNINSTALL_APP,
            category = CommandCategory.APPS,
            patterns = listOf(Regex("^(?:uninstall|remove app|delete app)\\s+(.+)$", RegexOption.IGNORE_CASE)),
            extractor = { match, _ -> mapOf("appName" to match.groupValues[1].trim()) }
        ),
        PatternRule(
            intent = CommandIntent.OPEN_APP,
            category = CommandCategory.APPS,
            patterns = listOf(
                Regex("^(?:open|launch|start|run)\\s+(?:the\\s+)?(?:app\\s+)?(.+)$", RegexOption.IGNORE_CASE),
                Regex("^(.+?)\\s+(?:app\\s+)?(?:open karo|kholo|chalao|کھولو)$", RegexOption.IGNORE_CASE)
            ),
            baseConfidence = 0.89f,
            extractor = { match, _ -> mapOf("appName" to match.groupValues[1].trim()) }
        )
    )

    fun parseCommandChain(
        rawInput: String,
        customWakePhrases: List<String>,
        confirmSensitiveCommands: Boolean
    ): List<ParsedCommand> {
        val wakeResult = WakePhraseEngine.parse(rawInput, customWakePhrases)
        val normalized = wakeResult.strippedCommand.trim().trimEnd('.', '!', '?', '۔', '،', ',')
        if (normalized.isEmpty()) {
            return listOf(parseSingleNormalized(rawInput, "", wakeResult.wakeDetected, wakeResult.matchedPhrase, confirmSensitiveCommands))
        }

        val parts = CommandNumberAndSplitter.splitMultiCommand(normalized) { candidate ->
            val test = parseSingleNormalized(candidate, candidate, wakeDetected = false, matchedPhrase = null, confirmSensitiveCommands = confirmSensitiveCommands)
            test.intent != CommandIntent.UNKNOWN && test.intent != CommandIntent.UNCERTAIN
        }

        return parts.map { part ->
            val cleanedPart = part.trim().trimEnd('.', '!', '?', '۔', '،', ',')
            parseSingleNormalized(part, cleanedPart, wakeResult.wakeDetected, wakeResult.matchedPhrase, confirmSensitiveCommands)
        }
    }

    fun parseCommand(
        rawInput: String,
        customWakePhrases: List<String>,
        confirmSensitiveCommands: Boolean
    ): ParsedCommand {
        val wakeResult = WakePhraseEngine.parse(rawInput, customWakePhrases)
        val normalized = wakeResult.strippedCommand.trim().trimEnd('.', '!', '?', '۔', '،', ',')
        return parseSingleNormalized(rawInput, normalized, wakeResult.wakeDetected, wakeResult.matchedPhrase, confirmSensitiveCommands)
    }

    private fun parseSingleNormalized(
        rawSegment: String,
        normalized: String,
        wakeDetected: Boolean,
        matchedPhrase: String?,
        confirmSensitiveCommands: Boolean
    ): ParsedCommand {
        if (normalized.isEmpty()) {
            return if (wakeDetected) {
                ParsedCommand(
                    rawInput = rawSegment,
                    normalizedCommand = "",
                    intent = CommandIntent.UNCERTAIN,
                    confidence = 0.50f,
                    suggestionHint = "Wake phrase detected. Please say your command after ${matchedPhrase}."
                )
            } else {
                ParsedCommand(
                    rawInput = rawSegment,
                    normalizedCommand = "",
                    intent = CommandIntent.UNKNOWN,
                    confidence = 0.0f,
                    suggestionHint = "I didn't hear a command. Try 'Open YouTube' or 'Turn on flashlight'."
                )
            }
        }

        for (rule in rules) {
            for (pattern in rule.patterns) {
                val match = pattern.find(normalized)
                if (match != null) {
                    val args = rule.extractor(match, normalized)
                    // Some extractors (like SOUND_SET_VOLUME / DISPLAY_BRIGHTNESS_SET without number) defer to later UP/DOWN rules
                    if ((rule.intent == CommandIntent.SOUND_SET_VOLUME || rule.intent == CommandIntent.DISPLAY_BRIGHTNESS_SET) &&
                        args.isEmpty()
                    ) {
                        continue
                    }
                    val sensitive = rule.intent.isSensitiveByDefault && confirmSensitiveCommands
                    return ParsedCommand(
                        rawInput = rawSegment,
                        normalizedCommand = normalized,
                        intent = rule.intent,
                        confidence = rule.baseConfidence,
                        args = args,
                        requiresConfirmation = sensitive,
                        category = rule.category
                    )
                }
            }
        }

        val fuzzyHint = inferUncertainHint(normalized)
        return if (fuzzyHint != null) {
            ParsedCommand(
                rawInput = rawSegment,
                normalizedCommand = normalized,
                intent = CommandIntent.UNCERTAIN,
                confidence = 0.48f,
                suggestionHint = fuzzyHint
            )
        } else {
            ParsedCommand(
                rawInput = rawSegment,
                normalizedCommand = normalized,
                intent = CommandIntent.UNKNOWN,
                confidence = 0.15f,
                suggestionHint = "Command not recognized. Please repeat clearly, e.g., 'Open Chrome', 'Set volume to 40%', or 'Turn on flashlight'."
            )
        }
    }

    private fun inferUncertainHint(text: String): String? {
        val lower = text.lowercase()
        fun hasWord(vararg words: String): Boolean =
            words.any { Regex("(?<!\\p{L})${Regex.escape(it)}(?!\\p{L})").containsMatchIn(lower) }

        return when {
            hasWord("call", "phone", "dial") -> "Did you want to place a call? Say 'Call <contact name or number>'."
            hasWord("message", "sms", "whatsapp", "telegram") ->
                "Did you want to send a message? Say 'Send <name> a message saying <text>'."
            hasWord("brightness", "برائٹنس", "روشنی") ->
                "Say 'Set brightness to 50%' or 'Brightness up'."
            hasWord("volume", "والیوم", "آواز") ->
                "Say 'Set volume to 40%' or 'Volume up'."
            hasWord("remind", "reminder", "alarm", "timer") ->
                "Did you want a reminder or alarm? Say 'Remind me tomorrow' or 'Set timer for 5 minutes'."
            hasWord("search", "google", "chrome", "browser") ->
                "Did you want to search the web? Say 'Search Google for <topic>'."
            hasWord("youtube", "video", "shorts") ->
                "Did you want YouTube control? Say 'Open YouTube' or 'Search YouTube for <topic>'."
            hasWord("music", "song", "track") ->
                "Did you want music playback? Say 'Play music', 'Next song', or 'Play song <name>'."
            hasWord("note", "memory") ->
                "Did you want to save a note? Say 'Save note <your text>'."
            else -> null
        }
    }
}
