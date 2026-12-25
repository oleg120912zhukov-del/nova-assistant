# Roadmap Nova

## Этапы 1–5 — базовый каркас
**Завершены**

## Углубление

- [x] **LLM-диалог** — Groq → Gemini → GigaChat
- [x] **TTS / ASR** — SpeechRecognizer + TextToSpeech, VoicePipeline
- [x] **Wake-word + FGS** — «Нова», foreground service
- [x] **Ассеты (пайплайн)** — симуляция placeholder, реальный HTTP, cancel, маркеры `.ready`
- [ ] Реальные бинарники на CDN (подставить URL + checksum)
- [ ] AccessibilityService для глубокого «Сделай сам»
- [ ] Полировка UI и живой орб
- [ ] Porcupine / offline wake-word

## CI

Сборка APK в Actions пока **на паузе** (упала). Сначала код, потом снова чиним CI.

Репозиторий: https://github.com/oleg120912zhukov-del/nova-assistant
