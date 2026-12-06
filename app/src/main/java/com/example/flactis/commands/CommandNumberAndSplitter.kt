package com.example.flactis.commands

object CommandNumberAndSplitter {

    private val numberWords = mapOf(
        "zero" to 0, "mute" to 0, "band" to 0,
        "low" to 20, "minimum" to 10, "min" to 10,
        "quarter" to 25, "čauthai" to 25,
        "half" to 50, "halfway" to 50, "aadhi" to 50, "aadha" to 50, "آدھی" to 50, "آدھا" to 50, "نصف" to 50,
        "full" to 100, "max" to 100, "maximum" to 100, "مکمل" to 100, "پوری" to 100, "تیز" to 100,
        "ten" to 10, "twenty" to 20, "thirty" to 30, "forty" to 40, "fifty" to 50,
        "sixty" to 60, "seventy" to 70, "eighty" to 80, "ninety" to 90, "hundred" to 100,
        "دس" to 10, "بیس" to 20, "تیس" to 30, "چالیس" to 40, "پچاس" to 50,
        "ساٹھ" to 60, "ستر" to 70, "اسی" to 80, "نوے" to 90, "سو" to 100
    )

    fun extractPercent(text: String): Int? {
        val digitMatch = Regex("(\\d{1,3})\\s*(?:%|percent|فیصد|فی صد)?").find(text)
        if (digitMatch != null) {
            val v = digitMatch.groupValues[1].toIntOrNull()
            if (v != null && v in 0..100) return v
        }
        val lower = text.lowercase()
        for ((word, value) in numberWords) {
            val isAscii = word.all { it.code < 128 }
            val matched = if (isAscii) {
                Regex("(?<!\\p{L})${Regex.escape(word)}(?!\\p{L})").containsMatchIn(lower)
            } else {
                text.contains(word)
            }
            if (matched) return value
        }
        return null
    }

    fun extractTimeoutSeconds(text: String): Int? {
        val match = Regex("(\\d+)\\s*(seconds?|secs?|minutes?|mins?|s|m|منٹ|سیکنڈ)", RegexOption.IGNORE_CASE).find(text)
            ?: return null
        val num = match.groupValues[1].toIntOrNull() ?: return null
        val unit = match.groupValues[2].lowercase()
        return if (unit.startsWith("m") || unit == "منٹ") (num * 60).coerceIn(15, 1800)
        else num.coerceIn(15, 1800)
    }

    fun splitMultiCommand(
        cleanedInput: String,
        canParseAsKnownIntent: (String) -> Boolean
    ): List<String> {
        val trimmed = cleanedInput.trim()
        if (trimmed.isEmpty()) return emptyList()

        // Step 1: Never split message/search/reminder/note body phrases blindly unless explicit semicolon or multi-sentence stop
        val protectedPrefixes = listOf(
            "send ", "write ", "compose ", "message ", "whatsapp ", "telegram ",
            "search google", "search youtube", "google ", "remind me", "save note", "take note", "share "
        )
        val lower = trimmed.lowercase()
        if (protectedPrefixes.any { lower.startsWith(it) } &&
            !trimmed.contains(";") &&
            !trimmed.contains(" and then ", ignoreCase = true) &&
            !trimmed.contains(" then ", ignoreCase = true)
        ) {
            return listOf(trimmed)
        }

        // Step 2: Split on strong delimiters first (, ; ۔ then "and then" "پھر")
        val primaryParts = trimmed
            .split(Regex("\\s*(?:;|,|۔|\\bthen\\b|\\band then\\b|پھر)\\s*", RegexOption.IGNORE_CASE))
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        // Step 3: For each part, attempt splitting on " and " or " اور " ONLY if ALL resulting sub-parts parse as valid intents
        val finalParts = mutableListOf<String>()
        for (part in primaryParts) {
            val andCandidates = part
                .split(Regex("\\s+(?:and|اور)\\s+", RegexOption.IGNORE_CASE))
                .map { it.trim() }
                .filter { it.isNotEmpty() }

            if (andCandidates.size > 1 && andCandidates.all { canParseAsKnownIntent(it) }) {
                finalParts += andCandidates
            } else {
                finalParts += part
            }
        }
        return finalParts
    }
}
