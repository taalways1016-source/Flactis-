package com.example.flactis.memory

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MemoryDao {
    @Query("SELECT * FROM memory_entries ORDER BY updatedAt DESC")
    fun observeAllMemories(): Flow<List<MemoryEntry>>

    @Query("SELECT * FROM memory_entries WHERE category = :category ORDER BY updatedAt DESC")
    fun observeMemoriesByCategory(category: String): Flow<List<MemoryEntry>>

    @Query("SELECT * FROM memory_entries WHERE title LIKE '%' || :query || '%' OR content LIKE '%' || :query || '%' ORDER BY updatedAt DESC")
    fun searchMemories(query: String): Flow<List<MemoryEntry>>

    @Query("SELECT * FROM memory_entries")
    suspend fun getAllMemoriesOnce(): List<MemoryEntry>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMemory(entry: MemoryEntry): Long

    @Update
    suspend fun updateMemory(entry: MemoryEntry)

    @Query("DELETE FROM memory_entries WHERE id = :id")
    suspend fun deleteMemoryById(id: Long)

    @Query("DELETE FROM memory_entries")
    suspend fun clearAllMemories()
}

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminders ORDER BY triggerAtMillis ASC")
    fun observeAllReminders(): Flow<List<ReminderEntity>>

    @Query("SELECT * FROM reminders WHERE isEnabled = 1 AND isCompleted = 0 ORDER BY triggerAtMillis ASC")
    suspend fun getActiveRemindersOnce(): List<ReminderEntity>

    @Query("SELECT * FROM reminders WHERE id = :id LIMIT 1")
    suspend fun getReminderById(id: Long): ReminderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReminder(reminder: ReminderEntity): Long

    @Update
    suspend fun updateReminder(reminder: ReminderEntity)

    @Query("DELETE FROM reminders WHERE id = :id")
    suspend fun deleteReminderById(id: Long)

    @Query("DELETE FROM reminders")
    suspend fun clearAllReminders()
}

@Dao
interface CommandHistoryDao {
    @Query("SELECT * FROM command_history ORDER BY timestamp DESC LIMIT 100")
    fun observeRecentCommands(): Flow<List<CommandHistoryEntity>>

    @Query("SELECT matchedIntent, COUNT(*) as count FROM command_history WHERE status = 'EXECUTED' GROUP BY matchedIntent ORDER BY count DESC LIMIT 8")
    fun observeFrequentIntents(): Flow<List<FrequentIntentStat>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCommand(entry: CommandHistoryEntity): Long

    @Query("DELETE FROM command_history WHERE id = :id")
    suspend fun deleteCommandById(id: Long)

    @Query("DELETE FROM command_history")
    suspend fun clearHistory()
}

data class FrequentIntentStat(
    val matchedIntent: String,
    val count: Int
)
