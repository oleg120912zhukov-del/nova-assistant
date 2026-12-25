# 10. Wake-word и foreground-сервис

## Цель

Nova слушает слово **«Нова»** в фоне и поднимает Live / отвечает.

## Архитектура

### NovaForegroundService
- Тип: `microphone` (Android 14+)
- Постоянное уведомление «Nova слушает»
- Держит процесс живым
- Управляет WakeWordEngine

### WakeWordEngine (этап 1)
Пока без Porcupine / своего DSP:
- Короткий цикл через `SpeechRecognizer` с `EXTRA_PREFER_OFFLINE` где возможно
- Фильтр: итоговая фраза содержит «нова» / «nova»
- При срабатывании → callback → открыть Live или начать VoicePipeline

Позже: Porcupine / openWakeWord / своя модель из ассетов.

### Интеграция с Voice ID
Если «Только мой голос» включён — после wake-word проверка профиля (уже есть заглушка в VoiceIdEngine).

## Разрешения

- `FOREGROUND_SERVICE`
- `FOREGROUND_SERVICE_MICROPHONE`
- `POST_NOTIFICATIONS` (Android 13+)
- `RECORD_AUDIO` (уже есть)

## Ограничения OEM

Xiaomi / Huawei / Samsung часто убивают фон — в UI позже добавим экран «Автозапуск и батарея».