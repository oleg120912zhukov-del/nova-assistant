package app.nova.core.assets

/**
 * Метаданные скачиваемого ассета.
 * Источник правды — удалённый каталог (пока захардкожен, позже — JSON с сервера).
 */
data class AssetManifest(
    val id: String,
    val type: AssetType,
    val name: String,
    val description: String,
    val sizeBytes: Long,
    val url: String,
    val checksumSha256: String,
    val version: String,
    val requiredRamMb: Int = 0,
    val recommended: Boolean = false,
    val languages: List<String> = listOf("ru"),
    val offline: Boolean = true,
    val minSdk: Int = 26
) {
    val sizeMb: Int get() = (sizeBytes / (1024 * 1024)).toInt()

    val sizeLabel: String
        get() = when {
            sizeMb >= 1024 -> "%.1f ГБ".format(sizeMb / 1024.0)
            sizeMb > 0 -> "$sizeMb МБ"
            else -> "${sizeBytes / 1024} КБ"
        }
}