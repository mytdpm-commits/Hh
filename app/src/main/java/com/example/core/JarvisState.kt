package com.example.core

import androidx.compose.runtime.Immutable

enum class JarvisVisualState(
    val labelEn: String,
    val labelTe: String
) {
    IDLE("READY", "సిద్ధం"),
    LISTENING("LISTENING", "వింటున్నాను"),
    THINKING("THINKING", "ఆలోచిస్తున్నాను"),
    SPEAKING("SPEAKING", "మాట్లాడుతున్నాను"),
    ERROR("ERROR", "సమస్య ఏర్పడింది")
}

enum class JarvisTab(
    val route: String,
    val labelEn: String,
    val labelTe: String
) {
    HUD("hud", "HUD", "డాష్‌బోర్డ్"),
    MEMORY("memory", "Memory", "మెమరీ"),
    COMMANDS("commands", "Commands", "ఆదేశాలు"),
    SETTINGS("settings", "Settings", "సెట్టింగ్స్")
}

enum class LanguageMode(
    val code: String,
    val sttLocale: String,
    val labelEn: String,
    val labelTe: String
) {
    TELUGU("te-IN", "te-IN", "Telugu", "తెలుగు"),
    ENGLISH("en-IN", "en-IN", "English", "ఇంగ్లీష్"),
    MIXED("te-en", "te-IN", "Telugu + English", "తెలుగు-ఇంగ్లీష్")
}

enum class GeminiModelOption(
    val modelId: String,
    val displayName: String,
    val descriptionTe: String
) {
    HYDROGEN(
        modelId = "gemini-4-hydrogen",
        displayName = "Gemini Hydrogen",
        descriptionTe = "ప్రధాన మోడల్ — స్పష్టమైన తెలుగు సమాధానాలు"
    ),
    FLASH_LITE(
        modelId = "gemini-3.5-flash-lite",
        displayName = "Gemini Flash-Lite",
        descriptionTe = "వేగవంతమైన మోడల్ — త్వరిత సమాధానాల కోసం"
    )
}

enum class MemoryCategory(
    val labelEn: String,
    val labelTe: String
) {
    PREFERENCE("Preference", "ఇష్టాలు"),
    LANGUAGE("Language", "భాష"),
    REMINDER("Reminder", "రిమైండర్లు"),
    CONFIG("Config", "సెట్టింగ్స్"),
    NOTE("Note", "నోట్స్")
}

enum class ChatRole {
    USER,
    ASSISTANT,
    SYSTEM
}

enum class AiConnectionStatus(
    val labelEn: String,
    val labelTe: String
) {
    SAMPLE_MODE("SAMPLE AI", "నమూనా మోడ్"),
    OFFLINE("OFFLINE", "ఆఫ్‌లైన్"),
    ERROR("ISSUE", "సమస్య")
}

@Immutable
data class ChatMessage(
    val id: Long = 0L,
    val role: ChatRole,
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val languageTag: String = "te-IN",
    val modelUsed: String = "",
    val isStreaming: Boolean = false,
    val isError: Boolean = false,
    val isSampleAi: Boolean = false
)

@Immutable
data class MemoryItem(
    val id: Long = 0L,
    val category: MemoryCategory,
    val title: String,
    val content: String,
    val isApproved: Boolean = true,
    val isSensitive: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Immutable
data class CommandStat(
    val id: Long = 0L,
    val commandText: String,
    val usageCount: Int,
    val lastUsedAt: Long
)

@Immutable
data class AssistantConfig(
    val selectedModel: GeminiModelOption = GeminiModelOption.HYDROGEN,
    val languageMode: LanguageMode = LanguageMode.TELUGU,
    val speechRate: Float = 1.0f,
    val speechPitch: Float = 1.0f,
    val autoSpeakEnabled: Boolean = true,
    val handsFreeEnabled: Boolean = false,
    val contextWindowSize: Int = 8
)

@Immutable
data class PendingMemoryProposal(
    val category: MemoryCategory,
    val title: String,
    val content: String,
    val isSensitive: Boolean
)

@Immutable
data class DiagnosticSnapshot(
    val isOnline: Boolean = true,
    val hasMicPermission: Boolean = false,
    val isSpeechAvailable: Boolean = true,
    val isTtsReady: Boolean = false,
    val isTeluguVoiceAvailable: Boolean = false,
    val ttsStatusMessage: String = "TTS సిద్ధమవుతోంది…",
    val firebaseEnabled: Boolean = false
)

@Immutable
data class JarvisUiState(
    val currentTab: JarvisTab = JarvisTab.HUD,
    val visualState: JarvisVisualState = JarvisVisualState.IDLE,
    val aiStatus: AiConnectionStatus = AiConnectionStatus.SAMPLE_MODE,
    val currentDateText: String = "",
    val currentTimeText: String = "",
    val partialTranscript: String = "",
    val audioLevel: Float = 0f,
    val textInput: String = "",
    val messages: List<ChatMessage> = emptyList(),
    val memories: List<MemoryItem> = emptyList(),
    val commandStats: List<CommandStat> = emptyList(),
    val config: AssistantConfig = AssistantConfig(),
    val pendingMemory: PendingMemoryProposal? = null,
    val memorySearchQuery: String = "",
    val selectedMemoryFilter: MemoryCategory? = null,
    val activeErrorMessage: String? = null,
    val lastRetryPrompt: String? = null,
    val toastMessage: String? = null,
    val diagnostics: DiagnosticSnapshot = DiagnosticSnapshot()
)
