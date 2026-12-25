# 04. Сценарии и рутины

## Цель

Одна фраза → цепочка действий.  
Как в референсе: «Я собираюсь учиться», «В дорогу», «Режим сна», свои рутины, «Назови это сессия».

## Основные сущности

### Scenario (Сценарий)
Готовая или пользовательская цепочка шагов, запускаемая одной фразой.

```kotlin
data class Scenario(
    val id: String,
    val name: String,                    // «Учёба», «В дорогу»
    val triggerPhrases: List<String>,    // «я собираюсь учиться», «учёба»
    val steps: List<ScenarioStep>,
    val isBuiltIn: Boolean = false,
    val icon: String? = null
)
```

### ScenarioStep
Один шаг цепочки.

```kotlin
sealed class ScenarioStep {
    data class OpenApp(val packageName: String, val appName: String) : ScenarioStep()
    data class SetTimer(val minutes: Int) : ScenarioStep()
    data class SetBrightness(val percent: Int) : ScenarioStep()
    data class ToggleSetting(val setting: String, val enable: Boolean) : ScenarioStep() // wifi, bluetooth, flashlight...
    data class PlayMusic(val query: String? = null) : ScenarioStep()
    data class Speak(val text: String) : ScenarioStep()
    data class Wait(val seconds: Int) : ScenarioStep()
    data class Custom(val description: String) : ScenarioStep() // для будущего agentic
}
```

### Routine (Рутина)
Правило «когда X → сделай Y».

```kotlin
data class Routine(
    val id: String,
    val name: String,
    val trigger: RoutineTrigger,
    val scenarioId: String?,             // или встроенные шаги
    val steps: List<ScenarioStep> = emptyList(),
    val enabled: Boolean = true
)

sealed class RoutineTrigger {
    data class Phrase(val phrases: List<String>) : RoutineTrigger()
    data class Time(val hour: Int, val minute: Int, val days: List<Int>) : RoutineTrigger()
    data class Event(val type: String) : RoutineTrigger() // headphones_connected, charging, etc.
}
```

## Встроенные сценарии (из видео)

| Название       | Триггеры                          | Шаги (пример)                          |
|----------------|-----------------------------------|----------------------------------------|
| Учёба          | «я собираюсь учиться»             | Таймер 40 мин + открыть учебное приложение |
| В дорогу       | «в дорогу», «я собираюсь в дорогу»| Навигатор + адрес дома                 |
| Режим сна      | «режим сна»                       | Музыка, фонарик off, яркость ↓, тишина |
| Режим кино     | «режим кино»                      | Яркость 30%, тишина                    |
| Режим работы   | «режим работы»                    | Тишина, музыка off                     |
| Я ухожу        | «я ухожу»                         | Музыка и фонарик выключаются           |
| Я проснулся    | «я проснулся»                     | Сводка + обычный режим                 |

## «Назови это сессия»

После успешного запуска сценария пользователь может сказать «Назови это сессия».  
Nova запоминает текущую цепочку под новым именем-триггером.

## Хранение

- Встроенные — в коде (BuiltInScenarios)
- Пользовательские — DataStore / JSON файл в filesDir
- Активные рутины — там же

## Запуск

1. Распознанная фраза приходит в `ScenarioEngine`
2. Ищем совпадение по triggerPhrases (нормализация + нечёткий матч)
3. Выполняем шаги последовательно (с возможностью «Стоп»)
4. Логируем результат

## Что реализуется в Этапе 2

- Модели данных
- BuiltInScenarios
- ScenarioRepository (CRUD пользовательских)
- ScenarioEngine (матчинг + выполнение)
- UI: список сценариев, создание/редактирование, запуск
- Интеграция с голосовым вводом (заглушка пока)