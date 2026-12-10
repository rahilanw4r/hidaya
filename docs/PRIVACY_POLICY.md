# Privacy Policy — Hidaya

**Effective date:** December 9, 2026  
**Package ID:** `com.rahil.islamic`  
**Contact / Support email:** `bootsreencircle@gmail.com`  
**Source repository:** https://github.com/rahilanw4r/islamic

## 1. Zero Tracking & Zero Accounts
Hidaya does not require user accounts and collects **no** analytics, telemetry, behavioral profiling, advertising identifiers, or third-party crash SDK beacons.

## 2. Location Data (On-Device Only)
- If you grant `ACCESS_COARSE_LOCATION` (or optional `ACCESS_FINE_LOCATION`), your coordinates are used **strictly on-device** to compute:
  - Daily prayer times and Ramadan Sehri/Iftar schedules via the on-device Adhan library.
  - Qibla compass bearing, Kaaba distance, and geomagnetic declination.
  - Optional map search queries when you explicitly tap **Nearby Mosques** (handled by your chosen maps or browser app).
- Your location is never transmitted to any Hidaya server. You may disable GPS access at any time and choose a preset city offline.

## 3. Local Storage & Optional Network Downloads
- Bookmarks, reading progress, Khatam goals, downloaded audio surahs, Quran translation/Mushaf/Tajweed packs, and Hadith collections are stored locally on your device using Android Room and Jetpack DataStore.
- The app connects to the internet (`INTERNET`) **only when you explicitly initiate** a Quran pack download, Hadith collection download, or audio stream/download (using public Islamic open-data endpoints such as Quran.com / QuranCDN / `fawazahmed0/hadith-api`).

## 4. Notifications & Alarms
- `POST_NOTIFICATIONS` and optional `SCHEDULE_EXACT_ALARM` are used only when you opt in to prayer time reminders or Friday Surah Al-Kahf reminders.
- Background audio playback uses `FOREGROUND_SERVICE_MEDIA_PLAYBACK` solely while you play Quran recitations.

## 5. Data Deletion
All local app data can be cleared at any time using Android system **App info -> Storage -> Clear storage** or by uninstalling the app, and individual offline packs can be deleted from the in-app **Offline Downloads** or **Reciters** screens.
