package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ai.JarvisAiEngine
import com.example.ai.JarvisAiRequest
import com.example.ai.JarvisAiStreamEvent
import com.example.ai.PlaceholderJarvisAiEngine
import com.example.core.AiConnectionStatus
import com.example.core.AssistantConfig
import com.example.core.ChatMessage
import com.example.core.ChatRole
import com.example.core.DiagnosticSnapshot
import com.example.core.GeminiModelOption
import com.example.core.JarvisTab
import com.example.core.JarvisUiState
import com.example.core.JarvisVisualState
import com.example.core.LanguageMode
import com.example.core.MemoryCategory
import com.example.core.MemoryItem
import com.example.core.NetworkMonitor
import com.example.core.PendingMemoryProposal
import com.example.core.SecretScrubber
import com.example.core.TeluguCommandRouter
import com.example.core.VoiceCommandAction
import com.example.data.JarvisDatabase
import com.example.data.JarvisRepository
import com.example.voice.AndroidSpeechRecognizerEngine
import com.example.voice.AndroidTextToSpeechEngine
import com.example.voice.VoiceInputEngine
import com.example.voice.VoiceOutputEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class JarvisViewModel(
    application: Application,
    private val repository: JarvisRepository,
    private val aiEngine: JarvisAiEngine,
    private val voiceInput: VoiceInputEngine,
    private val voiceOutput: VoiceOutputEngine,
    private val networkMonitor: NetworkMonitor
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(JarvisUiState())
    val uiState: StateFlow<JarvisUiState> = _uiState.asStateFlow()

    private var activeAiJob: Job? = null
    private var handsFreeRestartJob: Job? = null
    private var isAppInForeground = true
    private var lastSubmittedText = ""
    private var lastSubmittedAtMs = 0L

    private val dateFormatter = SimpleDateFormat("EEE, dd MMM yyyy", Locale.ENGLISH)
    private val timeFormatter = SimpleDateFormat("HH:mm:ss", Locale.ENGLISH)

    init {
        refreshMicPermissionState()
        observeClock()
        observeNetwork()
        observeDatabase()
        initializeVoiceOutput()
        seedGreetingAndDefaults()
    }

    private fun observeClock() {
        viewModelScope.launch {
            while (true) {
                val now = Date()
                _uiState.update {
                    it.copy(
                        currentDateText = dateFormatter.format(now).uppercase(Locale.ENGLISH),
                        currentTimeText = timeFormatter.format(now)
                    )
                }
                delay(1000L)
            }
        }
    }

    private fun observeNetwork() {
        viewModelScope.launch {
            networkMonitor.isOnline.collect { online ->
                _uiState.update { state ->
                    val status = when {
                        !online -> AiConnectionStatus.OFFLINE
                        state.visualState == JarvisVisualState.ERROR -> AiConnectionStatus.ERROR
                        else -> AiConnectionStatus.SAMPLE_MODE
                    }
                    state.copy(
                        aiStatus = status,
                        diagnostics = state.diagnostics.copy(
                            isOnline = online,
                            isSpeechAvailable = voiceInput.isAvailable,
                            firebaseEnabled = aiEngine.isLiveGeminiConnected
                        )
                    )
                }
            }
        }
    }

    private fun observeDatabase() {
        viewModelScope.launch {
            repository.messages.collect { persisted ->
                _uiState.update { state ->
                    val streamingMsg = state.messages.lastOrNull { it.isStreaming }
                    val merged = if (streamingMsg != null) persisted + streamingMsg else persisted
                    state.copy(messages = merged)
                }
            }
        }
        viewModelScope.launch {
            repository.memories.collect { memories ->
                _uiState.update { it.copy(memories = memories) }
            }
        }
        viewModelScope.launch {
            repository.commandStats.collect { stats ->
                _uiState.update { it.copy(commandStats = stats) }
            }
        }
        viewModelScope.launch {
            repository.config.collect { config ->
                _uiState.update { it.copy(config = config) }
            }
        }
    }

    private fun initializeVoiceOutput() {
        voiceOutput.initialize { isReady, hasTelugu, messageTe ->
            _uiState.update {
                it.copy(
                    diagnostics = it.diagnostics.copy(
                        isTtsReady = isReady,
                        isTeluguVoiceAvailable = hasTelugu,
                        ttsStatusMessage = messageTe
                    )
                )
            }
        }
    }

    private fun seedGreetingAndDefaults() {
        viewModelScope.launch {
            repository.ensureDefaultMemoriesSeeded()
            val recent = repository.buildPrivacyMinimizedContext(1).first
            if (recent.isEmpty()) {
                repository.saveMessage(
                    ChatMessage(
                        role = ChatRole.ASSISTANT,
                        text = "నమస్కారం సర్. నేను జార్విస్. మీకు ఈరోజు ఎలా సహాయం చేయగలను? " +
                            "(ప్రస్తుతం నమూనా AI మోడ్‌లో ఉన్నాను — ప్రత్యక్ష Gemini AI కోసం Firebase ఎనేబుల్ చేయండి.)",
                        languageTag = "te-IN",
                        modelUsed = "system",
                        isSampleAi = true
                    )
                )
            }
        }
    }

    fun selectTab(tab: JarvisTab) {
        _uiState.update { it.copy(currentTab = tab) }
    }

    fun updateTextInput(text: String) {
        _uiState.update { it.copy(textInput = text) }
    }

    fun dismissToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    fun showToast(message: String) {
        _uiState.update { it.copy(toastMessage = message) }
    }

    fun onMicPermissionResult(granted: Boolean) {
        _uiState.update {
            it.copy(
                diagnostics = it.diagnostics.copy(hasMicPermission = granted),
                activeErrorMessage = if (granted) null else "సర్, మైక్రోఫోన్ అనుమతి అవసరం. దయచేసి మైక్ పర్మిషన్ ఇవ్వండి.",
                visualState = if (granted) it.visualState else JarvisVisualState.ERROR
            )
        }
        if (granted) {
            startVoiceListening()
        }
    }

    fun refreshMicPermissionState() {
        val granted = ContextCompat.checkSelfPermission(
            getApplication(),
            android.Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        _uiState.update {
            it.copy(
                diagnostics = it.diagnostics.copy(
                    hasMicPermission = granted,
                    isSpeechAvailable = voiceInput.isAvailable
                )
            )
        }
    }

    fun toggleListening() {
        val state = _uiState.value.visualState
        if (state == JarvisVisualState.LISTENING) {
            stopAllActiveOperations()
        } else {
            startVoiceListening()
        }
    }

    fun startVoiceListening() {
        refreshMicPermissionState()
        if (!_uiState.value.diagnostics.hasMicPermission) {
            _uiState.update {
                it.copy(
                    visualState = JarvisVisualState.ERROR,
                    activeErrorMessage = "సర్, మైక్రోఫోన్ అనుమతి అవసరం. దయచేసి మైక్ పర్మిషన్ ఇవ్వండి."
                )
            }
            return
        }

        handsFreeRestartJob?.cancel()
        voiceOutput.stop()
        activeAiJob?.cancel()

        val localeTag = _uiState.value.config.languageMode.sttLocale
        _uiState.update {
            it.copy(
                visualState = JarvisVisualState.LISTENING,
                partialTranscript = "",
                activeErrorMessage = null,
                audioLevel = 0.08f
            )
        }

        voiceInput.startListening(
            localeTag = localeTag,
            onReady = {
                _uiState.update { it.copy(visualState = JarvisVisualState.LISTENING) }
            },
            onRmsChanged = { level ->
                _uiState.update { it.copy(audioLevel = level) }
            },
            onPartialResult = { partial ->
                _uiState.update { it.copy(partialTranscript = partial) }
            },
            onFinalResult = { transcript ->
                _uiState.update {
                    it.copy(
                        partialTranscript = "",
                        audioLevel = 0f
                    )
                }
                submitUserInput(transcript)
            },
            onError = { messageTe, shouldRestartHandsFree ->
                _uiState.update {
                    it.copy(
                        visualState = JarvisVisualState.ERROR,
                        partialTranscript = "",
                        audioLevel = 0f,
                        activeErrorMessage = messageTe
                    )
                }
                if (shouldRestartHandsFree && _uiState.value.config.handsFreeEnabled && isAppInForeground) {
                    scheduleHandsFreeRestart(2200L)
                }
            }
        )
    }

    fun stopAllActiveOperations() {
        handsFreeRestartJob?.cancel()
        activeAiJob?.cancel()
        voiceInput.stopListening()
        voiceOutput.stop()
        _uiState.update { state ->
            state.copy(
                visualState = JarvisVisualState.IDLE,
                partialTranscript = "",
                audioLevel = 0f,
                activeErrorMessage = null,
                messages = state.messages.filterNot { it.isStreaming }
            )
        }
    }

    fun repeatLastAssistantMessage() {
        val lastReply = _uiState.value.messages
            .lastOrNull { it.role == ChatRole.ASSISTANT && !it.isError && !it.isStreaming }
            ?.text
        if (lastReply.isNullOrBlank()) {
            showToast("సర్, మళ్లీ చెప్పడానికి మునుపటి సమాధానం లేదు.")
            return
        }
        speakResponse(lastReply)
    }

    fun submitTextFromBar() {
        val text = _uiState.value.textInput.trim()
        if (text.isBlank()) {
            _uiState.update {
                it.copy(
                    visualState = JarvisVisualState.ERROR,
                    activeErrorMessage = "సర్, దయచేసి ఏదైనా ప్రశ్న లేదా ఆదేశం చెప్పండి లేదా టైప్ చేయండి."
                )
            }
            return
        }
        _uiState.update { it.copy(textInput = "") }
        submitUserInput(text)
    }

    fun submitQuickCommand(commandText: String) {
        _uiState.update { it.copy(currentTab = JarvisTab.HUD) }
        submitUserInput(commandText)
    }

    fun retryLastFailedPrompt() {
        val prompt = _uiState.value.lastRetryPrompt ?: return
        _uiState.update { it.copy(activeErrorMessage = null, lastRetryPrompt = null) }
        submitUserInput(prompt, bypassDuplicateGuard = true)
    }

    fun submitUserInput(rawText: String, bypassDuplicateGuard: Boolean = false) {
        val trimmed = rawText.trim()
        if (trimmed.isBlank()) {
            _uiState.update {
                it.copy(
                    visualState = JarvisVisualState.ERROR,
                    activeErrorMessage = "సర్, దయచేసి ఏదైనా ప్రశ్న లేదా ఆదేశం చెప్పండి లేదా టైప్ చేయండి."
                )
            }
            return
        }

        // Guard against accidental duplicate submissions from double taps or STT echoes
        val now = System.currentTimeMillis()
        if (!bypassDuplicateGuard &&
            trimmed.equals(lastSubmittedText, ignoreCase = true) &&
            now - lastSubmittedAtMs < 1800L
        ) {
            return
        }
        lastSubmittedText = trimmed
        lastSubmittedAtMs = now

        val sanitizedDisplay = SecretScrubber.redactCredentials(trimmed)
        val hasCredential = SecretScrubber.containsCredential(trimmed)

        viewModelScope.launch {
            repository.recordCommandUsage(sanitizedDisplay)
        }

        when (val action = TeluguCommandRouter.route(trimmed)) {
            is VoiceCommandAction.Stop -> {
                stopAllActiveOperations()
                showToast("సర్, ఆపేశాను.")
            }
            is VoiceCommandAction.Listen -> {
                startVoiceListening()
            }
            is VoiceCommandAction.Repeat -> {
                repeatLastAssistantMessage()
            }
            is VoiceCommandAction.Greet -> {
                respondWithLocalAssistantMessage(
                    userText = sanitizedDisplay,
                    replyText = "నమస్కారం సర్! నేను జార్విస్, మీ ఆదేశం కోసం సిద్ధంగా ఉన్నాను."
                )
            }
            is VoiceCommandAction.Help -> {
                val helpText = "సర్, మీరు ఈ తెలుగు ఆదేశాలను ఉపయోగించవచ్చు:\n" +
                    "• హాయ్ జార్విస్ — నమస్కారం & సిద్ధం\n" +
                    "• జార్విస్ విను — వాయిస్ ఇన్‌పుట్ ప్రారంభం\n" +
                    "• జార్విస్ ఆపు — వెంటనే ఆపుతుంది\n" +
                    "• జార్విస్ మళ్లీ చెప్పు — చివరి సమాధానం మళ్లీ చదువుతుంది\n" +
                    "• గుర్తుంచుకో [విషయం] — ఆమోదంతో లోకల్ మెమరీలో సేవ్ చేస్తుంది"
                respondWithLocalAssistantMessage(userText = sanitizedDisplay, replyText = helpText)
            }
            is VoiceCommandAction.RememberSuggestion -> {
                if (hasCredential) {
                    handleCredentialBlocked()
                    return
                }
                val isSensitive = SecretScrubber.looksSensitiveForMemory(action.content)
                _uiState.update {
                    it.copy(
                        pendingMemory = PendingMemoryProposal(
                            category = if (action.isReminder) MemoryCategory.REMINDER else MemoryCategory.PREFERENCE,
                            title = if (action.isReminder) "రిమైండర్" else "గుర్తుంచుకున్న విషయం",
                            content = action.content,
                            isSensitive = isSensitive
                        ),
                        activeErrorMessage = null
                    )
                }
                respondWithLocalAssistantMessage(
                    userText = sanitizedDisplay,
                    replyText = "సర్, \"${action.content}\" అనే విషయాన్ని మీ లోకల్ మెమరీలో సేవ్ చేయాలా? దయచేసి స్క్రీన్‌పై ఆమోదించండి."
                )
            }
            is VoiceCommandAction.QueryAi -> {
                if (hasCredential) {
                    handleCredentialBlocked()
                    return
                }
                runAiQuery(sanitizedDisplay)
            }
        }
    }

    private fun handleCredentialBlocked() {
        val message = "సర్, భద్రత కారణాల వల్ల పాస్‌వర్డ్ లేదా API కీలను మెమరీలో సేవ్ చేయను మరియు AI కి పంపను."
        _uiState.update {
            it.copy(
                visualState = JarvisVisualState.ERROR,
                activeErrorMessage = message
            )
        }
        showToast(message)
    }

    private fun respondWithLocalAssistantMessage(userText: String, replyText: String) {
        viewModelScope.launch {
            repository.saveMessage(
                ChatMessage(
                    role = ChatRole.USER,
                    text = userText,
                    languageTag = _uiState.value.config.languageMode.code
                )
            )
            repository.saveMessage(
                ChatMessage(
                    role = ChatRole.ASSISTANT,
                    text = replyText,
                    languageTag = _uiState.value.config.languageMode.code,
                    modelUsed = "local-command"
                )
            )
            _uiState.update { it.copy(activeErrorMessage = null) }
            if (_uiState.value.config.autoSpeakEnabled) {
                speakResponse(replyText)
            } else {
                _uiState.update { it.copy(visualState = JarvisVisualState.IDLE) }
            }
        }
    }

    private fun runAiQuery(prompt: String) {
        if (!networkMonitor.isCurrentlyOnline() && aiEngine.isLiveGeminiConnected) {
            val netError = "సర్, ప్రస్తుతం ఇంటర్నెట్ కనెక్షన్ అందుబాటులో లేదు."
            _uiState.update {
                it.copy(
                    visualState = JarvisVisualState.ERROR,
                    aiStatus = AiConnectionStatus.OFFLINE,
                    activeErrorMessage = netError,
                    lastRetryPrompt = prompt
                )
            }
            return
        }

        // In offline mode while using Sample AI, still transparently notify user!
        val isOnlineNow = networkMonitor.isCurrentlyOnline()
        if (!isOnlineNow) {
            val netError = "సర్, ప్రస్తుతం ఇంటర్నెట్ కనెక్షన్ అందుబాటులో లేదు."
            _uiState.update {
                it.copy(
                    visualState = JarvisVisualState.ERROR,
                    aiStatus = AiConnectionStatus.OFFLINE,
                    activeErrorMessage = netError,
                    lastRetryPrompt = prompt
                )
            }
            viewModelScope.launch {
                repository.saveMessage(
                    ChatMessage(
                        role = ChatRole.USER,
                        text = prompt,
                        languageTag = _uiState.value.config.languageMode.code
                    )
                )
                repository.saveMessage(
                    ChatMessage(
                        role = ChatRole.ASSISTANT,
                        text = netError,
                        languageTag = "te-IN",
                        isError = true
                    )
                )
            }
            return
        }

        activeAiJob?.cancel()
        handsFreeRestartJob?.cancel()

        activeAiJob = viewModelScope.launch {
            val config = _uiState.value.config
            _uiState.update {
                it.copy(
                    visualState = JarvisVisualState.THINKING,
                    activeErrorMessage = null,
                    lastRetryPrompt = null
                )
            }

            repository.saveMessage(
                ChatMessage(
                    role = ChatRole.USER,
                    text = prompt,
                    languageTag = config.languageMode.code
                )
            )

            val (history, memories) = repository.buildPrivacyMinimizedContext(config.contextWindowSize)
            val request = JarvisAiRequest(
                userPrompt = prompt,
                model = config.selectedModel,
                languageMode = config.languageMode,
                conversationHistory = history,
                approvedMemories = memories
            )

            try {
                aiEngine.streamResponse(request).collect { event ->
                    when (event) {
                        is JarvisAiStreamEvent.Delta -> {
                            val streamingBubble = ChatMessage(
                                id = -1L,
                                role = ChatRole.ASSISTANT,
                                text = event.chunkText,
                                languageTag = config.languageMode.code,
                                modelUsed = event.modelUsed,
                                isStreaming = true,
                                isSampleAi = !aiEngine.isLiveGeminiConnected
                            )
                            _uiState.update { state ->
                                val withoutOldStream = state.messages.filterNot { it.isStreaming }
                                state.copy(
                                    visualState = JarvisVisualState.THINKING,
                                    messages = withoutOldStream + streamingBubble
                                )
                            }
                        }
                        is JarvisAiStreamEvent.Completed -> {
                            _uiState.update { state ->
                                state.copy(messages = state.messages.filterNot { it.isStreaming })
                            }
                            repository.saveMessage(
                                ChatMessage(
                                    role = ChatRole.ASSISTANT,
                                    text = event.fullText,
                                    languageTag = config.languageMode.code,
                                    modelUsed = event.modelUsed,
                                    isSampleAi = event.isSample
                                )
                            )
                            if (config.autoSpeakEnabled) {
                                speakResponse(event.fullText)
                            } else {
                                _uiState.update { it.copy(visualState = JarvisVisualState.IDLE) }
                                if (config.handsFreeEnabled && isAppInForeground) {
                                    scheduleHandsFreeRestart(900L)
                                }
                            }
                        }
                        is JarvisAiStreamEvent.Failed -> {
                            _uiState.update { state ->
                                state.copy(
                                    visualState = JarvisVisualState.ERROR,
                                    aiStatus = AiConnectionStatus.ERROR,
                                    activeErrorMessage = event.userMessageTe,
                                    lastRetryPrompt = prompt,
                                    messages = state.messages.filterNot { it.isStreaming }
                                )
                            }
                        }
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                Log.e(TAG, "AI query execution error", e)
                val errorTe = "సర్, Gemini AI సర్వర్‌తో కనెక్షన్ సమస్య ఏర్పడింది."
                _uiState.update { state ->
                    state.copy(
                        visualState = JarvisVisualState.ERROR,
                        aiStatus = AiConnectionStatus.ERROR,
                        activeErrorMessage = errorTe,
                        lastRetryPrompt = prompt,
                        messages = state.messages.filterNot { it.isStreaming }
                    )
                }
            }
        }
    }

    private fun speakResponse(text: String) {
        val config = _uiState.value.config
        voiceOutput.speak(
            text = text,
            localeTag = config.languageMode.sttLocale,
            speechRate = config.speechRate,
            speechPitch = config.speechPitch,
            onStart = {
                _uiState.update {
                    it.copy(
                        visualState = JarvisVisualState.SPEAKING,
                        audioLevel = 0.65f
                    )
                }
            },
            onDone = {
                _uiState.update {
                    it.copy(
                        visualState = if (it.activeErrorMessage != null) JarvisVisualState.ERROR else JarvisVisualState.IDLE,
                        audioLevel = 0f
                    )
                }
                if (config.handsFreeEnabled && isAppInForeground) {
                    scheduleHandsFreeRestart(900L)
                }
            },
            onError = { messageTe ->
                _uiState.update {
                    it.copy(
                        visualState = JarvisVisualState.ERROR,
                        audioLevel = 0f,
                        activeErrorMessage = messageTe
                    )
                }
            }
        )
    }

    private fun scheduleHandsFreeRestart(delayMs: Long) {
        handsFreeRestartJob?.cancel()
        handsFreeRestartJob = viewModelScope.launch {
            delay(delayMs)
            if (isAppInForeground && _uiState.value.config.handsFreeEnabled &&
                _uiState.value.visualState != JarvisVisualState.THINKING &&
                _uiState.value.visualState != JarvisVisualState.SPEAKING
            ) {
                startVoiceListening()
            }
        }
    }

    // Memory Approval & CRUD
    fun approvePendingMemory() {
        val pending = _uiState.value.pendingMemory ?: return
        viewModelScope.launch {
            val result = repository.saveMemory(
                MemoryItem(
                    category = pending.category,
                    title = pending.title,
                    content = pending.content,
                    isApproved = true,
                    isSensitive = pending.isSensitive
                )
            )
            _uiState.update { it.copy(pendingMemory = null) }
            if (result.isSuccess) {
                showToast("సర్, మెమరీ సురక్షితంగా సేవ్ చేయబడింది.")
            } else {
                showToast("సర్, భద్రత కారణాల వల్ల పాస్‌వర్డ్ లేదా API కీలను మెమరీలో సేవ్ చేయను.")
            }
        }
    }

    fun dismissPendingMemory() {
        _uiState.update { it.copy(pendingMemory = null) }
        showToast("సర్, మెమరీ సేవ్ చేయకుండా రద్దు చేశాను.")
    }

    fun updateMemorySearch(query: String) {
        _uiState.update { it.copy(memorySearchQuery = query) }
    }

    fun selectMemoryFilter(category: MemoryCategory?) {
        _uiState.update { it.copy(selectedMemoryFilter = category) }
    }

    fun saveManualMemory(
        existingId: Long,
        existingCreatedAt: Long,
        category: MemoryCategory,
        title: String,
        content: String,
        isSensitive: Boolean
    ): Boolean {
        if (title.isBlank() || content.isBlank()) {
            showToast("సర్, శీర్షిక మరియు వివరాలు ఖాళీగా ఉండకూడదు.")
            return false
        }
        if (SecretScrubber.containsCredential(title) || SecretScrubber.containsCredential(content)) {
            showToast("సర్, భద్రత కారణాల వల్ల పాస్‌వర్డ్ లేదా API కీలను మెమరీలో సేవ్ చేయను.")
            return false
        }
        viewModelScope.launch {
            val item = MemoryItem(
                id = existingId,
                category = category,
                title = title,
                content = content,
                isApproved = true,
                isSensitive = isSensitive,
                createdAt = if (existingId == 0L) System.currentTimeMillis() else existingCreatedAt
            )
            val result = if (existingId == 0L) {
                repository.saveMemory(item)
            } else {
                repository.updateMemory(item)
            }
            if (result.isSuccess) {
                showToast("సర్, మెమరీ అప్‌డేట్ చేయబడింది.")
            } else {
                showToast("సర్, భద్రత కారణాల వల్ల పాస్‌వర్డ్ లేదా API కీలను మెమరీలో సేవ్ చేయను.")
            }
        }
        return true
    }

    fun deleteMemory(id: Long) {
        viewModelScope.launch {
            repository.deleteMemory(id)
            showToast("సర్, మెమరీ తొలగించబడింది.")
        }
    }

    // Settings updates
    fun setSelectedModel(model: GeminiModelOption) {
        updateConfig { it.copy(selectedModel = model) }
        showToast("సర్, మోడల్ ${model.displayName} కి మార్చబడింది.")
    }

    fun setLanguageMode(mode: LanguageMode) {
        updateConfig { it.copy(languageMode = mode) }
        showToast("సర్, భాష ${mode.labelTe} కి మార్చబడింది.")
    }

    fun setSpeechRate(rate: Float) {
        updateConfig { it.copy(speechRate = rate.coerceIn(0.6f, 1.8f)) }
    }

    fun setSpeechPitch(pitch: Float) {
        updateConfig { it.copy(speechPitch = pitch.coerceIn(0.7f, 1.4f)) }
    }

    fun setAutoSpeak(enabled: Boolean) {
        updateConfig { it.copy(autoSpeakEnabled = enabled) }
    }

    fun setHandsFreeEnabled(enabled: Boolean) {
        updateConfig { it.copy(handsFreeEnabled = enabled) }
        if (!enabled) {
            handsFreeRestartJob?.cancel()
            voiceInput.stopListening()
            if (_uiState.value.visualState == JarvisVisualState.LISTENING) {
                _uiState.update { it.copy(visualState = JarvisVisualState.IDLE, audioLevel = 0f) }
            }
        } else if (isAppInForeground && _uiState.value.diagnostics.hasMicPermission) {
            startVoiceListening()
        }
    }

    fun setContextWindowSize(size: Int) {
        updateConfig { it.copy(contextWindowSize = size.coerceIn(4, 20)) }
    }

    fun clearChatHistory() {
        viewModelScope.launch {
            repository.clearConversationHistory()
            repository.saveMessage(
                ChatMessage(
                    role = ChatRole.ASSISTANT,
                    text = "సర్, సంభాషణ చరిత్ర క్లియర్ చేయబడింది. కొత్త సంభాషణకు నేను సిద్ధంగా ఉన్నాను.",
                    languageTag = _uiState.value.config.languageMode.code,
                    modelUsed = "system"
                )
            )
            showToast("సర్, చాట్ హిస్టరీ క్లియర్ చేయబడింది.")
        }
    }

    fun testTeluguSpeech() {
        speakResponse("నమస్కారం సర్. నేను జార్విస్. మీ Vivo X200 Pro లో తెలుగు వాయిస్ స్పష్టంగా పనిచేస్తోంది.")
    }

    private fun updateConfig(transform: (AssistantConfig) -> AssistantConfig) {
        val next = transform(_uiState.value.config)
        _uiState.update { it.copy(config = next) }
        viewModelScope.launch {
            repository.saveConfig(next)
        }
    }

    fun onAppPaused() {
        isAppInForeground = false
        handsFreeRestartJob?.cancel()
        if (_uiState.value.visualState == JarvisVisualState.LISTENING) {
            voiceInput.stopListening()
            _uiState.update { it.copy(visualState = JarvisVisualState.IDLE, audioLevel = 0f) }
        }
    }

    fun onAppResumed() {
        isAppInForeground = true
        refreshMicPermissionState()
        initializeVoiceOutput()
    }

    override fun onCleared() {
        handsFreeRestartJob?.cancel()
        activeAiJob?.cancel()
        voiceInput.release()
        voiceOutput.release()
        super.onCleared()
    }

    companion object {
        private const val TAG = "JarvisViewModel"

        fun factory(context: Context): ViewModelProvider.Factory {
            val app = context.applicationContext as Application
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    val database = JarvisDatabase.getInstance(app)
                    val repository = JarvisRepository(database)
                    val aiEngine: JarvisAiEngine = PlaceholderJarvisAiEngine()
                    val voiceInput: VoiceInputEngine = AndroidSpeechRecognizerEngine(app)
                    val voiceOutput: VoiceOutputEngine = AndroidTextToSpeechEngine(app)
                    val networkMonitor = NetworkMonitor(app)
                    return JarvisViewModel(
                        application = app,
                        repository = repository,
                        aiEngine = aiEngine,
                        voiceInput = voiceInput,
                        voiceOutput = voiceOutput,
                        networkMonitor = networkMonitor
                    ) as T
                }
            }
        }
    }
}
