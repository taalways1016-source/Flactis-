package com.example.flactis.memory

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject

@Database(
    entities = [MemoryEntry::class, ReminderEntity::class, CommandHistoryEntity::class],
    version = 1,
    exportSchema = false
)
abstract class FlactisDatabase : RoomDatabase() {
    abstract fun memoryDao(): MemoryDao
    abstract fun reminderDao(): ReminderDao
    abstract fun commandHistoryDao(): CommandHistoryDao

    companion object {
        @Volatile
        private var INSTANCE: FlactisDatabase? = null

        fun getInstance(context: Context): FlactisDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FlactisDatabase::class.java,
                    "flactis_local.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}

class MemoryRepository(private val database: FlactisDatabase) {
    private val memoryDao = database.memoryDao()
    private val reminderDao = database.reminderDao()
    private val historyDao = database.commandHistoryDao()

    val allMemories: Flow<List<MemoryEntry>> = memoryDao.observeAllMemories()
    val allReminders: Flow<List<ReminderEntity>> = reminderDao.observeAllReminders()
    val recentCommands: Flow<List<CommandHistoryEntity>> = historyDao.observeRecentCommands()
    val frequentIntents: Flow<List<FrequentIntentStat>> = historyDao.observeFrequentIntents()

    fun searchMemories(query: String): Flow<List<MemoryEntry>> = memoryDao.searchMemories(query)

    suspend fun addMemory(
        category: MemoryCategory,
        title: String,
        content: String,
        eventDateMillis: Long? = null
    ): Long {
        return memoryDao.insertMemory(
            MemoryEntry(
                category = category.name,
                title = title.trim(),
                content = content.trim(),
                eventDateMillis = eventDateMillis
            )
        )
    }

    suspend fun updateMemory(entry: MemoryEntry) {
        memoryDao.updateMemory(entry.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteMemory(id: Long) = memoryDao.deleteMemoryById(id)

    suspend fun addReminder(reminder: ReminderEntity): Long = reminderDao.insertReminder(reminder)

    suspend fun updateReminder(reminder: ReminderEntity) = reminderDao.updateReminder(reminder)

    suspend fun deleteReminder(id: Long) = reminderDao.deleteReminderById(id)

    suspend fun getReminderById(id: Long): ReminderEntity? = reminderDao.getReminderById(id)

    suspend fun getActiveRemindersOnce(): List<ReminderEntity> = reminderDao.getActiveRemindersOnce()

    suspend fun logCommand(
        rawInput: String,
        matchedIntent: String,
        confidence: Float,
        status: String,
        responseText: String
    ) {
        historyDao.insertCommand(
            CommandHistoryEntity(
                rawInput = rawInput,
                matchedIntent = matchedIntent,
                confidence = confidence,
                status = status,
                responseText = responseText
            )
        )
    }

    suspend fun deleteCommand(id: Long) = historyDao.deleteCommandById(id)

    suspend fun clearCommandHistory() = historyDao.clearHistory()

    suspend fun exportBackupJson(): String {
        val memories = memoryDao.getAllMemoriesOnce()
        val reminders = reminderDao.getActiveRemindersOnce()
        val root = JSONObject()
        root.put("app", "FLACTIS")
        root.put("exportedAt", System.currentTimeMillis())

        val memArray = JSONArray()
        memories.forEach { m ->
            memArray.put(
                JSONObject().apply {
                    put("category", m.category)
                    put("title", m.title)
                    put("content", m.content)
                    put("isDone", m.isDone)
                    put("createdAt", m.createdAt)
                }
            )
        }
        root.put("memories", memArray)

        val remArray = JSONArray()
        reminders.forEach { r ->
            remArray.put(
                JSONObject().apply {
                    put("title", r.title)
                    put("notes", r.notes)
                    put("triggerAtMillis", r.triggerAtMillis)
                    put("repeatSchedule", r.repeatSchedule)
                    put("isAlarm", r.isAlarm)
                }
            )
        }
        root.put("reminders", remArray)
        return root.toString(2)
    }

    suspend fun importBackupJson(jsonText: String): Int {
        val root = JSONObject(jsonText)
        var imported = 0
        val memArray = root.optJSONArray("memories")
        if (memArray != null) {
            for (i in 0 until memArray.length()) {
                val obj = memArray.getJSONObject(i)
                memoryDao.insertMemory(
                    MemoryEntry(
                        category = obj.optString("category", MemoryCategory.NOTE.name),
                        title = obj.optString("title", "Imported Note"),
                        content = obj.optString("content", ""),
                        isDone = obj.optBoolean("isDone", false)
                    )
                )
                imported++
            }
        }
        val remArray = root.optJSONArray("reminders")
        if (remArray != null) {
            for (i in 0 until remArray.length()) {
                val obj = remArray.getJSONObject(i)
                reminderDao.insertReminder(
                    ReminderEntity(
                        title = obj.optString("title", "Imported Reminder"),
                        notes = obj.optString("notes", ""),
                        triggerAtMillis = obj.optLong("triggerAtMillis", System.currentTimeMillis() + 3600_000L),
                        repeatSchedule = obj.optString("repeatSchedule", RepeatSchedule.NONE.name),
                        isAlarm = obj.optBoolean("isAlarm", false)
                    )
                )
                imported++
            }
        }
        return imported
    }

    suspend fun deleteAllPersonalData() {
        memoryDao.clearAllMemories()
        reminderDao.clearAllReminders()
        historyDao.clearHistory()
    }
}
