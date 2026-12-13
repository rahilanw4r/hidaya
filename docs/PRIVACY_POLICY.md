# Privacy Policy — Hidaya

**Effective date:** December 13, 2026  
**Package ID:** `com.bootscreen.hidaya`  
**Contact / Support email:** `bootsreencircle@gmail.com`  
**Updates channel:** https://t.me/HidayaApp  
**Source repository:** https://github.com/rahilanw4r/islamic

## 1. Account-Free & Worship First
Hidaya requires **no account, login, email sign-up, or phone number**. Core worship tools (Prayer Times, Qibla Compass, Quran Uthmani reading, Adhkar, Tasbih, Zakat, and Hijri Calendar) remain offline-first and ad-free.

## 2. Optional Rewarded Ads & Google Play Billing
- **Google AdMob & UMP Consent SDK:** Hidaya does **not** force interstitial or banner ads on reading or worship screens. If you choose the free tier or opt in to watch rewarded video ads to unlock offline pack downloads (or a 24-hour ad-free download pass after 3 videos), Google AdMob and the Google User Messaging Platform (UMP) SDK may process your device Advertising ID (`com.google.android.gms.permission.AD_ID`), coarse IP-derived region, and ad interaction diagnostics strictly according to your consent selection.
- **Google Play Billing:** If you subscribe to Hidaya Pro Monthly (`hidaya_pro_monthly`), Yearly (`hidaya_pro_yearly`), or purchase Lifetime Pro (`hidaya_pro_lifetime`), payment processing and entitlement verification are handled exclusively by Google Play Billing. Hidaya never collects or stores your credit card or payment details.

## 3. Location Data (On-Device Only)
- If you grant `ACCESS_COARSE_LOCATION` or `ACCESS_FINE_LOCATION`, coordinates are processed **strictly on your device** to calculate:
  - Daily prayer times and Ramadan Sehri/Iftar timetables via the on-device Adhan library.
  - Qibla compass bearing, distance to the Kaaba, and magnetic declination.
  - Optional map queries only when you explicitly tap **Nearby Mosques** (opened in your chosen maps or browser app).
- Coordinates are never uploaded to Hidaya servers. You can select a manual city offline at any time.

## 4. Local Storage & Optional Network Downloads
- Bookmarks, reading progress, Khatam goals, downloaded audio recitations, Quran translations/Mushaf/Tajweed packs, and Hadith books are saved locally via Android Room and Jetpack DataStore.
- Internet access (`INTERNET`) is used only when you explicitly stream/download audio or offline study packs, fetch live currency rates for Zakat, or load optional rewarded ads / Play Store billing.

## 5. Notifications, Alarms & Media Playback
- `POST_NOTIFICATIONS` and optional `SCHEDULE_EXACT_ALARM` are used only when you enable Prayer Alerts, Daily Ayah reminders, or Friday Surah Al-Kahf reminders.
- `FOREGROUND_SERVICE_MEDIA_PLAYBACK` is used solely for lockscreen/notification media controls while playing Quran recitations.

## 6. Data Control & Deletion
- You can review/update your ad privacy consent in **Settings → Privacy consent** (where required by law), clear downloaded packs in **Settings → My downloads**, or erase all local app data via Android system **App info → Storage → Clear storage** or by uninstalling Hidaya.
- For privacy questions, contact `bootsreencircle@gmail.com`.
