# 03. ModelRouter

## Назначение

Единая точка принятия решения: куда отправить запрос пользователя.

```
User request
    ↓
ModelRouter.decide()
    ↓
┌─────────────┬─────────────┬─────────────┐
│   LOCAL     │   CLOUD     │   HYBRID    │
└─────────────┴─────────────┴─────────────┘
```

## Входные данные для решения

- `RouteMode` (HYBRID / LOCAL / CLOUD)
- Наличие сети
- Наличие и валидность ключей (Groq → Gemini → GigaChat)
- Наличие готовой локальной модели (`AssetState.READY`)
- Настройка «Предпочитать облако»
- Тип запроса (простая команда телефона / сложный диалог / function calling)

## Порядок fallback в HYBRID

1. Если «Предпочитать облако» = true и есть валидный ключ → облако
2. Иначе если есть готовая локальная модель → локально
3. Иначе если есть валидный ключ → облако
4. Иначе → ошибка «Нет доступной модели»

## Порядок выбора облачного провайдера

1. Groq (если ключ есть и валиден)
2. Gemini
3. GigaChat

## Интерфейс

```kotlin
interface ModelRouter {
    suspend fun route(request: UserRequest): RoutingDecision
}

data class RoutingDecision(
    val target: Target,          // LOCAL or CLOUD
    val provider: CloudProvider?, // GROQ / GEMINI / GIGACHAT
    val localModelId: String?,
    val reason: String
)
```

## Реализация (Этап 1.3)

- `DefaultModelRouter`
- Интеграция с `CloudKeyRepository` и `AssetStateStore`
- Логирование решений (для отладки)