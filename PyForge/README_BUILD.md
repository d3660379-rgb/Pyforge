# PyForge 1.0: сборка

## Что нужно
- Gradle 9.9.4 и Android Gradle Plugin 9.5.3 (уже прописаны в проекте)
- Свежая Android Studio с JDK 17+ и интернет при первой сборке
- SDK Manager → SDK Tools: **Android SDK Build-Tools 36.0.0**
- SDK Manager → SDK Platforms: **Android 16 (API 36)**
- SDK Manager → SDK Tools → Show Package Details → **NDK 28.2.13676358**
- Телефон ARM64 с Android 8.0+ (эмулятор x86_64 не подойдёт)

## Сборка
Android Studio: **Open** → папка `PyForge` → дождаться Sync → **Build → Build APK(s)**.

Командная строка:

    echo "sdk.dir=/путь/к/Android/Sdk" > local.properties
    ./gradlew assembleDebug          # Windows: gradlew.bat assembleDebug

APK: `app/build/outputs/apk/debug/app-debug.apk`

## Где бинарник Python
Его **нет в архиве**, и вручную класть ничего не нужно. Задача `preparePython`
(`app/python.gradle`) при первой сборке:

1. скачивает официальный CPython `python-3.14.11-aarch64-linux-android.tar.gz` с python.org;
2. кладёт `libpython3.14.so` и библиотеки в `jniLibs`;
3. компилирует лаунчер `app/src/main/cpp/launcher.c` в **`libpython3.so`**
   (в официальном пакете нет исполняемого файла `python`);
4. упаковывает stdlib, `pip` и `certifi` (с PyPI) в `assets/python.zip`.

**Нет доступа к python.org:** скачайте архив сами и положите в `.python-cache/`
с тем же именем. Wheel-файлы pip и certifi кладутся туда же.

**Готовый лаунчер** уже лежит в `app/src/main/jniLibs` (исходник: `app/src/main/cpp/start-prebuilt.c`).

**Свой бинарник:** положите его в `app/src/main/jniLibs/arm64-v8a/libpython3.so`.
Это должен быть PIE-исполняемый файл, собранный с `libpython3.14.so` той же версии,
а не одноимённая библиотека из архива python.org. Stdlib и `.so` всё равно берутся из архива.

SHA-256 архива можно указать в `gradle.properties` (`pythonSha256`) для проверки загрузки.

## Что проверено, а что нет
Проверено вне Android: логика ядра (порты, буфер логов, Battery Guard, рестарты,
разбор команд), три одновременных процесса с мягкой остановкой на Linux, задача Gradle
на имитации пакета Python и NDK, ссылки на ресурсы.

**Не проверено:** компиляция APK и работа на устройстве (здесь нет Android SDK).
Возможны ошибки первой сборки: пришлите их текст.

Первый тест на телефоне: терминал → `python -V`, `pip install requests`; шаблон
«Веб-сервер» → Запуск → кнопка «Открыть localhost:3000»; Стоп.

## Ограничения Android
- **Пакеты с C/Rust-кодом** ставятся, только если есть wheel для Android. Без него
  могут не установиться FastAPI и aiogram (зависят от `pydantic-core`), поэтому
  шаблон бота сделан на `pyTelegramBotAPI`.
- **git** заменён загрузкой снимка репозитория (GitHub, GitLab, Codeberg), без истории,
  commit и push.
- **Фоновые процессы:** Android 12+ может убивать дочерние процессы (общий лимит около 32),
  а прошивки производителей бывают ещё строже.
- **Wi-Fi lock:** на Android 14+ режим HIGH_PERF заменён системой на low-latency
  и может не действовать при выключенном экране.
- `multiprocessing` на Android не поддерживается.
- **CPU** на дашборде показывает нагрузку только процессов PyForge.
- **Google Play:** скачивание исполняемого кода (`pip`), `specialUse` service и запрос
  исключения из оптимизации батареи могут не пройти модерацию.

## Тарифы
Всё открыто. Чтобы включить платный тариф: проверка покупки в `SubscriptionManager`,
`FeatureFlags.ENFORCE_TIERS = true`, нужный тариф у каждой функции в `FeatureFlags.Feature`.
