# 08. LLM-диалог

## Цель

Nova реально отвечает через облачные модели по приоритету:

1. **Groq** (основной)
2. **Gemini** (запасной)
3. **GigaChat** (для РФ)

Используется уже готовый `ModelRouter` + ключи из KeyStore.

## Поток

```
Пользователь → Live / текст
       ↓
CharacterSettings.buildSystemPrompt()
       ↓
MemoryRepository (последние факты) → context
       ↓
ModelRouter.chat(messages)
       ↓
Groq → (fail) Gemini → (fail) GigaChat
       ↓
Ответ → LiveSession / UI
```

## Компоненты

### LlmClient
Единый интерфейс:
```kotlin
suspend fun chat(system: String, messages: List<ChatMessage>): String
```

Реализации: `GroqClient`, `GeminiClient`, `GigaChatClient`.

### DialogueEngine
- Собирает system prompt + память
- Держит историю (последние N реплик)
- Вызывает ModelRouter
- Пишет ответ в LiveSession

## Безопасность

- Ключи только из EncryptedSharedPreferences
- Никогда не логируем полный ключ
- Таймаут 20–30 с, retry 1 раз на провайдера