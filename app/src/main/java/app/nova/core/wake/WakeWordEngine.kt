package app.nova.core.wake

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Простой wake-word на системном SpeechRecognizer.
 * Ищет «нова» / «nova» в распознанной фразе.
 * Позже заменить на Porcupine / openWakeWord.
 */
class WakeWordEngine(private val context: Context) {

    private var recognizer: SpeechRecognizer? = null
    private val handler = Handler(Looper.getMainLooper())
    private var running = false

    private val _listening = MutableStateFlow(false)
    val listening: StateFlow<Boolean> = _listening.asStateFlow()

    var onWake: (() -> Unit)? = null

    private val wakePatterns = listOf("нова", "nova", "но ва")

    fun start() {
        if (running) return
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            Log.e(TAG, "SpeechRecognizer unavailable")
            return
        }
        running = true
        _listening.value = true
        startCycle()
    }

    fun stop() {
        running = false
        _listening.value = false
        handler.removeCallbacksAndMessages(null)
        destroyRecognizer()
    }

    private fun startCycle() {
        if (!running) return
        destroyRecognizer()

        recognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
            setRecognitionListener(listener)
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ru-RU")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            // Короткое окно — меньше батареи, чаще перезапуск
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1500L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1000L)
        }

        try {
            recognizer?.startListening(intent)
        } catch (e: Exception) {
            Log.e(TAG, "startListening failed", e)
            scheduleRestart(1500)
        }
    }

    private fun scheduleRestart(delayMs: Long = 400) {
        if (!running) return
        handler.postDelayed({ startCycle() }, delayMs)
    }

    private fun destroyRecognizer() {
        try {
            recognizer?.stopListening()
            recognizer?.cancel()
            recognizer?.destroy()
        } catch (_: Exception) {}
        recognizer = null
    }

    private fun matchesWake(text: String): Boolean {
        val lower = text.lowercase().trim()
        return wakePatterns.any { lower.contains(it) }
    }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {}
        override fun onBeginningOfSpeech() {}
        override fun onRmsChanged(rmsdB: Float) {}
        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onEndOfSpeech() {}

        override fun onError(error: Int) {
            // Тишина / no match — норма, перезапускаем
            scheduleRestart(
                when (error) {
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> 1000
                    SpeechRecognizer.ERROR_NETWORK,
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> 2000
                    else -> 500
                }
            )
        }

        override fun onResults(results: Bundle?) {
            val texts = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val text = texts?.firstOrNull().orEmpty()
            if (text.isNotBlank() && matchesWake(text)) {
                Log.i(TAG, "Wake word detected: $text")
                onWake?.invoke()
                // Пауза, чтобы не зациклиться на том же «Нова»
                scheduleRestart(2000)
            } else {
                scheduleRestart(300)
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val texts = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val text = texts?.firstOrNull().orEmpty()
            if (text.isNotBlank() && matchesWake(text)) {
                Log.i(TAG, "Wake word (partial): $text")
                onWake?.invoke()
                destroyRecognizer()
                scheduleRestart(2000)
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) {}
    }

    companion object {
        private const val TAG = "WakeWordEngine"
    }
}