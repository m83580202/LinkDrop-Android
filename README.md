# LinkDrop Mobile 0.1 — Android

Android 10+ (API 29), Java, yt-dlp + FFmpeg внутри APK через youtubedl-android 0.18.1. Поддержка ссылок YouTube, Instagram, VK Видео, Rutube и доступных видео Кинопоиска без DRM. Сохранение Downloads/LinkDrop через MediaStore. Прокси не поставляется. Скачивайте только контент, на сохранение которого у вас есть право. Загрузки в фоне не гарантируются.

## Сборка
GitHub Actions → Build LinkDrop APK → Run workflow. После успешного завершения скачайте артефакт LinkDrop-Android-APK и распакуйте app-debug.apk.
Локальная сборка: JDK 17, Android SDK 36, Gradle 8.13, `gradle :app:assembleDebug`.

## Проверки
JVM-тесты распознавания ссылок и форматов прошли. Скачивание на смартфоне не проверено.

## Лицензии
GPL-3.0-or-later, см. COPYING. Зависимости: https://github.com/yausername/youtubedl-android и https://github.com/yt-dlp/yt-dlp ; исходники FFmpeg: https://ffmpeg.org/download.html . Перед распространением APK необходимо выполнить требования лицензий встроенных компонентов и предоставить соответствующие исходники и уведомления.
