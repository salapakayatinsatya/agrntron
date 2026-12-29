package com.example.core

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

private const val TAG = "AudioGuidance"

data class IndianLanguage(
    val label: String,
    val languageTag: String,
    val languageCode: String,
    val regionCode: String = "IN"
)

val SUPPORTED_INDIAN_LANGUAGES = listOf(
    IndianLanguage("English (IN)", "en-IN", "en"),
    IndianLanguage("Hindi", "hi-IN", "hi"),
    IndianLanguage("Telugu", "te-IN", "te"),
    IndianLanguage("Tamil", "ta-IN", "ta"),
    IndianLanguage("Kannada", "kn-IN", "kn"),
    IndianLanguage("Malayalam", "ml-IN", "ml"),
    IndianLanguage("Bengali", "bn-IN", "bn"),
    IndianLanguage("Marathi", "mr-IN", "mr"),
    IndianLanguage("Gujarati", "gu-IN", "gu"),
    IndianLanguage("Punjabi", "pa-IN", "pa"),
    IndianLanguage("Odia", "or-IN", "or"),
    IndianLanguage("Urdu", "ur-IN", "ur"),
    IndianLanguage("Assamese", "as-IN", "as")
)

fun findIndianLanguage(label: String): IndianLanguage =
    SUPPORTED_INDIAN_LANGUAGES.firstOrNull { it.label == label } ?: SUPPORTED_INDIAN_LANGUAGES.first()

data class AudioStatus(
    val ttsReady: Boolean = false,
    val speaking: Boolean = false,
    val currentTitle: String = "",
    val currentSnippet: String = "",
    val listening: Boolean = false,
    val partialTranscript: String = "",
    val rmsLevel: Float = 0f,
    val autoSpeak: Boolean = true,
    val speechRate: Float = 1.0f,
    val speechAvailable: Boolean = false,
    val audioError: String? = null
)

class AudioGuidanceManager(context: Context) {
    private val appContext = context.applicationContext

    private val _status = MutableStateFlow(
        AudioStatus(speechAvailable = SpeechRecognizer.isRecognitionAvailable(appContext))
    )
    val status: StateFlow<AudioStatus> = _status.asStateFlow()

    private var tts: TextToSpeech? = null
    private var speechRecognizer: SpeechRecognizer? = null
    private var activeLocale: Locale = Locale("en", "IN")
    private var pendingUtteranceCount = 0

