package com.example.flactis.security

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

object FlactisSecurityManager {
    private val secureRandom = SecureRandom()

    fun generateSalt(): String {
        val bytes = ByteArray(16)
        secureRandom.nextBytes(bytes)
        return Base64.getEncoder().encodeToString(bytes)
    }

    fun hashPin(pin: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val input = "$salt:$pin".toByteArray(Charsets.UTF_8)
        val hashed = digest.digest(input)
        return Base64.getEncoder().encodeToString(hashed)
    }

    fun verifyPin(candidatePin: String, storedHash: String, storedSalt: String): Boolean {
        if (storedHash.isBlank() || storedSalt.isBlank()) return false
        val candidateHash = hashPin(candidatePin, storedSalt)
        return MessageDigest.isEqual(
            candidateHash.toByteArray(Charsets.UTF_8),
            storedHash.toByteArray(Charsets.UTF_8)
        )
    }

    fun verifyVoicePassphrase(spokenText: String, enrolledPhrase: String): Boolean {
        val normalizedSpoken = spokenText.lowercase().replace(Regex("[^a-z0-9 ]"), "").trim()
        val normalizedEnrolled = enrolledPhrase.lowercase().replace(Regex("[^a-z0-9 ]"), "").trim()
        if (normalizedEnrolled.isEmpty()) return false
        return normalizedSpoken.contains(normalizedEnrolled) ||
            tokenOverlapRatio(normalizedSpoken, normalizedEnrolled) >= 0.75f
    }

    private fun tokenOverlapRatio(a: String, b: String): Float {
        val aTokens = a.split(Regex("\\s+")).filter { it.isNotEmpty() }.toSet()
        val bTokens = b.split(Regex("\\s+")).filter { it.isNotEmpty() }.toSet()
        if (bTokens.isEmpty()) return 0f
        val matches = bTokens.count { it in aTokens }
        return matches.toFloat() / bTokens.size.toFloat()
    }

    val allGuestActionCapabilities: List<Pair<String, String>> = listOf(
        "OPEN_APP" to "Open Installed Apps",
        "FLASHLIGHT" to "Toggle Flashlight",
        "TIME_DATE" to "Check Time & Date",
        "WEATHER_SHORTCUT" to "Open Weather",
        "MEDIA_PLAYBACK" to "Control Music Playback",
        "SEARCH_WEB" to "Browser Search",
        "PHONE_CALLS" to "Place Phone Calls",
        "MESSAGING" to "Send Messages / SMS",
        "MEMORY_READ_WRITE" to "Notes & Reminders",
        "SETTINGS_CHANGE" to "Modify Device Settings"
    )
}
