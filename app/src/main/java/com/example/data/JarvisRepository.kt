package com.example.data

import com.example.core.AssistantConfig
import com.example.core.ChatMessage
import com.example.core.ChatRole
import com.example.core.CommandStat
import com.example.core.GeminiModelOption
import com.example.core.LanguageMode
import com.example.core.MemoryCategory
import com.example.core.MemoryItem
import com.example.core.SecretScrubber
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class JarvisRepository(
    private val database: JarvisDatabase
) {
    private val chatDao = database.chatMessageDao()
    private val memoryDao = database.memoryDao()
    private val commandDao = database.commandUsageDao()
    private val configDao = database.assistantConfigDao()

    val messages: Flow<List<ChatMessage>> = chatDao.observeAll().map { list ->
        list.map { it.toDomain() }
    }

    val memories: Flow<List<MemoryItem>> = memoryDao.observeAll().map { list ->
        list.map { it.toDomain() }
    }

    val commandStats: Flow<List<CommandStat>> = commandDao.observeTop().map { list ->
        list.map {
            CommandStat(
                id = it.id,
                commandText = it.commandText,
                usageCount = it.usageCount,
                lastUsedAt = it.lastUsedAt
            )
        }
    }

    val config: Flow<AssistantConfig> = configDao.observeConfig().map { entity ->
        if (entity == null) {
            AssistantConfig()
        } else {
            AssistantConfig(
                selectedModel = GeminiModelOption.entries.firstOrNull {
                    it.modelId == entity.selectedModelId
                } ?: GeminiModelOption.HYDROGEN,
                languageMode = LanguageMode.entries.firstOrNull {
                    it.code == entity.languageCode
                } ?: LanguageMode.TELUGU,
                speechRate = entity.speechRate.coerceIn(0.6f, 1.8f),
                speechPitch = entity.speechPitch.coerceIn(0.7f, 1.4f),
                autoSpeakEnabled = entity.autoSpeakEnabled,
                handsFreeEnabled = entity.handsFreeEnabled,
                contextWindowSize = entity.contextWindowSize.coerceIn(4, 20)
            )
        }
    }

    suspend fun saveMessage(message: ChatMessage): Long {
        val safeText = SecretScrubber.redactCredentials(message.text)
        return chatDao.insert(
            ChatMessageEntity(
                role = message.role.name,
                text = safeText,
                timestamp = message.timestamp,
                languageTag = message.languageTag,
                modelUsed = message.modelUsed,
                isError = message.isError,
                isSampleAi = message.isSampleAi
            )
        )
    }

    suspend fun clearConversationHistory() {
        chatDao.clearAll()
    }

    suspend fun saveMemory(item: MemoryItem): Result<Long> {
        if (SecretScrubber.containsCredential(item.title) || SecretScrubber.containsCredential(item.content)) {
            return Result.failure(SecurityException("Credential detected"))
        }
        val now = System.currentTimeMillis()
        val id = memoryDao.insert(
            MemoryEntity(
                id = item.id,
                category = item.category.name,
                title = item.title.trim(),
                content = item.content.trim(),
                isApproved = item.isApproved,
                isSensitive = item.isSensitive,
                createdAt = if (item.id == 0L) now else item.createdAt,
                updatedAt = now
            )
        )
        return Result.success(id)
    }

    suspend fun updateMemory(item: MemoryItem): Result<Unit> {
        if (SecretScrubber.containsCredential(item.title) || SecretScrubber.containsCredential(item.content)) {
            return Result.failure(SecurityException("Credential detected"))
        }
        memoryDao.update(
            MemoryEntity(
                id = item.id,
                category = item.category.name,
                title = item.title.trim(),
                content = item.content.trim(),
                isApproved = item.isApproved,
                isSensitive = item.isSensitive,
                createdAt = item.createdAt,
                updatedAt = System.currentTimeMillis()
            )
        )
        return Result.success(Unit)
    }

    suspend fun deleteMemory(id: Long) {
        memoryDao.deleteById(id)
    }

    suspend fun recordCommandUsage(rawCommand: String) {
        val cleaned = SecretScrubber.redactCredentials(rawCommand.trim())
        if (cleaned.length < 2 || cleaned.length > 80) return
        val key = cleaned.lowercase()
        val now = System.currentTimeMillis()
        val existing = commandDao.findByKey(key)
        if (existing != null) {
            commandDao.update(
                existing.copy(
                    usageCount = existing.usageCount + 1,
                    lastUsedAt = now
                )
            )
        } else {
            commandDao.insert(
                CommandUsageEntity(
                    normalizedKey = key,
                    commandText = cleaned,
                    usageCount = 1,
                    lastUsedAt = now
                )
            )
        }
    }

    suspend fun saveConfig(config: AssistantConfig) {
        configDao.upsert(
            AssistantConfigEntity(
                id = 1,
                selectedModelId = config.selectedModel.modelId,
                languageCode = config.languageMode.code,
                speechRate = config.speechRate,
                speechPitch = config.speechPitch,
                autoSpeakEnabled = config.autoSpeakEnabled,
                handsFreeEnabled = config.handsFreeEnabled,
                contextWindowSize = config.contextWindowSize
            )
        )
    }

    suspend fun buildPrivacyMinimizedContext(windowSize: Int): Pair<List<ChatMessage>, List<MemoryItem>> {
        val recentTurns = chatDao.getRecent(windowSize.coerceIn(4, 20))
            .reversed()
            .filter { !it.isError }
            .map { it.toDomain() }

        val safeMemories = memoryDao.getApprovedRecent(limit = 6)
            .filter { !it.isSensitive }
            .map { it.toDomain() }

        return recentTurns to safeMemories
    }

    suspend fun ensureDefaultMemoriesSeeded() {
        val existing = memoryDao.getApprovedRecent(1)
        if (existing.isEmpty()) {
            val now = System.currentTimeMillis()
            memoryDao.insert(
                MemoryEntity(
                    category = MemoryCategory.LANGUAGE.name,
                    title = "Default Assistant Language",
                    content = "Telugu (తెలుగు) first, understands English and Tenglish mixed commands.",
                    isApproved = true,
                    isSensitive = false,
                    createdAt = now,
                    updatedAt = now
                )
            )
            memoryDao.insert(
                MemoryEntity(
                    category = MemoryCategory.PREFERENCE.name,
                    title = "Addressing Preference",
                    content = "Always address the user respectfully as సర్ (Sir).",
                    isApproved = true,
                    isSensitive = false,
                    createdAt = now,
                    updatedAt = now
                )
            )
            memoryDao.insert(
                MemoryEntity(
                    category = MemoryCategory.CONFIG.name,
                    title = "Target Device Profile",
                    content = "Optimized for Vivo X200 Pro OLED display and Android native voice engines.",
                    isApproved = true,
                    isSensitive = false,
                    createdAt = now,
                    updatedAt = now
                )
            )
        }
    }

    private fun ChatMessageEntity.toDomain(): ChatMessage {
        return ChatMessage(
            id = id,
            role = runCatching { ChatRole.valueOf(role) }.getOrDefault(ChatRole.ASSISTANT),
            text = text,
            timestamp = timestamp,
            languageTag = languageTag,
            modelUsed = modelUsed,
            isStreaming = false,
            isError = isError,
            isSampleAi = isSampleAi
        )
    }

    private fun MemoryEntity.toDomain(): MemoryItem {
        return MemoryItem(
            id = id,
            category = runCatching { MemoryCategory.valueOf(category) }.getOrDefault(MemoryCategory.NOTE),
            title = title,
            content = content,
            isApproved = isApproved,
            isSensitive = isSensitive,
            createdAt = createdAt,
            updatedAt = updatedAt
        )
    }
}
