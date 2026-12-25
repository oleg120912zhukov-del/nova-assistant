package app.nova.core.voice

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

enum class TtsState {
    IDLE, SPEAKING, ERROR
}

/**
 * TTS на системном движке Android.
 * Позже: Piper из скачанных ассетов.
 */
class TtsEngine(context: Context) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = TextToSpeech(context.applicationContext, this)
    private var ready = false

    private val _state = MutableStateFlow(TtsState.IDLE)
    val state: StateFlow<TtsState> = _state.asStateFlow()

    var onDone: (() -> Unit)? = null
    var onError: ((String) -> Unit)? = null

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = tts?.setLanguage(Locale("ru", "RU"))
            ready = result != TextToSpeech.LANG_MISSING_DATA &&
                    result != TextToSpeech.LANG_NOT_SUPPORTED
            if (!ready) {
                // Fallback
                tts?.setLanguage(Locale.getDefault())
                ready = true
            }
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    _state.value = TtsState.SPEAKING
                }

                override fun onDone(utteranceId: String?) {
                    _state.value = TtsState.IDLE
                    onDone?.invoke()
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    _state.value = TtsState.ERROR
                    onError?.invoke("TTS error")
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    _state.value = TtsState.ERROR
                    onError?.invoke("TTS error $errorCode")
                }
            })
            Log.d(TAG, "TTS ready")
        } else {
            ready = false
            _state.value = TtsState.ERROR
            Log.e(TAG, "TTS init failed")
        }
    }

    fun speak(text: String) {
        if (!ready || text.isBlank()) {
            onDone?.invoke()
            return
        }
        val id = UUID.randomUUID().toString()
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, id)
    }

    fun stop() {
        tts?.stop()
        _state.value = TtsState.IDLE
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        ready = false
    }

    companion object {
        private const val TAG = "TtsEngine"
    }
}