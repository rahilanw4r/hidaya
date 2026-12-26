package com.bootscreen.hidaya.core.theme

import androidx.annotation.StringRes
import com.bootscreen.hidaya.R
import com.bootscreen.hidaya.domain.model.AdhanAlertMode
import com.bootscreen.hidaya.domain.model.AsrMadhab
import com.bootscreen.hidaya.domain.model.AudioQuality
import com.bootscreen.hidaya.domain.model.PrayerType
import com.bootscreen.hidaya.domain.model.ThemeMode

@StringRes
fun PrayerType.labelRes(): Int = when (this) {
    PrayerType.FAJR -> R.string.prayer_fajr
    PrayerType.SUNRISE -> R.string.prayer_sunrise
    PrayerType.DHUHR -> R.string.prayer_dhuhr
    PrayerType.ASR -> R.string.prayer_asr
    PrayerType.MAGHRIB -> R.string.prayer_maghrib
    PrayerType.ISHA -> R.string.prayer_isha
}

@StringRes
fun AsrMadhab.shortLabelRes(): Int = when (this) {
    AsrMadhab.HANAFI -> R.string.asr_hanafi_short
    AsrMadhab.SHAFI -> R.string.asr_standard_short
}

@StringRes
fun ThemeMode.labelRes(): Int = when (this) {
    ThemeMode.DARK -> R.string.theme_dark
    ThemeMode.LIGHT -> R.string.theme_light
    ThemeMode.SYSTEM -> R.string.theme_system
}

@StringRes
fun AudioQuality.labelRes(): Int = when (this) {
    AudioQuality.STANDARD -> R.string.audio_standard
    AudioQuality.HIGH -> R.string.audio_high
}

@StringRes
fun AdhanAlertMode.labelRes(): Int = when (this) {
    AdhanAlertMode.SOUND -> R.string.alert_sound
    AdhanAlertMode.ALARM -> R.string.alert_sound
    AdhanAlertMode.VIBRATE -> R.string.alert_vibrate
    AdhanAlertMode.SILENT -> R.string.alert_silent
}
