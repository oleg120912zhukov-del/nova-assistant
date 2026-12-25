# Roadmap Nova

## Этап 1 — Ключи + скачиваемые ассеты + роутер
**Завершён** — Groq / Gemini / GigaChat, AssetManager, ModelRouter, UI

## Этап 2 — Сценарии и рутины
**Завершён** — BuiltInScenarios, Engine, UI

## Этап 3 — Voice ID + калибровка
**Завершён** — VoiceIdEngine, Settings, UI «Голос и слух»

## Этап 4 — «Сделай сам» (agentic)
**Завершён** — AgentEngine, SafetyGuard, YouTube/Maps/Settings/Apps

## Этап 5 — Live, характер, память, оформление
**Завершён**
- [x] LiveSession + LiveState + UI
- [x] CharacterSettings (имя, личность, стиль, порог) + UI
- [x] MemoryRepository (локальные факты) + UI
- [x] Тёмная тема Nova (Deep Ink + Aurora)

---

## Базовый каркас готов

Репозиторий: https://github.com/oleg120912zhukov-del/nova-assistant

### Что дальше (углубление)
1. Реальные URL моделей и голосов + скачивание
2. Подключение LLM (Groq/Gemini/GigaChat) к Live и диалогу
3. TTS / ASR пайплайн
4. AccessibilityService для глубокого «Сделай сам»
5. Foreground-сервис и wake-word
6. Полировка UI и орб

Все изменения вносятся Grok напрямую в этот репозиторий.