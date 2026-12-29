# aiogram 3 в PyForge

## Требования
- Android 13 или новее
- Телефон arm64
- PyForge с Python 3.14
- Termux

## 1. Скачайте файл
В разделе [Releases](https://github.com/d3660379-rgb/Pyforge/releases) скачайте:
`pydantic_core-2.50.5-cp314-cp314-android_33_arm64_v8a.whl`

Не переименовывайте файл.

## 2. Termux: передайте файл
```
termux-setup-storage
pkg install python
mkdir -p ~/wheels
cp ~/storage/downloads/pydantic_core-*.whl ~/wheels/
termux-wake-lock
python -m http.server 8000 --bind 127.0.0.1 -d ~/wheels
```
Разрешите доступ к файлам и не закрывайте Termux.

## 3. PyForge: установите
В терминале выполните по очереди:
```
pip install http://127.0.0.1:8000/pydantic_core-2.50.5-cp314-cp314-android_33_arm64_v8a.whl
```
```
pip install aiogram pydantic==2.14.4
```
Проверка:
```
python -c "import aiogram; print(aiogram.__version__)"
```
Версия 3.x означает, что всё готово.
В Termux нажмите Ctrl+C и выполните `termux-wake-unlock`.

## Важно
- Не обновляйте `pydantic` отдельно.
- После удаления PyForge установку нужно повторить.
- Не публикуйте токен бота.
- `pydantic-core` собран из исходников в Termux, это не официальная сборка pydantic (лицензия MIT).
