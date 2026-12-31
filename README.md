<h1 align="center"><img src=".github/assets/header.svg" width="100%" alt="Hidaya: Prayer times, Qibla and Quran" /></h1>

<div align="center">



**Calm, offline-first Islamic worship companion for Android.**  
Developed by **BootScreen Labs**

[![Google Play](https://img.shields.io/badge/Google%20Play-Download-2E9E6B?style=flat-square&logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=com.bootscreen.hidaya)
[![Release](https://img.shields.io/github/v/release/rahilanw4r/hidaya?style=flat-square&color=E0B861&label=Release)](https://github.com/rahilanw4r/hidaya/releases)
[![Android](https://img.shields.io/badge/Android-API%2026%2B-14513A?style=flat-square&logo=android&logoColor=white)](https://github.com/rahilanw4r/hidaya/releases)
[![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Telegram](https://img.shields.io/badge/Telegram-@BootScreenLabs-26A5E4?style=flat-square&logo=telegram&logoColor=white)](https://t.me/BootScreenLabs)

[Google Play Store](https://play.google.com/store/apps/details?id=com.bootscreen.hidaya) • [GitHub Releases](https://github.com/rahilanw4r/hidaya/releases) • [Privacy Policy](docs/PRIVACY_POLICY.md) • [Telegram Channel](https://t.me/BootScreenLabs) • [Support](mailto:bootsreencircle@gmail.com)

<br />

<img src="docs/play_store_feature_graphic_1024x500.png" alt="Hidaya Feature Graphic" width="100%" />

</div>

---

## Start here

**Use it**

1. Download the APK from the [latest release](https://github.com/rahilanw4r/hidaya/releases/latest).
2. Open it and allow installs from your browser if Android asks.
3. Or install it from [Google Play](https://play.google.com/store/apps/details?id=com.bootscreen.hidaya).

**Get the code**

```bash
git clone https://github.com/rahilanw4r/hidaya.git
cd hidaya
./gradlew assembleDebug   # on Windows: gradlew.bat assembleDebug
```

## About Hidaya

**Hidaya** (meaning *guidance*) is a clean, minimal, privacy-respecting Islamic app built natively with **Kotlin** and **Jetpack Compose**. It requires **no account, no login, and no tracking** — all core daily worship tools run offline and directly on your device.

| Property | Value |
| --- | --- |
| Developer Brand | **BootScreen Labs** |
| Application ID | `com.bootscreen.hidaya` |
| Minimum Android | Android 8.0 (API 26) |
| Target / Compile SDK | API 36 |
| Latest Version | See [Releases](https://github.com/rahilanw4r/hidaya/releases) |

---

## Features

### Prayer Times, Adhan & Alarm
- **Accurate on-device calculations** powered by `adhan-kotlin` (Fajr, Sunrise, Dhuhr, Asr, Maghrib, Sunset, and Isha) with live countdown and **Jama'ah** times.
- **Prayer-state engine** highlighting the current prayer, upcoming prayer, and completed prayers — tap any row for start time, end time, Jama'ah time, guidance, and per-prayer alert toggle.
- **Separate notification modes:** **Adhan** (authentic bundled Adhan audio), **Alarm** (device alarm tone), **Vibrate**, and **Silent** — plus instant **Test / Stop** preview in Settings.
- **11 calculation methods** directly selectable from Home and Settings (MWL, Karachi, Umm al-Qura, ISNA, Egyptian, Dubai, Moonsighting Committee, MUIS, Diyanet, Kuwait, Qatar).
- **8 Fiqh / Madhhab preferences** (Hanafi, Shafi'i, Maliki, Hanbali, Salafi / Ahl-e-Hadith, Ja'fari, Other, Not sure yet) synced with Asr calculation and prayer guidance.
- Reliable exact-alarm scheduling with next-day chaining, reboot/timezone rescheduling, and live permission status checks.

### Salah & Rakah Guide
- Interactive guide for **Fajr, Dhuhr, Asr, Maghrib, Isha, Jummah (Friday), and Tahajjud** with calculated last-third-of-night window.
- Automatically opens on your **current local prayer** (or Jummah during Friday Dhuhr).
- Full Arabic, transliteration, and English translation for prayer recitations (including Surah Al-Fatihah, Attahiyyat, and Durood Ibrahim).

### Qur'an & Daily Reminders
- Complete **114 Surahs & 30 Juz** offline Uthmani text with Ayah and Mushaf-style reading modes.
- Search by surah, juz, page, reference (e.g. `2:255`), Arabic, or translation.
- Bookmarks, favourites, reading progress, and daily Khatam goal tracking.
- **Daily Ayah (آية اليوم)** and **Smart Time-Based Daily Dhikr** cards on Home (Morning, Evening, Night, and Friday Jummah Salawat).
- **Qur'anic Reminders** via WorkManager with randomized daily windows, quiet hours, selected days, and duplicate prevention.

### Audio Recitations
- **50 reciters** with avatar images, filtering, favourites, and surah playlists.
- Background playback via **Media3 ExoPlayer & MediaSession** with lockscreen controls, sleep timer, synced ayah view, and offline downloads.

### Hadith Library & Books
- Scalable Room-backed library with search, multi-select category filters, bookmarks, chapter navigation, and offline downloads.
- Includes **Sahih al-Bukhari, Sahih Muslim, Sunan Abi Dawud, Jami' at-Tirmidhi, Sunan an-Nasa'i, Sunan Ibn Majah, Riyad as-Salihin, An-Nawawi's 40 Hadith**, and **Hisn al-Muslim**.

### Daily Worship Tools
- **Qibla Compass** (rotation vector sensor, magnetic declination, distance to Kaaba, haptic alignment tick).
- **Persistent Tasbih** (6 authentic presets, targets `33` / `99` / `100` / `Open`, cycle tracking, daily total, reset confirmation).
- **Adhkar** (morning & evening), **Sukoon** emotional supplications, and **99 Names of Allah**.
- **Zakat calculator** with live currency rates and offline fallback.
- **Hijri calendar** with **`-2` to `+2` day moon-sighting adjustment** & **Ramadan timetable**.
- **Nearby Mosques** finder.

### 10 Home-Screen Widgets
1. **Prayer Times** (full daily schedule)
2. **Next Prayer Compact**
3. **Minimal Prayer**
4. **Daily Ayah**
5. **Daily Dhikr**
6. **Tasbih Counter**
7. **99 Names of Allah**
8. **Jummah**
9. **Ramadan**
10. **Night Prayer (Tahajjud)**

### Themes & Localization
- **Light, Dark, and System Default** themes with Hidaya's emerald and gold palette.
- Supports **English, Arabic (RTL), Urdu (RTL), Persian (RTL), Turkish, Indonesian, and Bangla**.

---

## How to Use Hidaya

1. **Install** from [Google Play](https://play.google.com/store/apps/details?id=com.bootscreen.hidaya) or download the latest APK from [GitHub Releases](https://github.com/rahilanw4r/hidaya/releases).
2. **Set your location:** Tap the location header at the top of Home to use GPS (approximate or precise) or pick a city manually — works completely offline afterward.
3. **Pick your Fiqh & Calculation Method:** Use the pill dropdown beside *Assalamu Alaikum* for your Madhhab/Fiqh preference, and tap the calculation method pill above *Today's prayers*.
4. **Enable prayer alerts:** Open the menu (**≡**) → **Settings** → **Notifications**. Toggle **Prayer alerts**, pick individual prayers, choose **Adhan / Alarm / Vibrate / Silent**, and tap **Test** to preview (or **Stop** to end).
5. **Add widgets:** Long-press your Android home screen → **Widgets** → **Hidaya** and drag any of the 10 widgets onto your home screen.
6. **Download offline content:** Open **Books** or **Reciters** to download Hadith collections or recitations for offline use.

---

## How to Build From Source

### Prerequisites
- **JDK 17**
- **Android Studio** (or Android SDK command-line tools with **API 36**)

### Commands
```bash
# Clone the repository
git clone https://github.com/rahilanw4r/hidaya.git
cd hidaya

# Run unit tests
./gradlew testDebugUnitTest

# Run Android lint
./gradlew lintDebug

# Build debug APK (uses Google test AdMob IDs automatically)
./gradlew assembleDebug

# Build release APK & Play Store AAB
./gradlew assembleRelease bundleRelease
```

---

## How to Fork & Customize

Want to learn from or fork Hidaya for your own Android project? Follow these steps:

1. **Fork the repo** on GitHub and clone your fork:
   ```bash
   git clone https://github.com/<your-username>/hidaya.git
   cd hidaya
   ```
2. **Change the application ID** in `app/build.gradle.kts` (`applicationId = "com.yourcompany.yourapp"`) and update your app icon & `app_name` in `app/src/main/res/`.
3. **Replace AdMob IDs (if using ads):** Update the release `ADMOB_APP_ID` and `ADMOB_REWARDED_AD_UNIT_ID` in `app/build.gradle.kts` with your own AdMob IDs (debug builds already use Google's official test IDs).
4. **Configure your own release signing key (never commit it!):**
   - Generate a keystore locally:
     ```bash
     keytool -genkey -v -keystore keystore/upload.jks -keyalg RSA -keysize 2048 -validity 10000 -alias upload
     ```
   - Create an untracked `keystore.properties` file:
     ```properties
     storeFile=keystore/upload.jks
     storePassword=YOUR_STORE_PASSWORD
     keyAlias=upload
     keyPassword=YOUR_KEY_PASSWORD
     ```
   - For **GitHub Actions CI**, add your own repository secrets:
     - `HIDAYA_KEYSTORE_BASE64`
     - `HIDAYA_KEYSTORE_PASSWORD`
     - `HIDAYA_KEY_ALIAS`
     - `HIDAYA_KEY_PASSWORD`
5. **Update branding & links:** Replace support emails, Telegram links, Privacy Policy (`docs/privacy-policy.html` / `docs/PRIVACY_POLICY.md`), and Play Store URLs with your own.
6. **Build & verify:** Push a `v1.0.0` tag to let GitHub Actions run tests, lint, and generate your signed APK & AAB.

---

## Security & Privacy

- **Zero hardcoded signing secrets:** Keystores, passwords, and local config files are strictly excluded via `.gitignore` and have never been committed to Git history.
- **No accounts or tracking:** User preferences, bookmarks, and Tasbih counts stay locally on-device.
- **On-device location:** Coordinates are used locally for prayer times and Qibla calculations.
- Read the full [Privacy Policy](docs/PRIVACY_POLICY.md).
- To report a security issue or bug, email [bootsreencircle@gmail.com](mailto:bootsreencircle@gmail.com).

---

## Tech Stack & Architecture

| Layer | Technology |
| --- | --- |
| Language | Kotlin |
| UI | Jetpack Compose + Material 3 |
| Architecture | MVVM + Clean layering (`core` / `data` / `domain` / `feature`) |
| DI | Hilt |
| Persistence | Room + Jetpack DataStore + SharedPreferences |
| Audio | Media3 ExoPlayer + MediaSession + `MediaPlayer` (bundled Adhan) |
| Background Work | WorkManager + `AlarmManager` (exact alarms with fallback) |
| Prayer Math | `batoulapps/adhan-kotlin` |
| Location & Sensors | Fused Location Provider + `SensorManager` (`TYPE_ROTATION_VECTOR`) |
| Images | Coil |
| CI/CD | GitHub Actions (unit tests, lint, signed APK/AAB & Releases) |

---

## Community & Support

- **Google Play:** [Hidaya on Google Play](https://play.google.com/store/apps/details?id=com.bootscreen.hidaya)
- **Announcements & Updates:** [t.me/BootScreenLabs](https://t.me/BootScreenLabs)
- **Developer Contact:** [t.me/RahilAnw4r](https://t.me/RahilAnw4r)
- **Support Development:** [Buy Me a Coffee](https://buymeacoffee.com/RahilAnwar)
- **Email:** [bootsreencircle@gmail.com](mailto:bootsreencircle@gmail.com)

## License

MIT. See [LICENSE](LICENSE).

<p align="center"><img src=".github/assets/footer.svg" width="100%" alt="Made by Rahil Anwar" /></p>
