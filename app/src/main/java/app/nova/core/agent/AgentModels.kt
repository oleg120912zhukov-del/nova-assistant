package app.nova.core.agent

sealed class AgentIntent {
    data class OpenYouTube(val query: String) : AgentIntent()
    data class OpenMaps(val query: String) : AgentIntent()
    data class OpenSettings(val section: SettingsSection? = null) : AgentIntent()
    data class OpenApp(val appName: String, val packageName: String? = null) : AgentIntent()
    data class SearchWeb(val query: String) : AgentIntent()
    /** Требует AccessibilityService */
    data class ClickText(val text: String) : AgentIntent()
    data object GlobalBack : AgentIntent()
    data object GlobalHome : AgentIntent()
    data class Unknown(val raw: String) : AgentIntent()
}

enum class SettingsSection(val action: String, val label: String) {
    WIFI("android.settings.WIFI_SETTINGS", "Wi‑Fi"),
    BLUETOOTH("android.settings.BLUETOOTH_SETTINGS", "Bluetooth"),
    DISPLAY("android.settings.DISPLAY_SETTINGS", "Экран"),
    SOUND("android.settings.SOUND_SETTINGS", "Звук"),
    BATTERY("android.settings.BATTERY_SAVER_SETTINGS", "Батарея"),
    APPS("android.settings.APPLICATION_SETTINGS", "Приложения"),
    LOCATION("android.settings.LOCATION_SOURCE_SETTINGS", "Геолокация"),
    GENERAL("android.settings.SETTINGS", "Настройки")
}

data class AgentResult(
    val success: Boolean,
    val intent: AgentIntent,
    val message: String,
    val blockedBySafety: Boolean = false,
    val needsAccessibility: Boolean = false
)
