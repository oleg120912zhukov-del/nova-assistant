package app.nova.core.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AsrState {
    IDLE, LISTENING, PROCESSING, ERROR
}

/**
 * ASR на системном SpeechRecognizer.
 * Позже: Sherpa / Whisper offline из ассетов.
 */
class AsrEngine(private val context: Context) {

    private var recognizer: SpeechRecognizer? = null

    private val _state = MutableStateFlow(AsrState.IDLE)
    val state: StateFlow<AsrState> = _state.asStateFlow()

    private val _partial = MutableStateFlow("")
    val partial: StateFlow<String> = _partial.asStateFlow()

    var onFinalResult: ((String) -> Unit)? = null
    var onError: ((String) -> Unit)? = null

    val isAvailable: Boolean
        get() = SpeechRecognizer.isRecognitionAvailable(context)

    fun start() {
        if (!isAvailable) {
            _state.value = AsrState.ERROR
            onError?.invoke("Распознавание речи недоступно на этом устройстве")
            return
        }

        stop()

        recognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
            setRecognitionListener(listener)
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ru-RU")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        }

        _state.value = AsrState.LISTENING
        _partial.value = ""
        recognizer?.startListening(intent)
    }

    fun stop() {
        try {
            recognizer?.stopListening()
            recognizer?.cancel()
            recognizer?.destroy()
        } catch (_: Exception) {}
        recognizer = null
        if (_state.value != AsrState.ERROR) {
            _state.value = AsrState.IDLE
        }
    }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            _state.value = AsrState.LISTENING
        }

        override fun onBeginningOfSpeech() {}

        override fun onRmsChanged(rmsdB: Float) {}

        override fun onBufferReceived(buffer: ByteArray?) {}

        override fun onEndOfSpeech() {
            _state.value = AsrState.PROCESSING
        }

        override fun onError(error: Int) {
            val msg = when (error) {
                SpeechRecognizer.ERROR_AUDIO -> "Ошибка микрофона"
                SpeechRecognizer.ERROR_CLIENT -> "Ошибка клиента"
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Нет разрешения на микрофон"
                SpeechRecognizer.ERROR_NETWORK,
                SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Нет сети для распознавания"
                SpeechRecognizer.ERROR_NO_MATCH -> "Не удалось распознать"
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Распознаватель занят"
                SpeechRecognizer.ERROR_SERVER -> "Ошибка сервера распознавания"
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Тишина — попробуйте ещё раз"
                else -> "Ошибка ASR ($error)"
            }
            Log.w(TAG, msg)
            _state.value = AsrState.ERROR
            onError?.invoke(msg)
        }

        override fun onResults(results: Bundle?) {
            val texts = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val text = texts?.firstOrNull()?.trim().orEmpty()
            _state.value = AsrState.IDLE
            if (text.isNotBlank()) {
                onFinalResult?.invoke(text)
            } else {
                onError?.invoke("Пустой результат")
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val texts = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            _partial.value = texts?.firstOrNull().orEmpty()
        }

        override fun onEvent(eventType: Int, params: Bundle?) {}
    }

    companion object {
        private const val TAG = "AsrEngine"
    }
}