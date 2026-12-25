# 09. TTS и ASR

## Цель

Голос в обе стороны:
- **ASR** — речь пользователя → текст
- **TTS** — ответ Nova → речь

## Стратегия (этап 1)

Пока без тяжёлых локальных моделей в runtime:

| Направление | Реализация сейчас | Позже |
|-------------|-------------------|-------|
| ASR | `SpeechRecognizer` (Android system / Google) | Sherpa / Whisper offline |
| TTS | `TextToSpeech` (Android system) | Piper (скачиваемые голоса) |

Локальные Piper / Sherpa уже есть в AssetCatalog — подключим, когда ассеты начнут реально скачиваться.

## Компоненты

### AsrEngine
- Старт / стоп прослушивания
- Partial + final results
- Ошибки (нет разрешения, нет сети для cloud ASR)

### TtsEngine
- Говорит текст
- Очередь / stop
- Выбор языка (ru-RU)
- Callbacks: onStart, onDone

### VoicePipeline
Связывает LiveSession + DialogueEngine + ASR + TTS:

```
Listening → ASR final → DialogueEngine → TTS → Listening
```

## Разрешения

`RECORD_AUDIO` — обязательно для ASR.