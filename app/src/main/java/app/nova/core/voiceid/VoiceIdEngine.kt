package app.nova.core.voiceid

import android.content.Context
import android.util.Log
import app.nova.core.assets.AssetManager
import app.nova.core.assets.AssetState
import app.nova.core.assets.AssetType
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.util.UUID

/**
 * Движок Voice ID.
 *
 * Сейчас:
 * - полный поток калибровки (UI + сохранение профиля)
 * - проверка «только мой голос»
 * - реальная нейросеть (CAM++ / ERes2NetV2) будет подключена,
 *   когда появятся бинарники моделей. Пока — заглушка эмбеддинга.
 */
class VoiceIdEngine(
    private val context: Context,
    private val settingsStore: VoiceIdSettingsStore,
    private val assetManager: AssetManager
) {

    private val _calibrationState = MutableStateFlow<CalibrationState>(CalibrationState.Idle)
    val calibrationState: StateFlow<CalibrationState> = _calibrationState.asStateFlow()

    private val profileDir: File
        get() = File(context.filesDir, "voice_id").also { it.mkdirs() }

    /**
     * Нужна ли скачанная модель Voice ID.
     */
    suspend fun isModelReady(): Boolean {
        return assetManager.isReady(AssetType.VOICE_ID)
    }

    /**
     * Запуск калибровки.
     * Пользователь должен сказать «Нова» несколько раз + фразы.
     */
    suspend fun startCalibration(sampleCount: Int = 5) {
        if (_calibrationState.value is CalibrationState.Recording) return

        if (!isModelReady()) {
            _calibrationState.value = CalibrationState.Error(
                "Сначала скачайте модель Voice ID в разделе «ИИ и модели»"
            )
            return
        }

        _calibrationState.value = CalibrationState.Preparing

        // Имитация записи сэмплов (в реале — AudioRecord)
        val samples = mutableListOf<ByteArray>()
        for (i in 1..sampleCount) {
            _calibrationState.value = CalibrationState.Recording(
                current = i,
                total = sampleCount,
                prompt = if (i <= 3) "Скажите «Нова»" else "Прочитайте любую фразу"
            )
            // Здесь будет реальная запись 2–3 секунд
            delay(2200)
            samples.add(ByteArray(16000)) // placeholder PCM
        }

        _calibrationState.value = CalibrationState.Processing

        // Извлечение эмбеддинга (заглушка)
        val embedding = extractEmbeddingPlaceholder(samples)
        val profileId = UUID.randomUUID().toString()
        val embeddingFile = File(profileDir, "$profileId.emb")
        embeddingFile.writeBytes(embedding)

        val profile = VoiceProfile(
            id = profileId,
            samplesCount = sampleCount,
            embeddingPath = embeddingFile.absolutePath
        )

        settingsStore.markProfileCreated(profile.id, profile.samplesCount)

        _calibrationState.value = CalibrationState.Done(profile)
        Log.d(TAG, "Voice profile created: ${profile.id}")
    }

    fun cancelCalibration() {
        _calibrationState.value = CalibrationState.Idle
    }

    /**
     * Проверка, принадлежит ли аудиофрагмент владельцу.
     * Вызывается после срабатывания wake-word.
     */
    suspend fun checkVoice(audioPcm: ByteArray): VoiceCheckResult {
        val settings = settingsStore.getSettings()

        if (!settings.onlyMyVoice) {
            return VoiceCheckResult(
                accepted = true,
                similarity = 1f,
                threshold = 0f,
                reason = "Режим «Только мой голос» выключен"
            )
        }

        if (!settings.hasProfile) {
            return VoiceCheckResult(
                accepted = false,
                similarity = 0f,
                threshold = settings.sensitivity.threshold,
                reason = "Профиль голоса не записан"
            )
        }

        // Заглушка: в реале загружаем embedding и считаем cosine similarity
        val similarity = 0.78f // placeholder
        val threshold = settings.sensitivity.threshold
        val accepted = similarity >= threshold

        return VoiceCheckResult(
            accepted = accepted,
            similarity = similarity,
            threshold = threshold,
            reason = if (accepted) "Голос совпал" else "Голос не совпал (similarity=$similarity)"
        )
    }

    suspend fun deleteProfile() {
        profileDir.listFiles()?.forEach { it.delete() }
        settingsStore.clearProfile()
        _calibrationState.value = CalibrationState.Idle
    }

    private fun extractEmbeddingPlaceholder(samples: List<ByteArray>): ByteArray {
        // В будущем: прогон через CAM++ / ERes2NetV2
        // Сейчас просто детерминированный «эмбеддинг» из размера
        val size = 192 // типичный размер speaker embedding
        return ByteArray(size) { (it * 7 + samples.size).toByte() }
    }

    sealed class CalibrationState {
        data object Idle : CalibrationState()
        data object Preparing : CalibrationState()
        data class Recording(val current: Int, val total: Int, val prompt: String) : CalibrationState()
        data object Processing : CalibrationState()
        data class Done(val profile: VoiceProfile) : CalibrationState()
        data class Error(val message: String) : CalibrationState()
    }

    companion object {
        private const val TAG = "VoiceIdEngine"
    }
}