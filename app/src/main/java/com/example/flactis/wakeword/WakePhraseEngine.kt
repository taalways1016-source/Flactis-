package com.example.flactis.wakeword

data class WakeParseResult(
    val wakeDetected: Boolean,
    val matchedPhrase: String?,
    val strippedCommand: String
)

object WakePhraseEngine {
    private val builtInVariations = listOf(
        "hey flactis",
        "hi flactis",
        "hey flactus",
        "hi flactus",
        "hey flactes",
        "hi flactes",
        "flactis",
        "flactus"
    )

    fun parse(rawInput: String, customPhrases: List<String>): WakeParseResult {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return WakeParseResult(false, null, "")
        val lower = trimmed.lowercase()

        val allPhrases = (customPhrases.map { it.trim().lowercase() } + builtInVariations)
            .filter { it.isNotEmpty() }
            .distinct()
            .sortedByDescending { it.length }

        for (phrase in allPhrases) {
            if (lower == phrase) {
                return WakeParseResult(true, phrase, "")
            }
            val regex = Regex("^${Regex.escape(phrase)}[,:;\\s]+(.+)$", RegexOption.IGNORE_CASE)
            val match = regex.find(trimmed)
            if (match != null) {
                return WakeParseResult(
                    wakeDetected = true,
                    matchedPhrase = phrase,
                    strippedCommand = match.groupValues[1].trim()
                )
            }
        }

        // Also check Urdu transliterated / script wake phrases
        val urduWake = listOf("ہیلو فلیکٹس", "ہائے فلیکٹس", "فلیکٹس")
        for (phrase in urduWake) {
            if (trimmed.startsWith(phrase)) {
                val remainder = trimmed.removePrefix(phrase).trim(' ', ',', '،', ':')
                return WakeParseResult(true, phrase, remainder)
            }
        }

        return WakeParseResult(false, null, trimmed)
    }
}
