package com.example.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log

interface VoiceInputEngine {
    val isAvailable: Boolean
    fun startListening(
        localeTag: String,
        onReady: () -> Unit,
        onRmsChanged: (Float) -> Unit,
        onPartialResult: (String) -> Unit,
        onFinalResult: (String) -> Unit,
        onError: (String, Boolean) -> Unit
    )
    fun stopListening()
    fun release()
}

class AndroidSpeechRecognizerEngine(
    private val context: Context
) : VoiceInputEngine {

    private var recognizer: SpeechRecognizer? = null

    override val isAvailable: Boolean
        get() = runCatching {
            SpeechRecognizer.isRecognitionAvailable(context.applicationContext)
        }.getOrDefault(false)

    override fun startListening(
        localeTag: String,
        onReady: () -> Unit,
        onRmsChanged: (Float) -> Unit,
        onPartialResult: (String) -> Unit,
        onFinalResult: (String) -> Unit,
        onError: (String, Boolean) -> Unit
    ) {
        if (!isAvailable) {
            onError("సర్, ఈ డివైజ్‌లో వాయిస్ గుర్తింపు సేవ అందుబాటులో లేదు.", false)
            return
        }

        runCatching {
            destroyInternal()
            val instance = SpeechRecognizer.createSpeechRecognizer(context.applicationContext)
            recognizer = instance

            instance.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    onReady()
                }

                override fun onBeginningOfSpeech() = Unit

                override fun onRmsChanged(rmsdB: Float) {
                    // Normalize Android SpeechRecognizer RMS dB (-2..10+) to 0f..1f
                    val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                    onRmsChanged(normalized)
                }

                override fun onBufferReceived(buffer: ByteArray?) = Unit

                override fun onEndOfSpeech() {
                    onRmsChanged(0f)
                }

                override fun onError(error: Int) {
                    onRmsChanged(0f)
                    val (messageTe, shouldRestartHandsFree) = mapSpeechError(error)
                    Log.w(TAG, "SpeechRecognizer error code=$error")
                    onError(messageTe, shouldRestartHandsFree)
                }

                override fun onResults(results: Bundle?) {
                    onRmsChanged(0f)
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val text = matches?.firstOrNull().orEmpty().trim()
                    if (text.isBlank()) {
                        onError("సర్, మీ వాయిస్‌ను స్పష్టంగా గుర్తించలేకపోయాను. మరోసారి ప్రయత్నించండి.", true)
                    } else {
                        onFinalResult(text)
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val text = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        .orEmpty()
                        .trim()
                    if (text.isNotBlank()) {
                        onPartialResult(text)
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, localeTag)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 1500L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1800L)
            }

            instance.startListening(intent)
        }.onFailure { throwable ->
            Log.e(TAG, "Failed to start SpeechRecognizer", throwable)
            onError("సర్, మైక్రోఫోన్ వినడం ప్రారంభించలేకపోయాను. మరోసారి ప్రయత్నించండి.", false)
        }
    }

    override fun stopListening() {
        runCatching { recognizer?.stopListening() }
        destroyInternal()
    }

    override fun release() {
        destroyInternal()
    }

    private fun destroyInternal() {
        runCatching {
            recognizer?.cancel()
            recognizer?.destroy()
        }
        recognizer = null
    }

    private fun mapSpeechError(errorCode: Int): Pair<String, Boolean> {
        return when (errorCode) {
            SpeechRecognizer.ERROR_NO_MATCH ->
                "సర్, మీ వాయిస్‌ను స్పష్టంగా గుర్తించలేకపోయాను. మరోసారి ప్రయత్నించండి." to true
            SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                "సర్, ఎటువంటి వాయిస్ వినిపించలేదు. మైక్ నొక్కి మళ్లీ మాట్లాడండి." to true
            SpeechRecognizer.ERROR_AUDIO ->
                "సర్, ఆడియో రికార్డింగ్‌లో సమస్య ఏర్పడింది. చుట్టుపక్కల శబ్దం తక్కువ ఉన్న చోట ప్రయత్నించండి." to false
            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                "సర్, మైక్రోఫోన్ అనుమతి అవసరం. దయచేసి మైక్ పర్మిషన్ ఇవ్వండి." to false
            SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                "సర్, ప్రస్తుతం ఇంటర్నెట్ కనెక్షన్ అందుబాటులో లేదు." to false
            SpeechRecognizer.ERROR_RECOGNIZER_BUSY ->
                "సర్, వాయిస్ సర్వీస్ ప్రస్తుతం బిజీగా ఉంది. ఒక క్షణం ఆగి ప్రయత్నించండి." to true
            else ->
                "సర్, మీ వాయిస్‌ను స్పష్టంగా గుర్తించలేకపోయాను. మరోసారి ప్రయత్నించండి." to false
        }
    }

    companion object {
        private const val TAG = "JarvisSTT"
    }
}
