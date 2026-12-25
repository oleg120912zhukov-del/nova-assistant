package app.nova.core.assets

/**
 * Каталог доступных ассетов.
 * Сейчас — статический список по референсному приложению.
 * Позже можно заменить на загрузку JSON с сервера.
 *
 * Важно: реальные URL и checksum пока placeholder.
 * Когда будут готовы файлы — подставим настоящие.
 */
object AssetCatalog {

    val all: List<AssetManifest> = listOf(

        // ─── Модели диалога ───────────────────────────────────────
        AssetManifest(
            id = "qwen3-0.6b-dialogue",
            type = AssetType.DIALOGUE_MODEL,
            name = "Qwen3 0.6B",
            description = "Рекомендуется. Новое поколение, ~4× быстрее 1.5B. Для голоса.",
            sizeBytes = 397L * 1024 * 1024,
            url = "https://example.com/assets/qwen3-0.6b-dialogue.gguf", // TODO: real URL
            checksumSha256 = "placeholder",
            version = "1.0.0",
            requiredRamMb = 1200,
            recommended = true,
            languages = listOf("ru", "en")
        ),

        // ─── Модели команд ────────────────────────────────────────
        AssetManifest(
            id = "function-gemma",
            type = AssetType.COMMANDS_MODEL,
            name = "FunctionGemma",
            description = "Tool-calling. LiteRT ~280–300 МБ",
            sizeBytes = 300L * 1024 * 1024,
            url = "https://example.com/assets/function-gemma.bin",
            checksumSha256 = "placeholder",
            version = "1.0.0",
            requiredRamMb = 800,
            recommended = true
        ),

        // ─── Голоса (TTS) ─────────────────────────────────────────
        AssetManifest(
            id = "piper-dmitri",
            type = AssetType.TTS,
            name = "Дмитрий",
            description = "Спокойный мужской голос",
            sizeBytes = 63L * 1024 * 1024,
            url = "https://example.com/assets/piper-dmitri.tar.gz",
            checksumSha256 = "placeholder",
            version = "1.0.0",
            recommended = true
        ),
        AssetManifest(
            id = "piper-denis",
            type = AssetType.TTS,
            name = "Денис",
            description = "Мягкий мужской голос",
            sizeBytes = 21L * 1024 * 1024,
            url = "https://example.com/assets/piper-denis.tar.gz",
            checksumSha256 = "placeholder",
            version = "1.0.0"
        ),
        AssetManifest(
            id = "piper-ruslan",
            type = AssetType.TTS,
            name = "Руслан",
            description = "Низкий мужской голос",
            sizeBytes = 21L * 1024 * 1024,
            url = "https://example.com/assets/piper-ruslan.tar.gz",
            checksumSha256 = "placeholder",
            version = "1.0.0"
        ),

        // ─── ASR ──────────────────────────────────────────────────
        AssetManifest(
            id = "sherpa-ru",
            type = AssetType.ASR,
            name = "Sherpa RU",
            description = "Распознавание речи (русский)",
            sizeBytes = 45L * 1024 * 1024,
            url = "https://example.com/assets/sherpa-ru.tar.gz",
            checksumSha256 = "placeholder",
            version = "1.0.0",
            recommended = true
        ),

        // ─── Voice ID ─────────────────────────────────────────────
        AssetManifest(
            id = "cam-plus-plus",
            type = AssetType.VOICE_ID,
            name = "CAM++",
            description = "Для режима «Только мой голос»",
            sizeBytes = 28L * 1024 * 1024,
            url = "https://example.com/assets/cam-plus-plus.bin",
            checksumSha256 = "placeholder",
            version = "1.0.0",
            recommended = true
        ),
        AssetManifest(
            id = "eres2netv2",
            type = AssetType.VOICE_ID,
            name = "ERes2NetV2",
            description = "Точная проверка голоса",
            sizeBytes = 15L * 1024 * 1024,
            url = "https://example.com/assets/eres2netv2.bin",
            checksumSha256 = "placeholder",
            version = "1.0.0"
        )
    )

    fun byId(id: String): AssetManifest? = all.find { it.id == id }

    fun byType(type: AssetType): List<AssetManifest> = all.filter { it.type == type }

    fun recommended(): List<AssetManifest> = all.filter { it.recommended }
}