    init {
        tts = TextToSpeech(appContext) { initStatus ->
            if (initStatus == TextToSpeech.SUCCESS) {
                applyLocale(activeLocale)
                tts?.setSpeechRate(_status.value.speechRate)
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        _status.value = _status.value.copy(speaking = true, audioError = null)
                    }

                    override fun onDone(utteranceId: String?) {
                        pendingUtteranceCount = (pendingUtteranceCount - 1).coerceAtLeast(0)
                        if (pendingUtteranceCount == 0) {
                            _status.value = _status.value.copy(speaking = false)
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        pendingUtteranceCount = (pendingUtteranceCount - 1).coerceAtLeast(0)
                        if (pendingUtteranceCount == 0) {
                            _status.value = _status.value.copy(speaking = false)
                        }
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        pendingUtteranceCount = (pendingUtteranceCount - 1).coerceAtLeast(0)
                        _status.value = _status.value.copy(
                            speaking = pendingUtteranceCount > 0,
                            audioError = if (errorCode == TextToSpeech.ERROR_NETWORK) {
                                "Audio network error. Check connectivity."
                            } else null
                        )
                    }
                })
                _status.value = _status.value.copy(ttsReady = true, audioError = null)
            } else {
                Log.w(TAG, "TextToSpeech init failed with code $initStatus")
                _status.value = _status.value.copy(
                    ttsReady = false,
                    audioError = "Voice output engine unavailable on this device."
                )
            }
        }
    }

    fun setLanguage(languageLabel: String) {
        val option = findIndianLanguage(languageLabel)
        activeLocale = Locale(option.languageCode, option.regionCode)
        if (_status.value.ttsReady) {
            applyLocale(activeLocale)
        }
    }

    private fun applyLocale(locale: Locale) {
        val engine = tts ?: return
        val result = engine.setLanguage(locale)
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            val indianFallback = engine.setLanguage(Locale("en", "IN"))
            if (indianFallback == TextToSpeech.LANG_MISSING_DATA || indianFallback == TextToSpeech.LANG_NOT_SUPPORTED) {
                engine.setLanguage(Locale.US)
            }
        }
    }

    fun setAutoSpeak(enabled: Boolean) {
        _status.value = _status.value.copy(autoSpeak = enabled)
        if (!enabled) stopSpeaking()
    }

    fun setSpeechRate(rate: Float) {
        val clamped = rate.coerceIn(0.75f, 1.5f)
        tts?.setSpeechRate(clamped)
        _status.value = _status.value.copy(speechRate = clamped)
    }

    fun speakNow(text: String, title: String = "Live Audio Guide") {
        val clean = sanitizeForSpeech(text)
        if (clean.isBlank()) return
        val engine = tts ?: run {
            _status.value = _status.value.copy(audioError = "Audio guide is still starting up.")
            return
        }
        if (!_status.value.ttsReady) {
            _status.value = _status.value.copy(audioError = "Audio engine not ready yet.")
            return
        }
        pendingUtteranceCount = 1
        _status.value = _status.value.copy(
            speaking = true,
            currentTitle = title,
            currentSnippet = clean.take(140),
            audioError = null
        )
        engine.speak(clean, TextToSpeech.QUEUE_FLUSH, null, UUID.randomUUID().toString())
    }

    fun enqueueSentence(sentence: String, title: String = "Mitra Voice Agent") {
        if (!_status.value.autoSpeak) return
        val clean = sanitizeForSpeech(sentence)
        if (clean.isBlank()) return
        val engine = tts ?: return
        if (!_status.value.ttsReady) return
        pendingUtteranceCount += 1
        val queueMode = if (pendingUtteranceCount == 1) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
        _status.value = _status.value.copy(
            speaking = true,
            currentTitle = title,
            currentSnippet = clean.take(140),
            audioError = null
        )
        engine.speak(clean, queueMode, null, UUID.randomUUID().toString())
    }

    fun stopSpeaking() {
        tts?.stop()
        pendingUtteranceCount = 0
        _status.value = _status.value.copy(speaking = false)
    }

    fun clearError() {
        _status.value = _status.value.copy(audioError = null)
    }

    fun startListening(
        languageLabel: String,
        onFinalResult: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        stopSpeaking()
        if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
            val msg = "Speech recognition isn't available on this device. Please type your question."
            _status.value = _status.value.copy(speechAvailable = false, audioError = msg)
            onError(msg)
            return
        }
        try {
            speechRecognizer?.destroy()
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(appContext).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        _status.value = _status.value.copy(
                            listening = true,
                            partialTranscript = "",
                            rmsLevel = 0f,
                            audioError = null
                        )
                    }

                    override fun onBeginningOfSpeech() {}

                    override fun onRmsChanged(rmsdB: Float) {
                        val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                        _status.value = _status.value.copy(rmsLevel = normalized)
                    }

                    override fun onBufferReceived(buffer: ByteArray?) {}

                    override fun onEndOfSpeech() {
                        _status.value = _status.value.copy(listening = false, rmsLevel = 0f)
                    }

                    override fun onError(error: Int) {
                        val message = when (error) {
                            SpeechRecognizer.ERROR_NO_MATCH -> "Didn't catch that. Tap the mic and try again."
                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech detected. Tap the mic to speak."
                            SpeechRecognizer.ERROR_AUDIO -> "Microphone audio error."
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required."
                            SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                                "Speech service network issue. You can also type below."
                            else -> "Voice input paused. Tap the mic or type below."
                        }
                        _status.value = _status.value.copy(
                            listening = false,
                            rmsLevel = 0f,
                            audioError = message
                        )
                        onError(message)
                    }

                    override fun onResults(results: Bundle?) {
                        val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            ?.trim()
                            .orEmpty()
                        _status.value = _status.value.copy(
                            listening = false,
                            partialTranscript = "",
                            rmsLevel = 0f
                        )
                        if (text.isNotBlank()) {
                            onFinalResult(text)
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val partial = partialResults
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            .orEmpty()
                        _status.value = _status.value.copy(partialTranscript = partial)
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })
            }

            val languageTag = findIndianLanguage(languageLabel).languageTag
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            speechRecognizer?.startListening(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start SpeechRecognizer", e)
            val msg = "Unable to start microphone right now. Type your question below."
            _status.value = _status.value.copy(listening = false, audioError = msg)
            onError(msg)
        }
    }

    fun stopListening() {
        try {
            speechRecognizer?.stopListening()
        } catch (_: Exception) {
        }
        _status.value = _status.value.copy(listening = false, rmsLevel = 0f)
    }

    fun release() {
        try {
            speechRecognizer?.destroy()
        } catch (_: Exception) {
        }
        speechRecognizer = null
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {
        }
        tts = null
    }

    private fun sanitizeForSpeech(raw: String): String =
        raw.replace(Regex("[*_#`]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
}
