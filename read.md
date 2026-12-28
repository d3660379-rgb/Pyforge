
⚡ PyForge — Lightweight Python IDE & 24/7 Micro-Server for Android

PyForge is a fast, modern, and highly optimized open-source Android application for running Python scripts, Telegram bots, and local web servers directly on your smartphone.
No ads, no bloated multi-hundred-megabyte plugins, and no outdated UI. Install packages, host websites on your local network, and keep up to 100 background processes running 24/7.

🚀 Key Features

• 24/7 Server Mode: Keeps CPU and Wi-Fi active (WakeLock) while the screen is off, backed by a persistent foreground notification.
• Smart Battery Guard: Safely stops all running scripts and releases WakeLock automatically if battery drops below 5% while unplugged.
• Local Web Hosting ("Web" Tab): Automatically detects running web servers (Flask, FastAPI, http.server), displays your local Wi-Fi IP address, and lets you open any port in one tap.
• Up to 100 Concurrent Scripts: Manage and monitor multiple background processes simultaneously.
• Built-in Terminal & pip: Clean console output with full text selection/copy support, quick-action shortcuts (git clone, python -V, Ctrl+C), and PyPI package installation.
• Ready-to-Use Templates: Built-in project starters (including a Telegram bot template) so you can launch in seconds.
• One-Tap Background Setup: Direct shortcut to Android's battery optimization whitelist settings.
• Lightweight Native UI: Written in 100% Java with a modern dark interface, an installer under 30 MB, and zero ads.

📱 How PyForge Compares


Feature	PyForge	Traditional Mobile Python IDEs
Ads	❌ Completely ad-free	✅ Banner ads & paywalls
24/7 Background Mode	✅ WakeLock + Battery Guard	⚠️ Killed by OS when screen locks
Local Web Server Tools	✅ Auto port & IP detection	❌ Manual setup required
Multi-Process Execution	✅ Up to 100 scripts at once	⚠️ Limited to 1–2 active tabs
Terminal Text Selection	✅ Free copy & paste	⚠️ Restricted
Source Code	✅ Open-source (GitHub)	❌ Closed-source

🛠 Quick Start

1. Download the latest .apk from the Releases section.
2. Install the app and wait for the initial Python environment setup to complete.
3. Open the 24/7 tab and tap Disable Battery Optimization (on MIUI, HyperOS, EMUI, or OneUI, it is also recommended to enable Autostart in system settings and lock the app in Recent Apps).
4. Pick a starter template in the Projects tab or install packages in the Terminal (e.g., pip install pyTelegramBotAPI or pip install aiogram==2.25.1).
5. Run your script and toggle 24/7 Server Mode on.
Tip for Web Hosting: To access your local website from other devices on the same Wi-Fi network, bind your server to 0.0.0.0 (for example, app.run(host="0.0.0.0", port=3000)).

⚠️ Project Status

PyForge is currently in active demo development with all core features unlocked and free to use. Future updates include PyForge Lite—an ultra-compact build tailored for low-storage devices.
Found a bug or have a feature request? Feel free to open an issue in the Issues tab.

📄 License & Attribution

This project's source code is licensed under the Apache License 2.0 (see the LICENSE file for details).
The PyForge name, logo, and original builds belong to the repository author. If you fork or redistribute modified versions, clear attribution and a link to the original repository are required.
