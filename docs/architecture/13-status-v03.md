# Nova v0.3 — снимок

## Модули

| Модуль | Статус |
|--------|--------|
| Ключи Groq/Gemini/GigaChat | ok |
| ModelRouter | ok |
| AssetManager + simulate | ok |
| catalog.json | ok |
| Scenarios | ok |
| Voice ID (stub model) | ok |
| Agent + Accessibility | ok |
| Live + ASR/TTS | ok |
| Wake FGS | ok (System ASR) |
| Porcupine | stub only |
| Orb UI | ok |
| Setup permissions | ok |
| CI APK | workflow ready, verify in Actions |

## Как собрать APK

1. Actions → Build APK → дождаться success
2. Artifact `nova-debug-apk`
3. Или локально: `./gradlew assembleDebug`

## Известные ограничения

- Модели/голоса без CDN — только симуляция download
- Wake на системном ASR (сеть, батарея)
- OEM убивает FGS без автозапуска
