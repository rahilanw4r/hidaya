package com.bootscreen.hidaya.data.tools

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.net.HttpURLConnection
import java.net.URL
import java.util.Currency
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** World currency metadata and USD-based conversion rate. */
data class WorldCurrencyRate(
    val code: String,
    val displayName: String,
    val symbol: String,
    val ratePerUsd: Double,
)

data class CurrencyRatesSnapshot(
    val currencies: List<WorldCurrencyRate>,
    val isLive: Boolean,
    val lastUpdatedLabel: String,
)

/**
 * Pure parser for USD-referenced FX payloads (`open.er-api.com` & bundled fallback JSON).
 */
object FxRatesParser {
    private val PRIORITY_CODES = listOf(
        "USD", "INR", "PKR", "SAR", "AED", "GBP", "EUR",
        "IDR", "MYR", "TRY", "EGP", "MAD", "DZD", "BDT",
        "CAD", "AUD", "QAR", "KWD", "BHD", "OMR", "SGD",
    )

    fun parseRatesJson(
        jsonText: String,
        isLive: Boolean,
    ): CurrencyRatesSnapshot {
        val root = runCatching { Json.parseToJsonElement(jsonText).jsonObject }.getOrNull()
            ?: return CurrencyRatesSnapshot(emptyList(), isLive, "")
        val ratesObj = root["rates"]?.jsonObject
            ?: return CurrencyRatesSnapshot(emptyList(), isLive, "")
        val updated = root["time_last_update_utc"]?.jsonPrimitive?.contentOrNull
            ?: root["timeLastUpdateUtc"]?.jsonPrimitive?.contentOrNull
            ?: ""

        val parsed = buildList {
            for ((rawCode, elem) in ratesObj) {
                val code = rawCode.uppercase(Locale.US)
                val rate = runCatching { elem.jsonPrimitive.doubleOrNull }.getOrNull()
                if (rate != null && rate > 0.0) {
                    val currency = runCatching { Currency.getInstance(code) }.getOrNull()
                    add(
                        WorldCurrencyRate(
                            code = code,
                            displayName = currency?.getDisplayName(Locale.getDefault()) ?: code,
                            symbol = currency?.getSymbol(Locale.getDefault()) ?: code,
                            ratePerUsd = rate,
                        ),
                    )
                }
            }
        }

        val priorityRank = PRIORITY_CODES.withIndex().associate { it.value to it.index }
        val sorted = parsed.sortedWith(
            compareBy<WorldCurrencyRate> { priorityRank[it.code] ?: Int.MAX_VALUE }
                .thenBy { it.code },
        )

        return CurrencyRatesSnapshot(
            currencies = sorted,
            isLive = isLive,
            lastUpdatedLabel = updated,
        )
    }
}

/**
 * Loads bundled world currency exchange rates (160+ ISO 4217 currencies) and
 * refreshes live rates when internet is available.
 */
@Singleton
class CurrencyRatesRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    suspend fun loadFallbackRates(): CurrencyRatesSnapshot = withContext(Dispatchers.IO) {
        val json = context.assets.open("tools/currency_rates.json").bufferedReader().use { it.readText() }
        FxRatesParser.parseRatesJson(json, isLive = false)
    }

    suspend fun fetchLiveRates(): Result<CurrencyRatesSnapshot> = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL(LIVE_FX_ENDPOINT).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8_000
                readTimeout = 8_000
                setRequestProperty("User-Agent", "HidayaApp/1.0")
            }
            val body = try {
                val code = conn.responseCode
                if (code !in 200..299) {
                    error("HTTP $code while refreshing FX rates")
                }
                conn.inputStream.bufferedReader().use { it.readText() }
            } finally {
                conn.disconnect()
            }
            val snapshot = FxRatesParser.parseRatesJson(body, isLive = true)
            require(snapshot.currencies.isNotEmpty()) { "Empty exchange rates payload" }
            snapshot
        }
    }

    private companion object {
        const val LIVE_FX_ENDPOINT = "https://open.er-api.com/v6/latest/USD"
    }
}
