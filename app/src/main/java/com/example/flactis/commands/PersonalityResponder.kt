package com.example.flactis.commands

import com.example.flactis.core.FlactisLanguage

enum class PersonalityMode(val label: String) {
    FRIENDLY("Friendly"),
    FUNNY("Funny"),
    BALANCED("Balanced")
}

object PersonalityResponder {

    fun containsUrduScript(text: String): Boolean =
        text.any { ch -> ch in '\u0600'..'\u06FF' }

    fun containsRomanUrduHints(text: String): Boolean {
        val lower = text.lowercase()
        val hints = listOf(
            "karo", "kar do", "kardo", "kholo", "bhejo", "jalao", "bujhao",
            "waqt", "mausam", "gaana", "yaad", "barhao", "kam", "roshni", "awaaz", "awaz", "mera", "meri"
        )
        return hints.any { Regex("(?<!\\p{L})${Regex.escape(it)}(?!\\p{L})").containsMatchIn(lower) }
    }

    fun detectResponseLanguage(input: String, selected: FlactisLanguage): FlactisLanguage {
        return when (selected) {
            FlactisLanguage.URDU -> FlactisLanguage.URDU
            FlactisLanguage.ENGLISH -> FlactisLanguage.ENGLISH
            FlactisLanguage.AUTO -> {
                if (containsUrduScript(input) || containsRomanUrduHints(input)) FlactisLanguage.URDU
                else FlactisLanguage.ENGLISH
            }
        }
    }

    fun formatResponse(
        intent: CommandIntent,
        rawDetail: String,
        success: Boolean,
        personality: PersonalityMode,
        language: FlactisLanguage,
        args: Map<String, String> = emptyMap()
    ): String {
        if (!success) {
            return if (language == FlactisLanguage.URDU) {
                when (personality) {
                    PersonalityMode.FRIENDLY -> "معاف کیجیے، میں یہ کام مکمل نہیں کر سکا: $rawDetail"
                    PersonalityMode.FUNNY -> "اوہو! فون تھوڑا ضدی ہو رہا ہے — $rawDetail"
                    PersonalityMode.BALANCED -> "مسئلہ پیش آیا: $rawDetail"
                }
            } else {
                when (personality) {
                    PersonalityMode.FRIENDLY -> "I couldn't complete that just yet: $rawDetail"
                    PersonalityMode.FUNNY -> "Plot twist—your phone hesitated on that one! $rawDetail"
                    PersonalityMode.BALANCED -> rawDetail
                }
            }
        }

        if (language == FlactisLanguage.URDU) {
            val urduCore = translateSuccessToUrdu(intent, rawDetail, args)
            return when (personality) {
                PersonalityMode.FRIENDLY -> "بالکل! $urduCore"
                PersonalityMode.FUNNY -> "حاضر جناب! $urduCore — فلیکٹس ہمیشہ تیار ہے۔"
                PersonalityMode.BALANCED -> urduCore
            }
        }

        return when (personality) {
            PersonalityMode.FRIENDLY -> when (intent) {
                CommandIntent.OPEN_APP, CommandIntent.YOUTUBE_OPEN, CommandIntent.BROWSER_OPEN_CHROME ->
                    "Sure thing! $rawDetail"
                CommandIntent.FLASHLIGHT_ON, CommandIntent.FLASHLIGHT_OFF, CommandIntent.FLASHLIGHT_TOGGLE ->
                    "Got it! $rawDetail"
                else -> rawDetail
            }
            PersonalityMode.FUNNY -> when (intent) {
                CommandIntent.FLASHLIGHT_ON -> "Let there be light! $rawDetail"
                CommandIntent.FLASHLIGHT_OFF -> "Back to stealth mode. $rawDetail"
                CommandIntent.BATTERY_STATUS -> "Fuel check complete: $rawDetail"
                CommandIntent.TIME_DATE -> "According to my local crystal watch, $rawDetail"
                else -> "$rawDetail Smooth as always."
            }
            PersonalityMode.BALANCED -> rawDetail
        }
    }

    private fun translateSuccessToUrdu(
        intent: CommandIntent,
        fallbackEnglish: String,
        args: Map<String, String>
    ): String {
        return when (intent) {
            CommandIntent.FLASHLIGHT_ON -> "ٹارچ آن کر دی گئی ہے۔"
            CommandIntent.FLASHLIGHT_OFF -> "ٹارچ بند کر دی گئی ہے۔"
            CommandIntent.FLASHLIGHT_TOGGLE -> "ٹارچ کی حالت تبدیل کر دی گئی ہے۔"
            CommandIntent.YOUTUBE_OPEN -> "یوٹیوب کھولا جا رہا ہے۔"
            CommandIntent.BROWSER_OPEN_CHROME -> "کروم براؤزر کھولا جا رہا ہے۔"
            CommandIntent.VOLUME_UP -> "آواز بڑھا دی گئی ہے۔"
            CommandIntent.VOLUME_DOWN -> "آواز کم کر دی گئی ہے۔"
            CommandIntent.VOLUME_MUTE -> "آواز میوٹ کر دی گئی ہے۔"
            CommandIntent.SOUND_SET_VOLUME -> {
                val pct = args["percent"] ?: ""
                if (pct.isNotBlank()) "آواز $pct فیصد پر سیٹ کر دی گئی ہے۔ ($fallbackEnglish)" else fallbackEnglish
            }
            CommandIntent.DISPLAY_BRIGHTNESS_SET -> {
                val pct = args["percent"] ?: ""
                if (pct.isNotBlank()) "اسکرین کی روشنی $pct فیصد پر سیٹ کر دی گئی ہے۔" else fallbackEnglish
            }
            CommandIntent.DISPLAY_BRIGHTNESS_ADJUST -> "اسکرین کی روشنی تبدیل کر دی گئی ہے۔ ($fallbackEnglish)"
            CommandIntent.DISPLAY_DARK_MODE -> "ڈارک موڈ سیٹنگ اپ ڈیٹ کر دی گئی ہے۔"
            CommandIntent.SOUND_SILENT_MODE -> "فون سائلنٹ موڈ پر کر دیا گیا ہے۔"
            CommandIntent.SOUND_VIBRATE_MODE -> "فون وائبریٹ موڈ پر کر دیا گیا ہے۔"
            CommandIntent.SOUND_DND -> "ڈو ناٹ ڈسٹرب سیٹنگ اپ ڈیٹ کر دی گئی ہے۔"
            CommandIntent.SETTINGS_WIFI -> "وائی فائی پینل کھول دیا گیا ہے۔"
            CommandIntent.SETTINGS_BLUETOOTH -> "بلوٹوتھ سیٹنگز کھول دی گئی ہیں۔"
            CommandIntent.CAMERA_OPEN, CommandIntent.CAMERA_TAKE_PHOTO -> "کیمرہ کھولا جا رہا ہے۔"
            CommandIntent.DEVICE_SCREENSHOT -> "اسکرین شاٹ لے لیا گیا ہے۔"
            CommandIntent.DEVICE_LOCK_SCREEN -> "اسکرین لاک کر دی گئی ہے۔"
            CommandIntent.LOCK_ASSISTANT -> "فلیکٹس لاک کر دیا گیا ہے۔"
            CommandIntent.STOP_SPEAKING -> "آواز بند کر دی گئی ہے۔"
            else -> fallbackEnglish
        }
    }
}
