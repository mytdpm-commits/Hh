package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val role: String,
    val text: String,
    val timestamp: Long,
    val languageTag: String,
    val modelUsed: String,
    val isError: Boolean,
    val isSampleAi: Boolean
)

@Entity(tableName = "memories")
data class MemoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val category: String,
    val title: String,
    val content: String,
    val isApproved: Boolean,
    val isSensitive: Boolean,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(tableName = "command_usage")
data class CommandUsageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val normalizedKey: String,
    val commandText: String,
    val usageCount: Int,
    val lastUsedAt: Long
)

@Entity(tableName = "assistant_config")
data class AssistantConfigEntity(
    @PrimaryKey val id: Int = 1,
    val selectedModelId: String,
    val languageCode: String,
    val speechRate: Float,
    val speechPitch: Float,
    val autoSpeakEnabled: Boolean,
    val handsFreeEnabled: Boolean,
    val contextWindowSize: Int
)

@Dao
interface ChatMessageDao {
    @Query("SELECT * FROM chat_messages ORDER BY timestamp ASC, id ASC")
    fun observeAll(): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages ORDER BY timestamp DESC, id DESC LIMIT :limit")
    suspend fun getRecent(limit: Int): List<ChatMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: ChatMessageEntity): Long

    @Query("DELETE FROM chat_messages")
    suspend fun clearAll()
}

@Dao
interface MemoryDao {
    @Query("SELECT * FROM memories ORDER BY updatedAt DESC, id DESC")
    fun observeAll(): Flow<List<MemoryEntity>>

    @Query("SELECT * FROM memories WHERE isApproved = 1 ORDER BY updatedAt DESC LIMIT :limit")
    suspend fun getApprovedRecent(limit: Int): List<MemoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: MemoryEntity): Long

    @Update
    suspend fun update(entity: MemoryEntity)

    @Query("DELETE FROM memories WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface CommandUsageDao {
    @Query("SELECT * FROM command_usage ORDER BY usageCount DESC, lastUsedAt DESC LIMIT 12")
    fun observeTop(): Flow<List<CommandUsageEntity>>

    @Query("SELECT * FROM command_usage WHERE normalizedKey = :key LIMIT 1")
    suspend fun findByKey(key: String): CommandUsageEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: CommandUsageEntity)

    @Update
    suspend fun update(entity: CommandUsageEntity)

    @Query("DELETE FROM command_usage")
    suspend fun clearAll()
}

@Dao
interface AssistantConfigDao {
    @Query("SELECT * FROM assistant_config WHERE id = 1 LIMIT 1")
    fun observeConfig(): Flow<AssistantConfigEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: AssistantConfigEntity)
}

@Database(
    entities = [
        ChatMessageEntity::class,
        MemoryEntity::class,
        CommandUsageEntity::class,
        AssistantConfigEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class JarvisDatabase : RoomDatabase() {
    abstract fun chatMessageDao(): ChatMessageDao
    abstract fun memoryDao(): MemoryDao
    abstract fun commandUsageDao(): CommandUsageDao
    abstract fun assistantConfigDao(): AssistantConfigDao

    companion object {
        @Volatile
        private var INSTANCE: JarvisDatabase? = null

        fun getInstance(context: Context): JarvisDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    JarvisDatabase::class.java,
                    "jarvis_local_memory.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
