package com.bootscreen.hidaya.domain

import com.bootscreen.hidaya.domain.model.NisabStandard
import com.bootscreen.hidaya.domain.model.ZakatInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ZakatCalculatorTest {

    @Test
    fun belowNisabReturnsZeroZakatAndNotEligible() {
        val result = ZakatCalculator.calculate(
            ZakatInput(
                cashAndBank = 500.0,
                silverPricePerGram = 1.0, // Silver nisab = 612.36
                nisabStandard = NisabStandard.SILVER_612_36G,
            ),
        )
        assertFalse(result.isEligible)
        assertEquals(612.36, result.nisabThreshold, 0.01)
        assertEquals(0.0, result.zakatDue, 0.001)
    }

    @Test
    fun aboveSilverNisabComputesTwoAndHalfPercentAfterLiabilities() {
        val result = ZakatCalculator.calculate(
            ZakatInput(
                cashAndBank = 5000.0,
                goldGrams = 10.0,
                goldPricePerGram = 80.0, // +800
                investmentsAndShares = 1200.0,
                shortTermLiabilities = 1000.0, // net = 6000
                silverPricePerGram = 1.0,
                nisabStandard = NisabStandard.SILVER_612_36G,
            ),
        )
        assertTrue(result.isEligible)
        assertEquals(7000.0, result.totalAssets, 0.01)
        assertEquals(6000.0, result.netZakatableWealth, 0.01)
        assertEquals(150.0, result.zakatDue, 0.01)
    }

    @Test
    fun goldNisabUses87Point48Grams() {
        val result = ZakatCalculator.calculate(
            ZakatInput(
                cashAndBank = 8000.0,
                goldPricePerGram = 100.0, // Gold nisab = 8748.0
                nisabStandard = NisabStandard.GOLD_87_48G,
            ),
        )
        assertFalse(result.isEligible)
        assertEquals(8748.0, result.nisabThreshold, 0.01)
        assertEquals(0.0, result.zakatDue, 0.01)
    }

    @Test
    fun negativeOrNanInputsAreClampedToZero() {
        val result = ZakatCalculator.calculate(
            ZakatInput(
                cashAndBank = -500.0,
                goldGrams = Double.NaN,
                shortTermLiabilities = 200.0,
                silverPricePerGram = 1.0,
            ),
        )
        assertEquals(0.0, result.totalAssets, 0.01)
        assertEquals(0.0, result.netZakatableWealth, 0.01)
        assertFalse(result.isEligible)
        assertEquals(0.0, result.zakatDue, 0.01)
    }
}
