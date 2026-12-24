# 02. Скачиваемые ассеты

## Цель

Всё, что можно скачать внутри приложения (как в референсе):

- Модели диалога (Qwen3 0.6B и др.)
- Модели команд (Function-calling)
- Голоса (Piper и другие)
- ASR (распознавание речи)
- Voice ID (CAM++, ERes2NetV2)
- Модели слова-активатора

## Категории

```
assets/
├── models/
│   ├── dialogue/          # диалоговые модели
│   └── commands/          # function-calling
├── tts/                   # голоса
├── asr/                   # распознавание речи
├── voice_id/              # идентификация голоса
└── wakeword/              # слово-активатор
```

## Метаданные ассета (AssetManifest)

```json
{
  "id": "qwen3-0.6b-dialogue",
  "type": "dialogue_model",
  "name": "Qwen3 0.6B",
  "description": "Рекомендуется. Новое поколение, ~4× быстрее 1.5B",
  "size_mb": 397,
  "size_bytes": 416074956,
  "url": "https://...",
  "checksum": "sha256:...",
  "version": "1.0.0",
  "required_ram_mb": 1200,
  "recommended": true,
  "languages": ["ru", "en"],
  "offline": true,
  "min_android_sdk": 26
}
```

## Состояния ассета

```
enum class AssetState {
    NOT_DOWNLOADED,
    DOWNLOADING,      // + progress 0..100
    DOWNLOADED,
    READY,            // распакован + checksum OK
    ERROR,
    UPDATE_AVAILABLE
}
```

## Хранение на устройстве

```
/data/data/<package>/files/
├── assets/
│   ├── models/
│   ├── tts/
│   ├── asr/
│   ├── voice_id/
│   └── wakeword/
├── config/
│   ├── active_models.json
│   └── assets_state.json
└── cache/
```

## Менеджер ассетов (AssetManager)

Обязательные возможности:

1. Список ассетов с размером и статусом
2. Скачивание с прогрессом (уведомление в шторке)
3. Проверка checksum после скачивания
4. Распаковка (если нужно)
5. Удаление
6. Переключение активной модели / голоса
7. Работа в фоне
8. Опционально: запрет скачивания на мобильном интернете / при низкой батарее

## Активные ассеты

Файл `config/active_models.json`:

```json
{
  "dialogue": "qwen3-0.6b-dialogue",
  "commands": "function-gemma",
  "tts": "piper-dmitri",
  "asr": "sherpa-ru",
  "voice_id": "cam-plus-plus",
  "wakeword": "nova-wake-v1"
}
```

## Что реализуется в коде (Этап 1.2)

- `AssetManifest` + `AssetRepository`
- `DownloadManager` (WorkManager)
- `AssetStateStore`
- UI-список ассетов с прогрессом и кнопками «Скачать» / «Удалить» / «Выбрать»
- Проверка checksum и распаковка