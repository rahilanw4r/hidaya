# Google Play Store Listing — Hidaya

## App Name
Hidaya

## Package ID
`com.bootscreen.hidaya`

## Short Description (80 chars max)
Calm, offline-first Quran, Prayer Times, Qibla, Hadith library & Adhkar app.

## Full Description
Hidaya is a calm, minimal Islamic worship companion built around clarity, authentic sources, and distraction-free daily worship.

### Core Features
- **Accurate Prayer Times & Reminders:** On-device prayer schedule powered by Adhan2 supporting global calculation methods (Muslim World League, Umm al-Qura, ISNA, Karachi, Egyptian, Kuwait, Qatar, Singapore, Turkey, Dubai, and Moon Sighting), Shafi'i and Hanafi Asr times, extreme-latitude adjustments, fine-tuned minute offsets, and Sound, Vibrate, or Silent prayer alerts.
- **Daily Ayah & Random Qur'anic Reminders:** Daily verse card on Home and home-screen widgets with configurable randomized reminders, quiet hours, and direct Jump-to-Ayah navigation.
- **Complete Noble Quran:** 114 surahs and 30 juz with Uthmani Arabic script (Amiri Quran font), Ayah and 604-page Mushaf modes, downloadable Tajweed & translations, Qira'at variants, verse search, bookmarks, and Khatam reading goals.
- **Global Reciters & Synced Recitation:** Stream or save surah recitations from renowned international Qaris with background Media3 playback, persistent mini player, synced verse lyrics view, playback speed, repeat, and sleep timer.
- **Hadith Library & Hisn al-Muslim:** Curated offline collections including Riyad as-Salihin, An-Nawawi's 40 Hadith, Sahih al-Bukhari, Sahih Muslim, Sunan compilations, search, bookmarks, and Hisn al-Muslim supplications.
- **Live Qibla Compass:** Sensor-driven compass showing bearing in degrees, distance to Makkah, and haptic feedback when aligned within 3 degrees.
- **Daily Worship Tools:** Morning & Evening Adhkar, Sukoon (duas by emotion), Tasbih counter, 99 Names of Allah, Hijri calendar & Ramadan timetable, multi-currency Zakat calculator, and Nearby Mosques finder.
- **Global Languages & Accessible Themes:** English, Arabic (full RTL), Urdu, Bangla (বাংলা), Turkish, Indonesian, and Persian, with Dark Mode, Light Mode, System Default, and Larger Text Mode.
- **Hidaya Pro & 3-Video Rewarded Pass:** Core worship stays ad-free. Optional offline pack downloads can be unlocked via opt-in rewarded video passes (3 videos = 24h ad-free pass) or Hidaya Pro (Monthly, Yearly, or Lifetime).

## Category & Content Rating
- **Category:** Books & Reference (or Lifestyle)
- **Content Rating:** Everyone

## Play Console Data Safety Declaration Guide
Because Hidaya integrates **Google AdMob (`AD_ID`)**, **Google UMP Consent SDK**, and **Google Play Billing**, declare the following in Play Console → **App content → Data safety**:
- **Does your app collect or share any required user data types?** **Yes**
  - **Device or other IDs (`Advertising ID`):** Collected & shared with Google AdMob only for optional rewarded ads / ad fraud prevention (user-optional; disabled for Hidaya Pro).
  - **App activity (`App interactions` / ad interaction diagnostics via AdMob SDK):** Processed transiently / encrypted in transit by Google Play Services / AdMob SDK when ads load.
  - **Financial info (`Purchase history`):** Handled solely by Google Play Billing for Hidaya Pro entitlement verification.
  - **Approximate / Precise Location:** Processed **strictly on-device** for Prayer Times and Qibla (not collected or sent to Hidaya servers; user can decline and choose a manual city).

## Play Console Exact Alarm Declaration (`SCHEDULE_EXACT_ALARM`)
- Under **App content → Alarms & reminders**, select the time-critical reminder justification: *"Islamic prayer time alerts (Fard prayer Adhan notifications delivered at exact astronomical solar times; gracefully falls back to `AlarmManager.setAndAllowWhileIdle()` if permission is not granted)."*
