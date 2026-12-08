# Hidaya Daily

**Hidaya Daily** is a minimal, beautiful, offline-first Islamic app for Android (Kotlin + Jetpack Compose). It covers what a Muslim needs daily: Quran, reciters, Hadith, prayer times, Qibla compass with distance to the Kaaba, and more.

> **Note to AI agents:** Read this whole file first. It is the source of truth for scope, architecture, design and build order. Build step by step, commit after each milestone, and keep the app compiling at all times.

**App name:** Hidaya Daily ("Hidaya" means guidance; "Daily" reflects the daily-habit focus: prayer times, Quran progress, adhkar).
**Play Store title:** Hidaya Daily: Quran, Prayer & Qibla
**Note:** the code package and applicationId are currently `com.rahil.islamic`. Changing it is optional and should be done once, before the first Play Store release, because the applicationId cannot change after publishing.

---

## 1. Goals

- Clean, calm, premium-feeling UI. No clutter, no gimmicks, no generic "AI slop" look.
- Works offline once content is downloaded.
- Fast, battery-friendly, respectful of privacy (no tracking, no unnecessary permissions).
- Original branding, original icons and original code. Take only the *concept* from reference apps, never their name, logo, artwork or assets.

## 2. Tech stack

| Area | Choice |
|---|---|
| Language | Kotlin |
| UI | Jetpack Compose + Material 3 (heavily customised theme) |
| Architecture | MVVM + Clean-ish layers (ui / domain / data), unidirectional data flow |
| DI | Hilt (or Koin) |
| Navigation | Navigation Compose, bottom bar with 5 tabs |
| Local DB | Room (Quran text, translations, hadith, bookmarks, favourites, reading progress) |
| Settings | DataStore |
| Network | Retrofit/Ktor + kotlinx.serialization |
| Audio | Media3 ExoPlayer + MediaSession (background playback, notification controls) |
| Downloads | WorkManager |
| Location | Fused Location Provider (city-level is enough) |
| Prayer times | `batoulapps/adhan-kotlin` library |
| Compass | Rotation vector sensor (SensorManager) with low-pass filter |
| Images | Coil |
| Min SDK | 26 |

iOS: if needed later, migrate shared logic to Kotlin Multiplatform + Compose Multiplatform. Start Android-only.

## 3. Screens (bottom navigation)

### Home
- Greeting, Hijri + Gregorian date.
- Next prayer card with live countdown.
- Today's five prayer times (+ sunrise), current prayer highlighted.
- Quick actions: Qibla, Tasbih, Dua, Zakat.
- Continue reading (last Quran position).
- Daily ayah / daily hadith.

### Quran
- Search bar: surah name, juz, page number, or `2:255` style reference. Plus full-text search of Arabic / English / Urdu words (separate search screen).
- "Continue reading" hero card with progress.
- Khatam goal (daily pages target, progress ring).
- Offline downloads card.
- Tabs: Surahs | Juz | Favourites | Bookmarks.
- Surah list item: number in an 8-point star badge, English name, meaning, Makki/Madani, ayah count, Arabic name, favourite star.
- Reader modes:
  - **Ayah mode:** Arabic (Uthmani script, optional tajweed colours) with translations underneath.
  - **Mushaf mode:** page-by-page 604-page Madani mushaf (downloadable pack).
- Translations: English, Urdu, Hindi, Roman Urdu (downloadable packs). Make the translation list data-driven so more can be added.
- Per-ayah actions: play, bookmark, copy, share, tafsir (later).

### Reciters
- Search, filter chips by country.
- Reciter of the day, Most popular, My favourites, grouped by country (horizontal rows with "See all").
- Reciter screen: surah list, play, download, repeat, speed.
- Mini player + full player (seek, next/prev, sleep timer).

### Books (Hadith library)
- Cards styled like book covers (own original design, colour per collection).
- Collections: Sahih al-Bukhari, Sahih Muslim, Sunan Abi Dawud, Jami at-Tirmidhi, Sunan an-Nasa'i, Sunan Ibn Majah (+ Riyad as-Salihin, 40 Nawawi later).
- Jump to hadith by number, browse by chapter, bookmarks, download for offline.

### Qibla (key feature)
- Live compass dial that rotates with the device. A clear arrow/needle points to the Kaaba.
- Shows: **bearing in degrees**, **distance to the Kaaba in km** (and miles toggle), current city.
- Haptic tick + colour change when the phone is aligned within about 3 degrees.
- Accuracy warning and "calibrate by moving phone in a figure 8" hint when the sensor is unreliable.
- Fallback to a static map/bearing if no magnetometer.

### Settings
- Appearance (Night / Light / System), app language.
- Audio quality, surah reminders, my downloads.
- Prayer settings: calculation method, madhab (Asr), high-latitude rule, manual adjustments, adhan sound and notifications.
- Location (auto / manual city).
- Feedback: report a bug, request a feature.
- About: privacy policy, terms, version.

### Extra utilities (after the core is stable)
Tasbih counter, daily adhkar (morning/evening), dua collection, 99 Names of Allah, Hijri calendar with Islamic events, Zakat calculator, nearby mosques (map intent), Ramadan timetable.

## 4. Qibla and distance math

Kaaba coordinates: `lat = 21.4225`, `lon = 39.8262`.

