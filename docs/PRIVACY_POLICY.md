# Privacy Policy — Hidaya

**Effective date:** December 19, 2026  
**Developer:** BootScreen  
**Application ID:** `com.bootscreen.hidaya`  
**Contact / Support email:** `bootsreencircle@gmail.com`  
**Official channel:** https://t.me/HidayaApp  
**Source repository:** https://github.com/rahilanw4r/islamic

## 1. Account-Free & Worship First
Hidaya requires **no account, login, email registration, or phone number**. Core daily worship tools — including Prayer Times, Qibla Compass, Quran Uthmani reading, Adhkar, Hisnul Muslim, Tasbih, Zakat, and the Hijri Calendar — work offline-first and remain free of forced interstitial or banner ads.

## 2. Optional Rewarded Ads & Google Play Billing
- **Google AdMob & User Messaging Platform (UMP):** If you choose the free tier or opt in to watch rewarded video ads to unlock offline pack downloads (or a 24-hour ad-free download pass after 3 completed videos), Google AdMob and the Google UMP Consent SDK process the Advertising ID (`com.google.android.gms.permission.AD_ID`), coarse IP-derived region, and ad interaction diagnostics strictly in accordance with your consent selection.
- **Google Play Billing:** If you subscribe to Hidaya Pro Monthly (`hidaya_pro_monthly`), Yearly (`hidaya_pro_yearly`), or purchase Lifetime Pro (`hidaya_pro_lifetime`), payment processing and entitlement verification are handled exclusively by Google Play Billing. Hidaya and BootScreen never receive or store your card or bank details.

## 3. Location & Sensors (On-Device Only)
- If you grant `ACCESS_COARSE_LOCATION` or optional `ACCESS_FINE_LOCATION`, your coordinates are processed **strictly on your device** to calculate prayer times, Ramadan timetables, Qibla bearing, Kaaba distance, and magnetic declination.
- Your coordinates are never transmitted to BootScreen or Hidaya servers. You may choose a preset or custom city offline at any time.
- Tapping **Nearby Mosques** opens your chosen maps or browser app with a mosque search query.

## 4. Local Storage & Optional Network Requests
- Bookmarks, reading progress, Khatam goals, downloaded Surah audio, Quran translations/Tajweed/Mushaf packs, and Hadith books are stored locally on your device via Android Room and Jetpack DataStore.
- Internet access (`INTERNET`) is used when you stream audio recitations, optionally download offline packs, refresh live currency exchange rates in the Zakat calculator, or load rewarded ads / Play Store billing.

## 5. Notifications, Exact Alarms & Media Playback
- `POST_NOTIFICATIONS` and optional `SCHEDULE_EXACT_ALARM` are used solely for prayer alerts, randomized Qur'anic verse reminders, and weekly Friday Surah Al-Kahf reminders when enabled by you.
- `FOREGROUND_SERVICE_MEDIA_PLAYBACK` is used exclusively for lockscreen and notification playback controls while playing Quran audio recitations.

## 6. Data Control & Deletion
You can update your ad privacy consent in **Settings -> Privacy & Ad Consent** (where required by regional law), remove downloaded packs in **Settings -> My downloads**, or erase all local app data at any time through Android **App info -> Storage -> Clear storage** or by uninstalling Hidaya. For questions, contact `bootsreencircle@gmail.com`.
