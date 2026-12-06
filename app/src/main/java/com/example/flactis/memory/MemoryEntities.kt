package com.example.flactis.memory

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class MemoryCategory(val label: String) {
    NOTE("Note"),
    TASK("Task"),
    BIRTHDAY("Birthday"),
    IMPORTANT_DATE("Important Date"),
    ROUTINE("Routine"),
    PREFERENCE("Preference"),
    SHORTCUT("Shortcut")
}

@Entity(tableName = "memory_entries")
data class MemoryEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: String,
    val title: String,
    val content: String,
    val eventDateMillis: Long? = null,
    val isDone: Boolean = false,
    val usageCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

enum class RepeatSchedule(val label: String) {
    NONE("Once"),
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly")
}

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val notes: String = "",
    val triggerAtMillis: Long,
    val repeatSchedule: String = RepeatSchedule.NONE.name,
    val isAlarm: Boolean = false,
    val isEnabled: Boolean = true,
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "command_history")
data class CommandHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val rawInput: String,
    val matchedIntent: String,
    val confidence: Float,
    val status: String,
    val responseText: String,
    val timestamp: Long = System.currentTimeMillis()
)
