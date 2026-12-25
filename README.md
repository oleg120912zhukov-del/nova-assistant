# Nova

Голосовой AI-ассистент для Android (Kotlin + Compose).

**Groq → Gemini → GigaChat**, локальные ассеты, сценарии, Voice ID, «Сделай сам», Live, wake-word.

## Скачать APK (GitHub Actions)

1. Открой **Actions**: https://github.com/oleg120912zhukov-del/nova-assistant/actions  
2. Workflow **Build APK** → последний успешный run (зелёная галочка)  
3. Внизу **Artifacts** → `nova-debug-apk` → скачать zip  
4. Внутри zip: `app-debug.apk` (package `app.nova.debug`)

Если run красный — открой лог шага **Build debug APK** и пришли текст ошибки.

Ручной запуск: Actions → Build APK → **Run workflow**.

## Сборка локально

```bash
./gradlew assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

Нужны JDK 17 + Android SDK (API 35).

## Статус

Каркас этапов 1–5 + LLM + ASR/TTS + wake-word FGS.  
CI: `.github/workflows/build-apk.yml`

Репозиторий ведётся через Grok.
