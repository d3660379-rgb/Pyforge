# aiogram 3 in PyForge

## Requirements
- Android 13 or newer
- arm64 device
- PyForge with Python 3.14
- Termux

## 1. Download the file
Get this file from [Releases](https://github.com/d3660379-rgb/Pyforge/releases):
`pydantic_core-2.50.5-cp314-cp314-android_33_arm64_v8a.whl`

Do not rename it.

## 2. Termux: serve the file
```
termux-setup-storage
pkg install python
mkdir -p ~/wheels
cp ~/storage/downloads/pydantic_core-*.whl ~/wheels/
termux-wake-lock
python -m http.server 8000 --bind 127.0.0.1 -d ~/wheels
```
Allow storage access and keep Termux running.

## 3. PyForge: install
Run these one at a time in the terminal:
```
pip install http://127.0.0.1:8000/pydantic_core-2.50.5-cp314-cp314-android_33_arm64_v8a.whl
```
```
pip install aiogram pydantic==2.14.4
```
Check:
```
python -c "import aiogram; print(aiogram.__version__)"
```
If it prints 3.x, you're done.
Then press Ctrl+C in Termux and run `termux-wake-unlock`.

## Notes
- Do not upgrade `pydantic` separately.
- If you uninstall PyForge, repeat the installation.
- Never share your bot token.
- `pydantic-core` was built from source in Termux. It is not an official pydantic build (MIT license).
