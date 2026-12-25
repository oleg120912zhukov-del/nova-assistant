package app.nova.core.agent

/**
 * Парсер фраз вида «сделай сам …» / «сделай …».
 * Позже можно заменить/дополнить LLM.
 */
object AgentParser {

    private val prefixRegex = Regex(
        "^(сделай\\s+сам|сделай|открой|найди|покажи|запусти)\\s+",
        RegexOption.IGNORE_CASE
    )

    fun parse(raw: String): AgentIntent {
        val cleaned = raw.trim()
            .replace(prefixRegex, "")
            .trim()
            .ifBlank { raw.trim() }

        val lower = cleaned.lowercase()

        // YouTube
        if (lower.contains("youtube") || lower.contains("ютуб") || lower.contains("видео")) {
            val query = cleaned
                .replace(Regex("(?i)(на\\s+)?(youtube|ютуб(е)?)"), "")
                .replace(Regex("(?i)видео\\s*(про|о)?"), "")
                .trim()
                .ifBlank { cleaned }
            return AgentIntent.OpenYouTube(query)
        }

        // Maps / навигация
        if (lower.contains("карт") || lower.contains("навигатор") ||
            lower.contains("маршрут") || lower.contains("где ") ||
            lower.contains("как добраться") || lower.contains("maps")
        ) {
            val query = cleaned
                .replace(Regex("(?i)(на\\s+)?(карте|картах|maps|навигаторе?)"), "")
                .replace(Regex("(?i)(найди|покажи|открой)"), "")
                .trim()
                .ifBlank { cleaned }
            return AgentIntent.OpenMaps(query)
        }

        // Настройки
        if (lower.contains("настройк") || lower.contains("settings")) {
            val section = when {
                lower.contains("wi-fi") || lower.contains("вай-фай") || lower.contains("wifi") ->
                    SettingsSection.WIFI
                lower.contains("bluetooth") || lower.contains("блютуз") ->
                    SettingsSection.BLUETOOTH
                lower.contains("экран") || lower.contains("яркость") || lower.contains("display") ->
                    SettingsSection.DISPLAY
                lower.contains("звук") || lower.contains("sound") ->
                    SettingsSection.SOUND
                lower.contains("батарей") || lower.contains("battery") ->
                    SettingsSection.BATTERY
                lower.contains("приложен") || lower.contains("apps") ->
                    SettingsSection.APPS
                lower.contains("геолокац") || lower.contains("location") || lower.contains("местоположен") ->
                    SettingsSection.LOCATION
                else -> SettingsSection.GENERAL
            }
            return AgentIntent.OpenSettings(section)
        }

        // Поиск в интернете
        if (lower.startsWith("в гугле") || lower.startsWith("в google") ||
            lower.contains("погугли") || lower.contains("найди в интернете") ||
            lower.contains("search")
        ) {
            val query = cleaned
                .replace(Regex("(?i)(в\\s+)?(гугле|google|интернете?)"), "")
                .replace(Regex("(?i)(погугли|найди|search)"), "")
                .trim()
                .ifBlank { cleaned }
            return AgentIntent.SearchWeb(query)
        }

        // Открыть приложение по имени
        if (lower.startsWith("приложение") || lower.contains("открой ")) {
            val appName = cleaned
                .replace(Regex("(?i)(открой\\s+)?(приложение\\s+)?"), "")
                .trim()
            if (appName.isNotBlank()) {
                return AgentIntent.OpenApp(appName)
            }
        }

        // Если ничего не подошло — неизвестный intent
        return AgentIntent.Unknown(cleaned)
    }

    /**
     * Проверяет, является ли фраза командой «сделай сам».
     */
    fun isAgentCommand(phrase: String): Boolean {
        val lower = phrase.lowercase().trim()
        return lower.startsWith("сделай сам") ||
                lower.startsWith("сделай ") ||
                lower.startsWith("открой ") ||
                lower.startsWith("найди ") ||
                lower.startsWith("покажи ")
    }
}