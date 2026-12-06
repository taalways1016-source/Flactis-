package com.example.flactis.commands

import org.json.JSONArray
import org.json.JSONObject

data class SmartRoutine(
    val id: String,
    val name: String,
    val voiceTrigger: String,
    val description: String,
    val commands: List<String>,
    val isBuiltIn: Boolean = false
)

object RoutinesRegistry {
    val builtInRoutines: List<SmartRoutine> = listOf(
        SmartRoutine(
            id = "routine_good_morning",
            name = "Good Morning",
            voiceTrigger = "good morning",
            description = "Set media volume 60%, disable DND, announce time & battery status",
            commands = listOf(
                "set media volume to 60 percent",
                "turn off do not disturb",
                "what time is it",
                "battery status"
            ),
            isBuiltIn = true
        ),
        SmartRoutine(
            id = "routine_sleep_mode",
            name = "Sleep Mode",
            voiceTrigger = "sleep mode",
            description = "Dim brightness to 15%, enable Do Not Disturb, enable Dark Mode & pause music",
            commands = listOf(
                "set brightness to 15 percent",
                "turn on do not disturb",
                "turn on dark mode",
                "pause music"
            ),
            isBuiltIn = true
        ),
        SmartRoutine(
            id = "routine_driving_mode",
            name = "Driving Mode",
            voiceTrigger = "driving mode",
            description = "Set media volume 85%, disable DND & open Google Maps",
            commands = listOf(
                "set media volume to 85 percent",
                "turn off do not disturb",
                "open google maps"
            ),
            isBuiltIn = true
        )
    )

    fun parseCustomRoutines(jsonStr: String): List<SmartRoutine> {
        if (jsonStr.isBlank() || jsonStr == "[]") return emptyList()
        return runCatching {
            val arr = JSONArray(jsonStr)
            (0 until arr.length()).map { idx ->
                val obj = arr.getJSONObject(idx)
                val cmdsJson = obj.optJSONArray("commands") ?: JSONArray()
                val cmds = (0 until cmdsJson.length()).mapNotNull { cIdx ->
                    cmdsJson.optString(cIdx).trim().takeIf { it.isNotEmpty() }
                }
                SmartRoutine(
                    id = obj.optString("id", "custom_$idx"),
                    name = obj.optString("name", "Custom Routine"),
                    voiceTrigger = obj.optString("voiceTrigger", "").ifBlank { obj.optString("name", "routine").lowercase() },
                    description = obj.optString("description", "${cmds.size} actions"),
                    commands = cmds,
                    isBuiltIn = false
                )
            }
        }.getOrDefault(emptyList())
    }

    fun toJsonString(routines: List<SmartRoutine>): String {
        val arr = JSONArray()
        routines.filter { !it.isBuiltIn }.forEach { r ->
            val obj = JSONObject().apply {
                put("id", r.id)
                put("name", r.name)
                put("voiceTrigger", r.voiceTrigger)
                put("description", r.description)
                put("commands", JSONArray(r.commands))
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    fun findRoutineByQuery(query: String, customRoutines: List<SmartRoutine>): SmartRoutine? {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return null
        val all = builtInRoutines + customRoutines
        return all.firstOrNull {
            it.name.lowercase() == q ||
                it.voiceTrigger.lowercase() == q ||
                q.contains(it.name.lowercase()) ||
                q.contains(it.voiceTrigger.lowercase())
        }
    }
}
