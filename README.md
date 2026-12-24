<div align="center">

<img src="docs/play_store_icon_512.png" alt="Hidaya App Icon" width="112" height="112" />

# Hidaya

**Calm, offline-first Islamic worship companion for Android.**  
Developed by **BootScreen**

[![Android](https://img.shields.io/badge/Android-API%2026%2B-2E9E6B?style=flat-square&logo=android&logoColor=white)](https://github.com/rahilanw4r/hidaya/releases)
[![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Release](https://img.shields.io/github/v/release/rahilanw4r/hidaya?style=flat-square&color=E0B861&label=Release)](https://github.com/rahilanw4r/hidaya/releases)
[![Telegram](https://img.shields.io/badge/Telegram-@BootScreenLabs-26A5E4?style=flat-square&logo=telegram&logoColor=white)](https://t.me/BootScreenLabs)

[Download APK](https://github.com/rahilanw4r/hidaya/releases) • [Privacy Policy](docs/PRIVACY_POLICY.md) • [Telegram Channel](https://t.me/BootScreenLabs) • [Support](mailto:bootsreencircle@gmail.com)

<br />

<img src="docs/play_store_feature_graphic_1024x500.png" alt="Hidaya Feature Graphic" width="100%" />

</div>

---

## About Hidaya

**Hidaya** (meaning *guidance*) is a clean, minimal, privacy-respecting Islamic app built with Kotlin and Jetpack Compose. It requires **no account, login, or tracking** — core daily worship tools work offline and on-device.

- **Developer:** BootScreen
- **Package / Application ID:** `com.bootscreen.hidaya`
- **Minimum Android Version:** Android 8.0 (API 26)
- **Target / Compile SDK:** API 36

---

## Features

### Prayer Times & Qibla
- **On-device prayer calculations** powered by `adhan-kotlin` (Fajr, Sunrise, Dhuhr, Asr, Maghrib, Sunset, and Isha) with live countdown.
- Configurable calculation methods, Asr madhab, high-latitude adjustment, manual minute offsets, and notification alerts.
- **Live Qibla compass** using the device rotation vector sensor with magnetic declination correction, bearing in degrees, distance to the Kaaba (km / miles), and haptic tick within 3° alignment.
- Automatic approximate/precise GPS detection with manual city search and coordinate entry fallback.

### Qur'an & Daily Reminders
- Complete **114 Surahs & 30 Juz** offline Uthmani text with Ayah and Mushaf-style reading modes.
- Search by surah, juz, page, reference (e.g. `2:255`), Arabic, or translation text.
- Bookmarks, favourites, reading progress, and daily Khatam goal tracking.
- **Daily Ayah (آية اليوم)** card on Home with Arabic text, translation, recitation playback, bookmarking, and formatted sharing.
- **Qur'anic Reminders** via WorkManager with randomized daily windows, quiet hours, selected days, and duplicate prevention.

### Audio Recitations
- **50 reciters** with avatar images, filtering, favourites, and surah playlists.
- Background playback powered by **Media3 ExoPlayer & MediaSession** with lockscreen/notification controls, sleep timer, synced ayah view, and offline downloads.

### Hadith Library
- Scalable Room-backed collection library with search, collection filters, bookmarks, chapter navigation, and offline downloads.
- Includes classical collections such as Sahih al-Bukhari, Sahih Muslim, Sunan Abi Dawud, Jami' at-Tirmidhi, Sunan an-Nasa'i, Sunan Ibn Majah, Riyad as-Salihin, and An-Nawawi's 40 Hadith.

### Daily Tools
- **Tasbih** digital counter with haptic feedback
- **Adhkar** (morning & evening) and **Hisnul Muslim**
- **Sukoon** supplications for calm and emotional reflection
- **99 Names of Allah (Asma ul-Husna)**
- **Zakat calculator** with live currency rates and offline fallback
- **Hijri calendar** & **Ramadan timetable**
- **Nearby Mosques** finder

### Home-Screen Widgets
Five responsive Android widgets:
- **Prayer Times** (full daily schedule with sunrise/sunset)
- **Next Prayer Compact**
- **Daily Ayah**
- **Tasbih Counter**
- **99 Names of Allah**

### Themes & Localization
- **Dark, Light, and System Default** themes with Hidaya's emerald and gold palette.
- Multi-language support including **English, Arabic (RTL), Urdu, Turkish, Indonesian, Persian, and Bangla**.

---

## Privacy & Monetization

- **No account required** — bookmarks, preferences, downloads, and progress stay locally on your device.
- **Location stays on-device** — coordinates are used locally for prayer times and Qibla calculations and never sent to BootScreen servers.
- **Optional rewarded ads & Pro tier** — core worship remains usable offline; optional offline pack passes use Google AdMob with UMP consent controls, and **Hidaya Pro** is available via Google Play Billing.
- Read the full [Privacy Policy](docs/PRIVACY_POLICY.md) (HTML version: [docs/privacy-policy.html](docs/privacy-policy.html)).

---

## Tech Stack

| Layer | Technology |
| --- | --- |
| Language | Kotlin |
| UI | Jetpack Compose + Material 3 |
| Architecture | MVVM + Clean layering (`core` / `data` / `domain` / `feature`) |
| DI | Hilt |
| Persistence | Room + Jetpack DataStore |
| Audio | Media3 ExoPlayer + MediaSession |
| Background Work | WorkManager |
| Prayer Math | `batoulapps/adhan-kotlin` |
| Location & Sensors | Fused Location Provider + `SensorManager` (`TYPE_ROTATION_VECTOR`) |
| Images | Coil |
| CI/CD | GitHub Actions (unit tests, lint, APK/AAB build & GitHub Releases) |

---

## Project Structure

```text
app/
  src/main/java/com/bootscreen/hidaya/
    audio/         # Media3 ExoPlayer service & notification controls
    core/          # Theme, design system, localization, DI, utilities
    data/          # Room DB, DataStore, networking, asset importers, repositories
    domain/        # Pure Kotlin models, QiblaCalculator, PrayerTimeProvider
    feature/       # home, quran, reciters, hadith, qibla, tools, widget, settings
    MainActivity.kt
  src/test/java/com/bootscreen/hidaya/
```

---

## Build From Source

Requirements: **JDK 17** and **Android SDK (API 36)**.

```bash
# Run unit tests
./gradlew testDebugUnitTest

# Run Android lint
./gradlew lintDebug

# Build debug APK
./gradlew assembleDebug

# Build release APK & Play Store AAB
./gradlew assembleRelease bundleRelease
```

> Release signing reads from a local untracked `keystore.properties` file and `keystore/` directory. Never commit keystores or passwords to Git.

---

## Releases & Community

- **Latest Downloads:** [GitHub Releases](https://github.com/rahilanw4r/hidaya/releases)
- **Announcements & Updates:** [t.me/BootScreenLabs](https://t.me/BootScreenLabs)
- **Developer:** Rahil Anwar ([t.me/RahilAnw4r](https://t.me/RahilAnw4r))
- **Support Development:** [Buy Me a Coffee](https://buymeacoffee.com/RahilAnwar)
- **Bug Reports & Feature Requests:** [bootsreencircle@gmail.com](mailto:bootsreencircle@gmail.com)

---

<div align="center">

Developed by **Rahil Anwar** · **BootScreen** · © 2026 Hidaya

</div>