Bearing from user (phi1, lambda1) to Kaaba (phi2, lambda2), in radians:

```
dLon = lambda2 - lambda1
y = sin(dLon) * cos(phi2)
x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(dLon)
qiblaBearing = (toDegrees(atan2(y, x)) + 360) % 360
```

Distance (haversine, R = 6371 km):

```
a = sin^2((phi2 - phi1)/2) + cos(phi1) * cos(phi2) * sin^2((lambda2 - lambda1)/2)
distanceKm = 2 * R * asin(sqrt(a))
```

Compass: use `TYPE_ROTATION_VECTOR` -> rotation matrix -> azimuth. Apply a low-pass filter, and correct for magnetic declination using `GeomagneticField`. Needle angle = `qiblaBearing - deviceAzimuth`. Handle the 359 to 0 wraparound when animating.

Put this in a pure Kotlin `QiblaCalculator` with unit tests (e.g. from Mumbai about 2,800 km, bearing about 277 degrees; sanity check against a known reference).

## 5. Data sources (check licences before shipping)

- Quran text, translations, tajweed: Tanzil, Quran.com API v4, or quran-json datasets. Bundle or download into Room.
- Mushaf page images: use a source whose licence allows redistribution (e.g. the Quran.com / KFGQPC resources). Do **not** scrape.
- Audio: Quran.com API recitations or EveryAyah. Respect each reciter's terms. Reciter photos must be licensed, so use initials/avatar placeholders until licensed images exist.
- Hadith: sunnah.com API or the open `hadith-api` datasets (fawazahmed0). Show collection, book, hadith number and grading.
- Prayer times: computed on-device with Adhan (no network needed).

Keep every data source behind a repository interface so it can be swapped.

## 6. Design system

**Feel:** calm, dark-green and gold, generous spacing, soft depth. Think premium reading app, not a template.

- **Colours (dark default):** background `#0F1411`, surface `#1A201C`, surface-high `#232B26`, primary green `#2E9E6B`, deep green `#14513A`, gold accent `#E0B861`, text `#F2F5F3`, muted text `#9AA6A0`. Provide a matching light theme.
- **Typography:** Inter (UI), Amiri Quran or KFGQPC Uthmani Hafs (Arabic, large with generous line height). Big bold screen titles, quiet secondary text.
- **Shape:** 20-28dp rounded cards, pill chips, circular icon buttons.
- **Icons:** one consistent line-icon set (Phosphor or Lucide). No emoji in the UI. Custom 8-point star badge for surah numbers.
- **Motion:** subtle only (shared-element on hero card, smooth compass needle, press states). Respect "reduce motion".
- **Layout:** floating pill bottom navigation, large collapsing titles, header gradients that fade into the background.
- **Accessibility:** text scaling, 48dp touch targets, contrast AA, TalkBack labels, RTL support for Arabic/Urdu.
- **Anti-slop rules:** no stock gradients everywhere, no random glassmorphism, no placeholder lorem ipsum, no mismatched icon styles, no cluttered home screen. Every element must earn its place.

## 7. Project structure

```
app/
  src/main/java/com/rahil/islamic/
    core/        (theme, design system, utils, di)
    data/        (room, datastore, network, repositories)
    domain/      (models, use cases, QiblaCalculator, PrayerTimeProvider)
    feature/
      home/
      quran/
      reciters/
      hadith/
      qibla/
      settings/
      tools/     (tasbih, adhkar, zakat, calendar)
    audio/       (player service, media session)
    MainActivity.kt
```

## 8. Build order (milestones)

1. **Scaffold:** Gradle setup, Hilt, theme, navigation shell with 5 tabs and empty screens.
2. **Qibla:** location permission flow, calculator + tests, compass UI. (Small, high value, build early.)
3. **Prayer times:** Adhan integration, Home screen cards, notifications and adhan alarms.
4. **Quran data:** Room schema, import, surah/juz lists, search, ayah-mode reader, bookmarks, favourites, progress.
5. **Downloads:** packs for translations and mushaf via WorkManager.
6. **Audio:** reciters list, player service, background playback, downloads.
7. **Hadith library:** collections, chapters, jump-to-number, offline.
8. **Settings and polish:** all options, light theme, localisation, accessibility.
9. **Extras:** tasbih, adhkar, calendar, zakat.
10. **Release prep:** icons, Play Store listing, privacy policy, R8, tests.

## 9. Permissions (keep minimal)

`ACCESS_COARSE_LOCATION` (fine optional), `POST_NOTIFICATIONS`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK`, `INTERNET`, `SCHEDULE_EXACT_ALARM` (for adhan, with fallback). Explain each permission in-app before requesting.

## 10. Rules for AI agents working on this repo

- Keep the app building after every change; run `./gradlew assembleDebug` and unit tests.
- Small, focused commits with clear messages.
- Do not invent Quran text, hadith or translations. Always load from the verified data sources above.
- Do not copy any other app's name, logo, illustrations or code.
- Ask before adding a new dependency that is not listed here.
- Prefer simple, readable code over clever code. Add KDoc to public APIs.
- Religious content must be accurate; flag anything uncertain instead of guessing.

## 11. Definition of done (v1)

Qibla compass with bearing + km distance, accurate prayer times with notifications, full Quran with search/bookmarks/progress and translations, reciters with background audio, Hadith library, polished dark/light themes, works offline after downloads.
