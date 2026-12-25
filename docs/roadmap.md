# Roadmap Nova

## Этапы 1–5 — базовый каркас
**Завершены** (ключи, ассеты, сценарии, Voice ID, агент, Live, характер, память)

## Углубление

### Сделано сейчас
- [x] **LLM-диалог**: Groq → Gemini → GigaChat fallback
- [x] `LlmService` + клиенты (HTTP, без лишних зависимостей)
- [x] `DialogueEngine` — system prompt + память + история
- [x] Live реально отвечает через LLM (нужен хотя бы один ключ)

### Дальше (по приоритету)
1. TTS / ASR пайплайн (голос в обе стороны)
2. Реальные URL моделей и рабочее скачивание ассетов
3. Foreground-сервис + wake-word «Нова»
4. AccessibilityService для глубокого «Сделай сам»
5. Полировка UI и живой орб

Репозиторий: https://github.com/oleg120912zhukov-del/nova-assistant