package com.bootscreen.hidaya.feature.widget

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.bootscreen.hidaya.MainActivity
import com.bootscreen.hidaya.domain.PrayerTimeProvider
import com.bootscreen.hidaya.domain.model.AsrMadhab
import com.bootscreen.hidaya.domain.model.DailyPrayerSchedule
import com.bootscreen.hidaya.domain.model.HighLatitudePreference
import com.bootscreen.hidaya.domain.model.PrayerCalculationMethod
import com.bootscreen.hidaya.domain.model.PrayerType
import com.bootscreen.hidaya.domain.model.PresetCities
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

internal const val WIDGET_PREFS = "hidaya_widget_prefs"

internal fun openAppPendingIntent(context: Context, requestCode: Int, route: String? = null): PendingIntent {
    val intent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        if (!route.isNullOrBlank()) {
            putExtra(TasbihWidgetProvider.EXTRA_OPEN_ROUTE, route)
        }
    }
    return PendingIntent.getActivity(
        context,
        requestCode,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
}

/** Strips long state/country suffixes so widget headers stay crisp and unclipped. */
internal fun shortCityName(raw: String): String =
    raw.substringBefore(",").trim().ifBlank { raw.trim() }

/** Shortens "21 Rajab 1448 AH" -> "21 Rajab". */
internal fun shortHijriDate(raw: String): String {
    val parts = raw.trim().split(Regex("\\s+"))
    return if (parts.size >= 2) "${parts[0]} ${parts[1]}" else raw.trim()
}

/** Formats remaining milliseconds cleanly as "in 5h 23m" or "in 14m". */
internal fun formatCountdownShort(targetEpochMillis: Long, nowEpochMillis: Long = System.currentTimeMillis()): String {
    val diffMs = (targetEpochMillis - nowEpochMillis).coerceAtLeast(0L)
    val totalMin = (diffMs + 30_000L) / 60_000L
    val h = totalMin / 60L
    val m = totalMin % 60L
    return when {
        totalMin <= 0L -> "now"
        h > 0L -> "in ${h}h ${m}m"
        else -> "in ${m}m"
    }
}

/** True between Thursday Maghrib and Friday Asr for contextual Jummah • Al-Kahf badge. */
internal fun isJummahWindow(schedule: DailyPrayerSchedule, zoneId: ZoneId, nowMillis: Long = System.currentTimeMillis()): Boolean {
    val zdt = ZonedDateTime.ofInstant(java.time.Instant.ofEpochMilli(nowMillis), zoneId)
    return when (zdt.dayOfWeek) {
        DayOfWeek.THURSDAY -> {
            val maghrib = schedule.entries.firstOrNull { it.type == PrayerType.MAGHRIB }?.timeEpochMillis ?: Long.MAX_VALUE
            nowMillis >= maghrib
        }
        DayOfWeek.FRIDAY -> {
            val asr = schedule.entries.firstOrNull { it.type == PrayerType.ASR }?.timeEpochMillis ?: Long.MAX_VALUE
            nowMillis < asr
        }
        else -> false
    }
}

internal fun readWidgetScheduleParams(context: Context): Triple<String, ZoneId, Boolean> {
    val prefs = context.getSharedPreferences(WIDGET_PREFS, Context.MODE_PRIVATE)
    val label = prefs.getString("location_label", null) ?: PresetCities.DEFAULT.displayLabel
    val zoneId = prefs.getString("zone_id", null)?.let {
        runCatching { ZoneId.of(it) }.getOrNull()
    } ?: ZoneId.of(PresetCities.DEFAULT.timeZoneId)
    val use24h = prefs.getBoolean("use_24h", false)
    return Triple(label, zoneId, use24h)
}

internal fun computeWidgetTodayAndTomorrow(context: Context): Pair<DailyPrayerSchedule, DailyPrayerSchedule> {
    val prefs = context.getSharedPreferences(WIDGET_PREFS, Context.MODE_PRIVATE)
    val lat = prefs.getString("lat", null)?.toDoubleOrNull() ?: PresetCities.DEFAULT.latitude
    val lon = prefs.getString("lon", null)?.toDoubleOrNull() ?: PresetCities.DEFAULT.longitude
    val zoneId = prefs.getString("zone_id", null)?.let {
        runCatching { ZoneId.of(it) }.getOrNull()
    } ?: ZoneId.of(PresetCities.DEFAULT.timeZoneId)
    val method = prefs.getString("method", null)?.let { name ->
        PrayerCalculationMethod.entries.firstOrNull { it.name == name }
    } ?: PrayerCalculationMethod.MUSLIM_WORLD_LEAGUE
    val madhab = prefs.getString("madhab", null)?.let { name ->
        AsrMadhab.entries.firstOrNull { it.name == name }
    } ?: AsrMadhab.SHAFI
    val today = LocalDate.now(zoneId)
    val todaySchedule = PrayerTimeProvider.computeSchedule(
        latitude = lat,
        longitude = lon,
        zoneId = zoneId,
        nowEpochMillis = System.currentTimeMillis(),
        method = method,
        madhab = madhab,
        highLatitudeRule = HighLatitudePreference.MIDDLE_OF_THE_NIGHT,
    )
    val tomorrowSchedule = PrayerTimeProvider.computeScheduleForDate(
        date = today.plusDays(1),
        latitude = lat,
        longitude = lon,
        zoneId = zoneId,
        method = method,
        madhab = madhab,
        highLatitudeRule = HighLatitudePreference.MIDDLE_OF_THE_NIGHT,
    )
    return todaySchedule to tomorrowSchedule
}
