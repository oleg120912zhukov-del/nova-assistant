package app.nova.core.scenarios

import app.nova.core.scenarios.ScenarioStep.*

/**
 * Встроенные сценарии по референсному приложению.
 */
object BuiltInScenarios {

    val all: List<Scenario> = listOf(

        Scenario(
            id = "study",
            name = "Учёба",
            triggerPhrases = listOf(
                "я собираюсь учиться",
                "учёба",
                "начать учёбу",
                "давай учиться"
            ),
            steps = listOf(
                Speak("Хорошо, включаю режим учёбы."),
                SetTimer(40, label = "Учёба"),
                // Пользователь при первом запуске выбирает приложение — пока заглушка
                Custom("Открыть приложение для учёбы (выбирается пользователем)")
            ),
            isBuiltIn = true,
            icon = "menu_book",
            description = "Таймер на 40 минут + приложение для учёбы"
        ),

        Scenario(
            id = "on_the_way",
            name = "В дорогу",
            triggerPhrases = listOf(
                "в дорогу",
                "я собираюсь в дорогу",
                "поехали",
                "выхожу"
            ),
            steps = listOf(
                Speak("Открываю навигатор."),
                Custom("Открыть выбранный навигатор + адрес дома (если сохранён)")
            ),
            isBuiltIn = true,
            icon = "directions_car",
            description = "Навигатор и адрес дома"
        ),

        Scenario(
            id = "sleep",
            name = "Режим сна",
            triggerPhrases = listOf(
                "режим сна",
                "я ложусь спать",
                "спокойной ночи",
                "спать"
            ),
            steps = listOf(
                Speak("Включаю режим сна. Спокойной ночи."),
                ToggleSetting(Setting.FLASHLIGHT, enable = false),
                SetBrightness(5),
                ToggleSetting(Setting.MEDIA_VOLUME_MUTE, enable = true),
                ToggleSetting(Setting.DO_NOT_DISTURB, enable = true)
            ),
            isBuiltIn = true,
            icon = "bedtime",
            description = "Музыка/фонарик выкл, яркость ↓, тишина"
        ),

        Scenario(
            id = "cinema",
            name = "Режим кино",
            triggerPhrases = listOf(
                "режим кино",
                "смотрю кино",
                "фильм"
            ),
            steps = listOf(
                Speak("Режим кино."),
                SetBrightness(30),
                ToggleSetting(Setting.MEDIA_VOLUME_MUTE, enable = false),
                ToggleSetting(Setting.DO_NOT_DISTURB, enable = true)
            ),
            isBuiltIn = true,
            icon = "movie",
            description = "Яркость 30%, тишина"
        ),

        Scenario(
            id = "work",
            name = "Режим работы",
            triggerPhrases = listOf(
                "режим работы",
                "работаю",
                "за работу"
            ),
            steps = listOf(
                Speak("Режим работы."),
                ToggleSetting(Setting.MEDIA_VOLUME_MUTE, enable = true),
                ToggleSetting(Setting.DO_NOT_DISTURB, enable = true)
            ),
            isBuiltIn = true,
            icon = "work",
            description = "Тишина, без музыки"
        ),

        Scenario(
            id = "leaving",
            name = "Я ухожу",
            triggerPhrases = listOf(
                "я ухожу",
                "ухожу",
                "выхожу из дома"
            ),
            steps = listOf(
                Speak("Хорошо, выключаю."),
                ToggleSetting(Setting.FLASHLIGHT, enable = false),
                ToggleSetting(Setting.MEDIA_VOLUME_MUTE, enable = true)
            ),
            isBuiltIn = true,
            icon = "logout",
            description = "Музыка и фонарик выключаются"
        ),

        Scenario(
            id = "woke_up",
            name = "Я проснулся",
            triggerPhrases = listOf(
                "я проснулся",
                "доброе утро",
                "проснулся"
            ),
            steps = listOf(
                Speak("Доброе утро!"),
                ToggleSetting(Setting.DO_NOT_DISTURB, enable = false),
                SetBrightness(60),
                Custom("Сводка дня (уведомления, погода, календарь)")
            ),
            isBuiltIn = true,
            icon = "wb_sunny",
            description = "Сводка + обычный режим"
        )
    )

    fun byId(id: String): Scenario? = all.find { it.id == id }

    fun match(phrase: String): Scenario? {
        val normalized = normalize(phrase)
        return all.firstOrNull { scenario ->
            scenario.triggerPhrases.any { trigger ->
                normalized.contains(normalize(trigger)) || normalize(trigger).contains(normalized)
            }
        }
    }

    fun normalize(text: String): String =
        text.lowercase()
            .replace(Regex("[^а-яa-z0-9\\s]"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
}