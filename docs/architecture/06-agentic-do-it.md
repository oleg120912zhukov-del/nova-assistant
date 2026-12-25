# 06. «Сделай сам» (Agentic)

## Цель

Команда со слов **«сделай сам»** → Nova выполняет действие в приложениях:
- находит видео на YouTube
- открывает раздел настроек
- ищет место на карте
- и т.д.

«Стоп» прерывает.  
**Пароли и карты Nova никогда не вводит.**

## Как это работает в референсе

1. Пользователь: «Сделай сам, найди на YouTube видео про котов»
2. Nova понимает intent + параметры
3. Запускает нужное приложение / Intent
4. При необходимости использует AccessibilityService для кликов (спец. возможности)
5. Говорит результат или показывает UI

## Архитектура

### AgentIntent

```kotlin
sealed class AgentIntent {
    data class OpenYouTube(val query: String) : AgentIntent()
    data class OpenMaps(val query: String) : AgentIntent()
    data class OpenSettings(val section: SettingsSection?) : AgentIntent()
    data class OpenApp(val appName: String, val packageName: String? = null) : AgentIntent()
    data class SearchWeb(val query: String) : AgentIntent()
    data class Unknown(val raw: String) : AgentIntent()
}
```

### AgentEngine

1. Парсит фразу после «сделай сам» / «сделай»
2. Определяет intent (правила + позже LLM)
3. Проверяет безопасность (blacklist: password, card, pin, cvv…)
4. Выполняет через Intent / PackageManager / (позже Accessibility)
5. Возвращает AgentResult

### Безопасность (жёсткие правила)

Запрещено:
- ввод текста в поля пароля / PIN / CVV / номер карты
- подтверждение платежей
- отправка сообщений с кодами/паролями
- любые действия, требующие биометрии без явного согласия пользователя в UI

Если intent похож на опасный → отказ с объяснением.

## Разрешения

- `SYSTEM_ALERT_WINDOW` / поверх других приложений (уже в онбординге)
- AccessibilityService (спец. возможности) — для кликов внутри приложений
- Пока на Этапе 4 делаем безопасные Intent-действия без Accessibility

## Что реализуется сейчас

- `AgentIntent` + парсер фраз
- `SafetyGuard`
- `AgentEngine` (YouTube, Maps, Settings, OpenApp, WebSearch)
- UI-заглушка + тест фраз
- Интеграция с ScenarioEngine (шаг Custom может вызывать агента)