package com.example.ai

import com.example.core.ChatMessage
import com.example.core.GeminiModelOption
import com.example.core.LanguageMode
import com.example.core.MemoryItem
import com.example.core.SecretScrubber
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

data class JarvisAiRequest(
    val userPrompt: String,
    val model: GeminiModelOption,
    val languageMode: LanguageMode,
    val conversationHistory: List<ChatMessage>,
    val approvedMemories: List<MemoryItem>
)

sealed interface JarvisAiStreamEvent {
    data class Delta(val chunkText: String, val modelUsed: String) : JarvisAiStreamEvent
    data class Completed(val fullText: String, val modelUsed: String, val isSample: Boolean) : JarvisAiStreamEvent
    data class Failed(val userMessageTe: String) : JarvisAiStreamEvent
}

/**
 * Modular single-provider AI interface designed exclusively for Google Gemini.
 * Zero secondary AI providers (no Grok, no OpenAI) and zero embedded API keys.
 */
interface JarvisAiEngine {
    val isLiveGeminiConnected: Boolean
    val activeBackendLabel: String
    fun streamResponse(request: JarvisAiRequest): Flow<JarvisAiStreamEvent>
}

/**
 * Clearly labeled placeholder implementation used when Firebase setup was declined.
 * Never makes direct REST calls or embeds API keys. Streams realistic sample Telugu
 * responses so the HUD animations, voice engine, memory, and error flows work smoothly.
 */
class PlaceholderJarvisAiEngine : JarvisAiEngine {
    override val isLiveGeminiConnected: Boolean = false
    override val activeBackendLabel: String = "Firebase Required (Sample Mode)"

    override fun streamResponse(request: JarvisAiRequest): Flow<JarvisAiStreamEvent> = flow {
        val sanitizedPrompt = SecretScrubber.redactCredentials(request.userPrompt).trim()
        if (sanitizedPrompt.isBlank()) {
            emit(JarvisAiStreamEvent.Failed("సర్, దయచేసి ఏదైనా ప్రశ్న లేదా ఆదేశం చెప్పండి లేదా టైప్ చేయండి."))
            return@flow
        }

        // Initial thinking pause so the rotating HUD core is visible
        delay(650L)

        val responseText = buildSampleResponse(request, sanitizedPrompt)
        val tokens = responseText.split(" ")
        val accumulated = StringBuilder()

        for ((index, token) in tokens.withIndex()) {
            if (index > 0) accumulated.append(' ')
            accumulated.append(token)
            emit(
                JarvisAiStreamEvent.Delta(
                    chunkText = accumulated.toString(),
                    modelUsed = "${request.model.modelId} (sample)"
                )
            )
            delay(42L)
        }

        emit(
            JarvisAiStreamEvent.Completed(
                fullText = accumulated.toString(),
                modelUsed = "${request.model.modelId} (sample)",
                isSample = true
            )
        )
    }

    private fun buildSampleResponse(request: JarvisAiRequest, prompt: String): String {
        val lower = prompt.lowercase()
        val memoryCount = request.approvedMemories.size
        val historyCount = request.conversationHistory.size

        if (request.languageMode == LanguageMode.ENGLISH) {
            return "[Sample Response — Enable Firebase for live Gemini AI] " +
                "Certainly, Sir. I received your message using the ${request.model.displayName} profile " +
                "with $memoryCount approved local memories and $historyCount recent turns. " +
                "Once Firebase AI Logic is enabled, I will answer \"$prompt\" with live Google Gemini intelligence."
        }

        val body = when {
            lower.contains("సమయం") || lower.contains("time") ->
                "సర్, ప్రస్తుత సమయం మీ స్క్రీన్ పైభాగంలోని HUD గడియారంలో ప్రత్యక్షంగా చూపబడుతోంది."
            lower.contains("వాతావరణం") || lower.contains("weather") ->
                "సర్, లైవ్ వాతావరణ వివరాల కోసం ప్రత్యక్ష Gemini AI కనెక్షన్ అవసరం. Firebase ఎనేబుల్ చేసిన తర్వాత నేను వెంటనే సహాయం చేయగలను."
            lower.contains("పేరు") || lower.contains("who are you") || lower.contains("నువ్వు ఎవరు") ->
                "సర్, నేను జార్విస్ — మీ తెలుగు-ఫస్ట్ పర్సనల్ AI అసిస్టెంట్. Google Gemini ద్వారా మాత్రమే పనిచేసేలా రూపొందించబడ్డాను."
            lower.contains("vivo") || lower.contains("ఫోన్") ->
                "సర్, మీ Vivo X200 Pro OLED డిస్‌ప్లే కోసం ఈ HUD ఇంటర్‌ఫేస్ ప్రత్యేకంగా ఆప్టిమైజ్ చేయబడింది. మెమరీ, వాయిస్ ఇన్‌పుట్ మరియు తెలుగు TTS అన్నీ స్థానికంగా పనిచేస్తాయి."
            lower.contains("మెమరీ") || lower.contains("memory") ->
                "సర్, ప్రస్తుతం మీ డివైజ్ SQLite మెమరీలో $memoryCount ఆమోదించబడిన అంశాలు మరియు $historyCount సంభాషణ సందేశాలు సురక్షితంగా నిల్వ చేయబడ్డాయి."
            else ->
                "సర్, మీ ప్రశ్న \"${prompt.take(60)}\" అందింది. ప్రస్తుతం ${request.model.displayName} నమూనా మోడ్‌లో పనిచేస్తోంది (లోకల్ మెమరీ: $memoryCount అంశాలు). పూర్తి ప్రత్యక్ష Google Gemini సమాధానాల కోసం Firebase AI Logic ఎనేబుల్ చేయండి."
        }

        return "[నమూనా ప్రతిస్పందన • Firebase అవసరం] $body"
    }
}
