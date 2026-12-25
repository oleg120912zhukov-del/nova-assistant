# 11. Ассеты — углубление

## Проблема

Полноценные GGUF/Piper (сотни МБ) пока не хостятся. Нужен рабочий пайплайн:

1. **Симуляция** для `example.com` / `checksum=placeholder` — прогресс → READY (тесты UI)
2. **Реальные URL** — OkHttp + checksum, когда файлы появятся
3. **Каталог** — локальный JSON в `assets/catalog.json` + возможность подтянуть remote

## Поведение download()

```
if url содержит example.com ИЛИ checksum == placeholder:
    simulateDownload()  // 0→100%, ~1.5s, файл-маркер на диске
else:
    realHttpDownload() + optional sha256
```

Маркер: `files/assets/{type}/{id}/.ready` + meta.json

## Активация

`setActive(id)` — один активный ассет на `AssetType`.

## Дальше

- Хостинг на GitHub Releases / R2 / HuggingFace
- Подставить реальные checksum
- Piper/Sherpa runtime поверх скачанных файлов