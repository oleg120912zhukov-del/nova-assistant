package app.nova.core.voiceid

import java.util.UUID

/**
 * Профиль голоса владельца.
 */
data class VoiceProfile(
    val id: String = UUID.randomUUID().toString(),
    val createdAt: Long = System.currentTimeMillis(),
    val samplesCount: Int,
    val embeddingPath: String,
    val isActive: Boolean = true
)

/**
 * Чувствительность Voice ID.
 */
enum class VoiceSensitivity(val threshold: Float, val label: String) {
    LOW(0.55f, "Низкая"),
    MEDIUM(0.70f, "Средняя"),
    HIGH(0.82f, "Высокая")
}

/**
 * Настройки Voice ID.
 */
data class VoiceIdSettings(
    val onlyMyVoice: Boolean = false,
    val sensitivity: VoiceSensitivity = VoiceSensitivity.MEDIUM,
    val hasProfile: Boolean = false
)

/**
 * Результат проверки голоса.
 */
data class VoiceCheckResult(
    val accepted: Boolean,
    val similarity: Float,
    val threshold: Float,
    val reason: String
)