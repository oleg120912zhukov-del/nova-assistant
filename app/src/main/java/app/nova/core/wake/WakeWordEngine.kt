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

interface WakeWordBackend {
    fun start()
    fun stop()
    var onWake: (() -> Unit)?
}

/** Offline placeholder — link Porcupine/openWakeWord when model is in assets. */
class PorcupineWakeBackend : WakeWordBackend {
    override var onWake: (() -> Unit)? = null
    override fun start() {
        Log.i("PorcupineWake", "SDK not linked; prefer SystemAsrWakeBackend")
    }
    override fun stop() {}
}

class SystemAsrWakeBackend(private val context: Context) : WakeWordBackend {

    private var recognizer: SpeechRecognizer? = null
    private val handler = Handler(Looper.getMainLooper())
    private var running = false
    override var onWake: (() -> Unit)? = null
    private val patterns = listOf("нова", "nova", "но ва")

    override fun start() {
        if (running) return
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            Log.e(TAG, "SpeechRecognizer unavailable")
            return
        }
        running = true
        startCycle()
    }

    override fun stop() {
        running = false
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

    private fun matches(text: String) =
        patterns.any { text.lowercase().contains(it) }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {}
        override fun onBeginningOfSpeech() {}
        override fun onRmsChanged(rmsdB: Float) {}
        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onEndOfSpeech() {}
        override fun onEvent(eventType: Int, params: Bundle?) {}

        override fun onError(error: Int) {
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
            val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull().orEmpty()
            if (text.isNotBlank() && matches(text)) {
                Log.i(TAG, "Wake: $text")
                onWake?.invoke()
                scheduleRestart(2000)
            } else scheduleRestart(300)
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val text = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull().orEmpty()
            if (text.isNotBlank() && matches(text)) {
                onWake?.invoke()
                destroyRecognizer()
                scheduleRestart(2000)
            }
        }
    }

    companion object {
        private const val TAG = "SystemAsrWake"
    }
}

/** Facade used by NovaForegroundService. */
class WakeWordEngine(
    context: Context,
    private val backend: WakeWordBackend = SystemAsrWakeBackend(context)
) {
    private val _listening = MutableStateFlow(false)
    val listening: StateFlow<Boolean> = _listening.asStateFlow()

    var onWake: (() -> Unit)?
        get() = backend.onWake
        set(value) { backend.onWake = value }

    fun start() {
        backend.start()
        _listening.value = true
    }

    fun stop() {
        backend.stop()
        _listening.value = false
    }
}
