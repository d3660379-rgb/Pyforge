# Installing aiogram 3 in PyForge (No Termux Required)

You can now install the latest **aiogram 3** directly inside the PyForge terminal in just two commands—no manual file downloads or Termux setup needed.

## Requirements
* Android 13 or newer (`arm64` architecture)
* PyForge installed with Python 3.14
* Internet connection

## Installation Guide
Open the **Code → Terminal** tab in PyForge and run the following two commands one by one:

**1. Install the prebuilt `pydantic-core` wheel for Android:**
```bash
pip install https://github.com/d3660379-rgb/Pyforge/releases/download/pydantic-core-2.50.5/pydantic_core-2.50.5-cp314-cp314-android_33_arm64_v8a.whl
```

**2. Install `aiogram` and a compatible `pydantic` version:**
```bash
pip install aiogram pydantic==2.14.4
```

## Verify Installation
Run this check in the terminal:
```bash
python -c "import aiogram; print(aiogram.__version__)"
```
If the console outputs `3.x.x`, everything is ready to run your bots.

## Important Notes
* Do not upgrade `pydantic` separately, as it may break compatibility with the prebuilt `pydantic-core` binary.
* You will need to repeat these steps if you reinstall or clear data for PyForge.
* `pydantic-core` was compiled from source for Android (`arm64`, Python 3.14) and is distributed under the MIT License.
