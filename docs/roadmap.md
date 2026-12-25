# Roadmap Nova v0.3.0

## Базовый каркас (1–5)
**Завершён**

## Углубление

- [x] LLM (Groq → Gemini → GigaChat)
- [x] TTS / ASR + VoicePipeline
- [x] Wake-word FGS + pluggable backend (System ASR / Porcupine stub)
- [x] Ассеты (simulate + HTTP + catalog.json)
- [x] Accessibility agent (клики, назад, домой)
- [x] NovaOrb
- [x] SetupScreen (микрофон, a11y, батарея)
- [x] Package visibility queries
- [ ] Реальные бинарники на CDN
- [ ] Porcupine native SDK
- [ ] CI: дождаться зелёного APK в Actions

Репозиторий: https://github.com/oleg120912zhukov-del/nova-assistant

## CI

Workflow `Build APK` усилен (JDK 17, SDK 35, licenses, wrapper).  
Артефакт: `nova-debug-apk` при успехе.  
При ошибке — лог `build-log`.
