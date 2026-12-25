package app.nova.core.assets

/**
 * Типы скачиваемых ассетов Nova.
 */
enum class AssetType(val folder: String, val displayName: String) {
    DIALOGUE_MODEL("models/dialogue", "Модель диалога"),
    COMMANDS_MODEL("models/commands", "Модель команд"),
    TTS("tts", "Голос"),
    ASR("asr", "Распознавание речи"),
    VOICE_ID("voice_id", "Узнавание голоса"),
    WAKEWORD("wakeword", "Слово-активатор");
}

/**
 * Состояние ассета на устройстве.
 */
enum class AssetState {
    NOT_DOWNLOADED,
    DOWNLOADING,
    DOWNLOADED,
    READY,
    ERROR,
    UPDATE_AVAILABLE
}