package com.example.voice

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.core.TeluguCommandRouter
import java.util.Locale
import java.util.UUID

interface VoiceOutputEngine {
    fun initialize(onStatusChanged: (isReady: Boolean, hasTelugu: Boolean, messageTe: String) -> Unit)
    fun speak(
        text: String,
        localeTag: String,
        speechRate: Float,
        speechPitch: Float,
        onStart: () -> Unit,
        onDone: () -> Unit,
        onError: (String) -> Unit
    )
    fun stop()
    fun release()
}

class AndroidTextToSpeechEngine(
    private val context: Context
) : VoiceOutputEngine {

    private var tts: TextToSpeech? = null
    private var isInitialized = false
    private var hasTeluguVoice = false

    override fun initialize(
        onStatusChanged: (isReady: Boolean, hasTelugu: Boolean, messageTe: String) -> Unit
    ) {
        if (tts != null && isInitialized) {
            onStatusChanged(
                true,
                hasTeluguVoice,
                if (hasTeluguVoice) "తెలుగు TTS సిద్ధంగా ఉంది" else "తెలుగు వాయిస్ ప్యాక్ లేదు (English fallback)"
            )
            return
        }

        runCatching {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    isInitialized = true
                    val teluguLocale = Locale.forLanguageTag("te-IN")
                    val teResult = tts?.isLanguageAvailable(teluguLocale) ?: TextToSpeech.LANG_NOT_SUPPORTED
                    hasTeluguVoice = teResult == TextToSpeech.LANG_AVAILABLE ||
                        teResult == TextToSpeech.LANG_COUNTRY_AVAILABLE ||
                        teResult == TextToSpeech.LANG_COUNTRY_VAR_AVAILABLE

                    if (hasTeluguVoice) {
                        tts?.language = teluguLocale
                        onStatusChanged(true, true, "తెలుగు TTS సిద్ధంగా ఉంది")
                    } else {
                        val enIndia = Locale.forLanguageTag("en-IN")
                        tts?.language = enIndia
                        onStatusChanged(
                            true,
                            false,
                            "తెలుగు వాయిస్ డేటా డౌన్‌లోడ్ చేయండి (Settings > TTS)"
                        )
                    }
                } else {
                    isInitialized = false
                    hasTeluguVoice = false
                    Log.w(TAG, "TTS init failed status=$status")
                    onStatusChanged(false, false, "తెలుగు వాయిస్ అవుట్‌పుట్ అందుబాటులో లేదు")
                }
            }
        }.onFailure { throwable ->
            Log.e(TAG, "TTS construction error", throwable)
            onStatusChanged(false, false, "సర్, TTS ప్రారంభించడంలో సమస్య ఏర్పడింది.")
        }
    }

    override fun speak(
        text: String,
        localeTag: String,
        speechRate: Float,
        speechPitch: Float,
        onStart: () -> Unit,
        onDone: () -> Unit,
        onError: (String) -> Unit
    ) {
        val engine = tts
        if (!isInitialized || engine == null) {
            onError("సర్, తెలుగు వాయిస్ అవుట్‌పుట్ ప్రారంభించడంలో సమస్య ఏర్పడింది.")
            return
        }

        val cleanedText = TeluguCommandRouter.stripFormattingForSpeech(text)
        if (cleanedText.isBlank()) {
            onDone()
            return
        }

        val preferredLocale = when {
            localeTag.startsWith("en") -> Locale.forLanguageTag("en-IN")
            hasTeluguVoice -> Locale.forLanguageTag("te-IN")
            else -> Locale.forLanguageTag("en-IN")
        }

        runCatching {
            engine.language = preferredLocale
            engine.setSpeechRate(speechRate.coerceIn(0.6f, 1.8f))
            engine.setPitch(speechPitch.coerceIn(0.7f, 1.4f))

            val utteranceId = "jarvis_${UUID.randomUUID()}"
            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String?) {
                    if (id == utteranceId) onStart()
                }

                override fun onDone(id: String?) {
                    if (id == utteranceId) onDone()
                }

                @Deprecated("Deprecated in API 21")
                override fun onError(id: String?) {
                    if (id == utteranceId) {
                        onError("సర్, వాయిస్ చదవడంలో సమస్య ఏర్పడింది.")
                    }
                }

                override fun onError(id: String?, errorCode: Int) {
                    if (id == utteranceId) {
                        Log.w(TAG, "TTS utterance errorCode=$errorCode")
                        onError("సర్, వాయిస్ చదవడంలో సమస్య ఏర్పడింది.")
                    }
                }
            })

            engine.stop()
            val result = engine.speak(cleanedText, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
            if (result == TextToSpeech.ERROR) {
                onError("సర్, తెలుగు వాయిస్ అవుట్‌పుట్ ప్రారంభించడంలో సమస్య ఏర్పడింది.")
            }
        }.onFailure { throwable ->
            Log.e(TAG, "TTS speak error", throwable)
            onError("సర్, తెలుగు వాయిస్ అవుట్‌పుట్ ప్రారంభించడంలో సమస్య ఏర్పడింది.")
        }
    }

    override fun stop() {
        runCatching { tts?.stop() }
    }

    override fun release() {
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        isInitialized = false
    }

    companion object {
        private const val TAG = "JarvisTTS"
    }
}
