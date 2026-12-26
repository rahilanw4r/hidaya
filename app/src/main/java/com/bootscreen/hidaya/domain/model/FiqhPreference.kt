package com.bootscreen.hidaya.domain.model

import java.util.Locale

/**
 * User-selected jurisprudential (Fiqh) or religious methodology preference.
 *
 * Influences Rakah breakdowns, Sunnah/Witr guidance, Qunoot, hand positioning notes,
 * and Jummah notes. Never assigned silently without user confirmation.
 */
enum class FiqhPreference(
    val displayName: String,
    val shortSummary: String,
    val suggestedAsrMadhab: AsrMadhab? = null,
    val isMethodologyNote: Boolean = false,
) {
    HANAFI(
        displayName = "Hanafi",
        shortSummary = "One of the four classical Sunni schools, widely followed in South Asia, Turkey, and Central Asia.",
        suggestedAsrMadhab = AsrMadhab.HANAFI,
    ),
    SHAFI(
        displayName = "Shafi'i",
        shortSummary = "Classical Sunni school widely followed in Southeast Asia, East Africa, and the Levant.",
        suggestedAsrMadhab = AsrMadhab.SHAFI,
    ),
    MALIKI(
        displayName = "Maliki",
        shortSummary = "Classical Sunni school widely followed in North and West Africa.",
        suggestedAsrMadhab = AsrMadhab.SHAFI,
    ),
    HANBALI(
        displayName = "Hanbali",
        shortSummary = "Classical Sunni school widely followed in parts of the Arabian Peninsula.",
        suggestedAsrMadhab = AsrMadhab.SHAFI,
    ),
    SALAFI_ATHARI(
        displayName = "Salafi / Ahl-e-Hadith",
        shortSummary = "A methodology focused on direct Quran and Sunnah evidence — not a separate fifth Sunni school of Fiqh.",
        suggestedAsrMadhab = null,
        isMethodologyNote = true,
    ),
    JAFARI(
        displayName = "Ja'fari (Twelver Shia)",
        shortSummary = "Widely followed Twelver Shia school of jurisprudence with distinct prayer rulings.",
        suggestedAsrMadhab = AsrMadhab.SHAFI,
    ),
    OTHER(
        displayName = "Other / Follow a scholar",
        shortSummary = "Follow your local scholar or masjid guidance with neutral reference notes.",
        suggestedAsrMadhab = null,
    ),
    NOT_SURE(
        displayName = "Not sure yet",
        shortSummary = "View general balanced guidance showing commonly recognized opinions.",
        suggestedAsrMadhab = null,
    );

    companion object {
        fun fromStored(value: String?): FiqhPreference =
            entries.firstOrNull { it.name == value } ?: NOT_SURE
    }
}

/** Result of a broad country/region-based Fiqh suggestion (always requires user confirmation). */
data class FiqhRegionSuggestion(
    val preference: FiqhPreference,
    val regionLabel: String,
    val reason: String,
)

/**
 * Pure Kotlin helper offering respectful, country-level Fiqh suggestions.
 *
 * Uses only broad country/locale codes — never precise GPS coordinates and never auto-assigns.
 */
object FiqhRegionalRecommender {

    private val HANAFI_COUNTRIES = setOf("IN", "PK", "BD", "AF", "TR", "UZ", "KZ", "KG", "TJ", "TM", "BA", "AL", "XK")
    private val MALIKI_COUNTRIES = setOf("MA", "DZ", "TN", "LY", "MR", "SN", "ML", "NE", "NG", "GH", "SD", "TD", "CM")
    private val SHAFI_COUNTRIES = setOf("ID", "MY", "BN", "SG", "PH", "TH", "EG", "YE", "JO", "PS", "LB", "SY", "SO", "KE", "TZ", "MV")
    private val HANBALI_COUNTRIES = setOf("SA", "QA", "KW", "AE", "BH", "OM")
    private val JAFARI_COUNTRIES = setOf("IR", "IQ", "AZ")

    /** Returns an optional suggestion for the given ISO-3166 country code, or null if unclear. */
    fun suggestForCountryCode(countryCode: String?): FiqhRegionSuggestion? {
        val code = countryCode?.trim()?.uppercase(Locale.US)?.takeIf { it.length == 2 } ?: return null
        return when (code) {
            in HANAFI_COUNTRIES -> FiqhRegionSuggestion(
                preference = FiqhPreference.HANAFI,
                regionLabel = Locale("", code).getDisplayCountry(Locale.ENGLISH).ifBlank { code },
                reason = "Hanafi is commonly followed in this region. You can confirm or choose another preference anytime.",
            )
            in MALIKI_COUNTRIES -> FiqhRegionSuggestion(
                preference = FiqhPreference.MALIKI,
                regionLabel = Locale("", code).getDisplayCountry(Locale.ENGLISH).ifBlank { code },
                reason = "Maliki is commonly followed in this region. You can confirm or choose another preference anytime.",
            )
            in SHAFI_COUNTRIES -> FiqhRegionSuggestion(
                preference = FiqhPreference.SHAFI,
                regionLabel = Locale("", code).getDisplayCountry(Locale.ENGLISH).ifBlank { code },
                reason = "Shafi'i is commonly followed in this region. You can confirm or choose another preference anytime.",
            )
            in HANBALI_COUNTRIES -> FiqhRegionSuggestion(
                preference = FiqhPreference.HANBALI,
                regionLabel = Locale("", code).getDisplayCountry(Locale.ENGLISH).ifBlank { code },
                reason = "Hanbali is commonly followed in this region (some communities also follow a Salafi-oriented approach). You can confirm or choose another preference anytime.",
            )
            in JAFARI_COUNTRIES -> FiqhRegionSuggestion(
                preference = FiqhPreference.JAFARI,
                regionLabel = Locale("", code).getDisplayCountry(Locale.ENGLISH).ifBlank { code },
                reason = "Ja'fari is commonly followed in this region. You can confirm or choose another preference anytime.",
            )
            else -> null
        }
    }
}
