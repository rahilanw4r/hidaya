package com.bootscreen.hidaya.domain

import com.bootscreen.hidaya.domain.model.NisabStandard
import com.bootscreen.hidaya.domain.model.ZakatBreakdown
import com.bootscreen.hidaya.domain.model.ZakatInput

/**
 * Pure Kotlin/JVM Zakat calculator implementing classical 2.5% annual Zakat al-Mal math
 * against the selected Gold (87.48 g) or Silver (612.36 g) Nisab threshold.
 */
object ZakatCalculator {

    const val ZAKAT_RATE = 0.025

    fun calculate(input: ZakatInput): ZakatBreakdown {
        val cash = sanitize(input.cashAndBank)
        val goldGrams = sanitize(input.goldGrams)
        val silverGrams = sanitize(input.silverGrams)
        val investments = sanitize(input.investmentsAndShares)
        val inventory = sanitize(input.businessInventory)
        val receivables = sanitize(input.receivables)
        val liabilities = sanitize(input.shortTermLiabilities)
        val goldPrice = sanitize(input.goldPricePerGram)
        val silverPrice = sanitize(input.silverPricePerGram)

        val goldValue = goldGrams * goldPrice
        val silverValue = silverGrams * silverPrice
        val totalAssets = cash + goldValue + silverValue + investments + inventory + receivables
        val netWealth = (totalAssets - liabilities).coerceAtLeast(0.0)

        val nisab = when (input.nisabStandard) {
            NisabStandard.GOLD_87_48G -> NisabStandard.GOLD_87_48G.grams * goldPrice
            NisabStandard.SILVER_612_36G -> NisabStandard.SILVER_612_36G.grams * silverPrice
        }

        val eligible = nisab > 0.0 && netWealth >= nisab
        val zakatDue = if (eligible) netWealth * ZAKAT_RATE else 0.0

        return ZakatBreakdown(
            goldValue = goldValue,
            silverValue = silverValue,
            totalAssets = totalAssets,
            liabilities = liabilities,
            netZakatableWealth = netWealth,
            nisabThreshold = nisab,
            isEligible = eligible,
            zakatDue = zakatDue,
        )
    }

    private fun sanitize(value: Double): Double =
        if (value.isFinite() && value > 0.0) value else 0.0
}
