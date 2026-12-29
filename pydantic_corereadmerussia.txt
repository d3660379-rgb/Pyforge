# Установка aiogram 3 в PyForge (без Termux)

Теперь установить актуальный aiogram 3 можно напрямую в терминале PyForge всего в две команды — скачивать файлы вручную и настраивать Termux больше не нужно.

## Требования
* Android 13 или новее (архитектура `arm64`)
* Установленный PyForge с Python 3.14
* Доступ в интернет

## Инструкция по установке
Откройте вкладку **«Код» → «Терминал»** в PyForge и выполните по очереди две команды:

**1. Установите собранный пакет `pydantic-core` для Android:**
```bash
pip install https://github.com/d3660379-rgb/Pyforge/releases/download/pydantic-core-2.50.5/pydantic_core-2.50.5-cp314-cp314-android_33_arm64_v8a.whl
```

**2. Установите `aiogram` и совместимую версию `pydantic`:**
```bash
pip install aiogram pydantic==2.14.4
```

## Проверка работы
Выполните в терминале:
```bash
python -c "import aiogram; print(aiogram.__version__)"
```
Если в консоли вывелась версия `3.x.x` — всё готово к запуску ботов.

## Важно
* Не обновляйте `pydantic` отдельно, чтобы не нарушить совместимость с собранным `pydantic-core`.
* При переустановке или удалении PyForge команды нужно выполнить заново.
* `pydantic-core` скомпилирован из исходников под Android (`arm64`, Python 3.14) и распространяется под лицензией MIT.
