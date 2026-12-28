package com.bibliapura.app.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

data class LiveVoiceHardwareState(
    val isListening: Boolean = false,
    val isLiveLoopActive: Boolean = false,
    val isSpeakingTts: Boolean = false,
    val rmsLevel: Float = 0f,
    val partialTranscript: String = "",
    val statusText: String = "Toca el micrófono para hablar en vivo",
    val isSpeechAvailable: Boolean = true,
)

/**
 * Manages continuous "En Vivo" live voice listening (Android SpeechRecognizer)
 * and Spanish spoken verse reading (Android TextToSpeech).
 * Delivers all top-5 ASR hypotheses so the Bible parser can accurately disambiguate
 * spoken citations (e.g. "1 Juan 5:7" vs "1 Juan 57").
 */
class LiveVoiceController(
    private val context: Context,
    private val onFinalHypotheses: (List<String>) -> Unit,
    private val onPartialHypotheses: (List<String>) -> Unit,
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var keepAlive = false

    private val _state = MutableStateFlow(
        LiveVoiceHardwareState(
            isSpeechAvailable = SpeechRecognizer.isRecognitionAvailable(context),
        ),
    )
    val state: StateFlow<LiveVoiceHardwareState> = _state.asStateFlow()

    init {
        initTts()
    }

    private fun initTts() {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val latinSpanish = Locale.forLanguageTag("es-419")
                val res = tts?.setLanguage(latinSpanish)
                if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                    tts?.setLanguage(Locale.forLanguageTag("es-ES"))
                }
                tts?.setSpeechRate(0.96f)
                tts?.setOnUtteranceProgressListener(
                    object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            _state.value = _state.value.copy(isSpeakingTts = true)
                        }

                        override fun onDone(utteranceId: String?) {
                            _state.value = _state.value.copy(isSpeakingTts = false)
                            if (keepAlive) {
                                mainHandler.postDelayed({ startSingleListeningSession() }, 350L)
                            }
                        }

                        @Deprecated("Deprecated in Android API")
                        override fun onError(utteranceId: String?) {
                            _state.value = _state.value.copy(isSpeakingTts = false)
                        }
                    },
                )
                ttsReady = true
            }
        }
    }

    fun startLiveMode() {
        mainHandler.post {
            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                _state.value = _state.value.copy(
                    isSpeechAvailable = false,
                    isLiveLoopActive = false,
                    isListening = false,
                    statusText = "Reconocimiento de voz no disponible en este dispositivo; usa el cuadro de texto abajo.",
                )
                return@post
            }
            stopSpeaking()
            keepAlive = true
            _state.value = _state.value.copy(
                isLiveLoopActive = true,
                statusText = "Escuchando en vivo… di una cita o tema",
            )
            startSingleListeningSession()
        }
    }

    fun stopLiveMode() {
        mainHandler.post {
            keepAlive = false
            mainHandler.removeCallbacksAndMessages(null)
            runCatching { recognizer?.stopListening() }
            runCatching { recognizer?.cancel() }
            _state.value = _state.value.copy(
                isLiveLoopActive = false,
                isListening = false,
                rmsLevel = 0f,
                partialTranscript = "",
                statusText = "Modo En Vivo en pausa",
            )
        }
    }

    fun speakText(text: String) {
        if (!ttsReady) return
        mainHandler.post {
            if (keepAlive) {
                runCatching { recognizer?.cancel() }
                _state.value = _state.value.copy(isListening = false, rmsLevel = 0f)
            }
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "biblia_verse_${System.currentTimeMillis()}")
        }
    }

    fun stopSpeaking() {
        mainHandler.post {
            tts?.stop()
            _state.value = _state.value.copy(isSpeakingTts = false)
        }
    }

    private fun startSingleListeningSession() {
        if (!keepAlive || _state.value.isSpeakingTts) return
        ensureRecognizer()
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-419")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "es")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
            // Slightly more generous pause window so "1 Juan [pause] 5 7" stays in one utterance
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 2200L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1500L)
        }
        runCatching {
            recognizer?.startListening(intent)
        }.onFailure {
            _state.value = _state.value.copy(
                isListening = false,
                statusText = "No se pudo iniciar el micrófono. Verifica los permisos.",
            )
        }
    }

    private fun ensureRecognizer() {
        if (recognizer != null) return
        recognizer = SpeechRecognizer.createSpeechRecognizer(context.applicationContext).apply {
            setRecognitionListener(
                object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        _state.value = _state.value.copy(
                            isListening = true,
                            statusText = "En vivo · Escuchando…",
                        )
                    }

                    override fun onBeginningOfSpeech() {
                        _state.value = _state.value.copy(statusText = "Escuchando tu voz…")
                    }

                    override fun onRmsChanged(rmsdB: Float) {
                        val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                        _state.value = _state.value.copy(rmsLevel = normalized)
                    }

                    override fun onBufferReceived(buffer: ByteArray?) = Unit

                    override fun onEndOfSpeech() {
                        _state.value = _state.value.copy(isListening = false, rmsLevel = 0f)
                    }

                    override fun onError(error: Int) {
                        _state.value = _state.value.copy(isListening = false, rmsLevel = 0f)
                        val shouldRestart = keepAlive && error != SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS
                        if (error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
                            keepAlive = false
                            _state.value = _state.value.copy(
                                isLiveLoopActive = false,
                                statusText = "Se requiere permiso de micrófono para el modo En Vivo.",
                            )
                        } else if (shouldRestart) {
                            val delay = if (error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY) 700L else 350L
                            _state.value = _state.value.copy(statusText = "En vivo · Esperando tu voz…")
                            mainHandler.postDelayed({ startSingleListeningSession() }, delay)
                        }
                    }

                    override fun onResults(results: Bundle?) {
                        val hypotheses = results
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.map { it.trim() }
                            ?.filter { it.isNotEmpty() }
                            .orEmpty()
                        _state.value = _state.value.copy(
                            isListening = false,
                            rmsLevel = 0f,
                            partialTranscript = "",
                        )
                        if (hypotheses.isNotEmpty()) {
                            onFinalHypotheses(hypotheses)
                        }
                        if (keepAlive && !_state.value.isSpeakingTts) {
                            mainHandler.postDelayed({ startSingleListeningSession() }, 450L)
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val partials = partialResults
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.map { it.trim() }
                            ?.filter { it.isNotEmpty() }
                            .orEmpty()
                        if (partials.isNotEmpty()) {
                            _state.value = _state.value.copy(partialTranscript = partials.first())
                            onPartialHypotheses(partials)
                        }
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) = Unit
                },
            )
        }
    }

    fun release() {
        keepAlive = false
        mainHandler.removeCallbacksAndMessages(null)
        runCatching { recognizer?.destroy() }
        recognizer = null
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
    }
}
