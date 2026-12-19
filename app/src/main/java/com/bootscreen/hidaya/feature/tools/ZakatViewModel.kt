package com.bootscreen.hidaya.feature.tools

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bootscreen.hidaya.data.tools.CurrencyRatesRepository
import com.bootscreen.hidaya.data.tools.WorldCurrencyRate
import com.bootscreen.hidaya.domain.ZakatCalculator
import com.bootscreen.hidaya.domain.model.NisabStandard
import com.bootscreen.hidaya.domain.model.ZakatBreakdown
import com.bootscreen.hidaya.domain.model.ZakatInput
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.Currency
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ZakatUiState(
    val cashText: String = "",
    val goldGramsText: String = "",
    val silverGramsText: String = "",
    val investmentsText: String = "",
    val businessInventoryText: String = "",
    val receivablesText: String = "",
    val liabilitiesText: String = "",
    val goldPriceText: String = "85.0",
    val silverPriceText: String = "1.05",
    val nisabStandard: NisabStandard = NisabStandard.SILVER_612_36G,
    val breakdown: ZakatBreakdown = ZakatCalculator.calculate(ZakatInput()),
    val selectedCurrency: WorldCurrencyRate = WorldCurrencyRate(
        code = "USD",
        displayName = "US Dollar",
        symbol = "$",
        ratePerUsd = 1.0,
    ),
    val currencies: List<WorldCurrencyRate> = emptyList(),
    val isLiveRates: Boolean = false,
    val isRefreshingRates: Boolean = false,
)

@HiltViewModel
class ZakatViewModel @Inject constructor(
    private val currencyRatesRepository: CurrencyRatesRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ZakatUiState())
    val uiState: StateFlow<ZakatUiState> = _uiState.asStateFlow()

    init {
        loadCurrencies()
    }

    private fun loadCurrencies() {
        viewModelScope.launch {
            val defaultCode = runCatching { Currency.getInstance(Locale.getDefault()).currencyCode }
                .getOrNull()
                ?.uppercase(Locale.US)
                ?: "USD"
            val fallback = runCatching { currencyRatesRepository.loadFallbackRates() }.getOrNull()
            if (fallback != null && fallback.currencies.isNotEmpty()) {
                val initial = fallback.currencies.firstOrNull { it.code == defaultCode }
                    ?: fallback.currencies.firstOrNull { it.code == "USD" }
                    ?: fallback.currencies.first()
                applyCurrencySnapshot(
                    currencies = fallback.currencies,
                    selected = initial,
                    isLive = false,
                    isRefreshing = true,
                )
            } else {
                _uiState.update { it.copy(isRefreshingRates = true) }
            }

            currencyRatesRepository.fetchLiveRates()
                .onSuccess { live ->
                    val currentCode = _uiState.value.selectedCurrency.code
                    val updatedSelected = live.currencies.firstOrNull { it.code == currentCode }
                        ?: live.currencies.firstOrNull { it.code == "USD" }
                        ?: live.currencies.first()
                    applyCurrencySnapshot(
                        currencies = live.currencies,
                        selected = updatedSelected,
                        isLive = true,
                        isRefreshing = false,
                    )
                }
                .onFailure {
                    _uiState.update { it.copy(isRefreshingRates = false) }
                }
        }
    }

    fun refreshRates() {
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshingRates = true) }
            currencyRatesRepository.fetchLiveRates()
                .onSuccess { live ->
                    val currentCode = _uiState.value.selectedCurrency.code
                    val updatedSelected = live.currencies.firstOrNull { it.code == currentCode }
                        ?: live.currencies.first()
                    applyCurrencySnapshot(
                        currencies = live.currencies,
                        selected = updatedSelected,
                        isLive = true,
                        isRefreshing = false,
                    )
                }
                .onFailure {
                    _uiState.update { it.copy(isRefreshingRates = false) }
                }
        }
    }

    fun selectCurrency(currency: WorldCurrencyRate) {
        val prevRate = _uiState.value.selectedCurrency.ratePerUsd.takeIf { it > 0.0 } ?: 1.0
        val scale = currency.ratePerUsd / prevRate
        val newGold = ((_uiState.value.goldPriceText.toDoubleOrNull() ?: (DEFAULT_GOLD_USD * prevRate)) * scale)
        val newSilver = ((_uiState.value.silverPriceText.toDoubleOrNull() ?: (DEFAULT_SILVER_USD * prevRate)) * scale)
        updateAndRecalculate {
            it.copy(
                selectedCurrency = currency,
                goldPriceText = formatRateNumber(newGold),
                silverPriceText = formatRateNumber(newSilver),
            )
        }
    }

    fun updateCash(value: String) = updateAndRecalculate { it.copy(cashText = value) }
    fun updateGoldGrams(value: String) = updateAndRecalculate { it.copy(goldGramsText = value) }
    fun updateSilverGrams(value: String) = updateAndRecalculate { it.copy(silverGramsText = value) }
    fun updateInvestments(value: String) = updateAndRecalculate { it.copy(investmentsText = value) }
    fun updateBusinessInventory(value: String) = updateAndRecalculate { it.copy(businessInventoryText = value) }
    fun updateReceivables(value: String) = updateAndRecalculate { it.copy(receivablesText = value) }
    fun updateLiabilities(value: String) = updateAndRecalculate { it.copy(liabilitiesText = value) }
    fun updateGoldPrice(value: String) = updateAndRecalculate { it.copy(goldPriceText = value) }
    fun updateSilverPrice(value: String) = updateAndRecalculate { it.copy(silverPriceText = value) }

    fun selectNisabStandard(standard: NisabStandard) =
        updateAndRecalculate { it.copy(nisabStandard = standard) }

    fun resetAll() {
        val current = _uiState.value
        val rate = current.selectedCurrency.ratePerUsd
        val resetGold = formatRateNumber(DEFAULT_GOLD_USD * rate)
        val resetSilver = formatRateNumber(DEFAULT_SILVER_USD * rate)
        _uiState.value = ZakatUiState(
            goldPriceText = resetGold,
            silverPriceText = resetSilver,
            selectedCurrency = current.selectedCurrency,
            currencies = current.currencies,
            isLiveRates = current.isLiveRates,
        )
        updateAndRecalculate { it }
    }

    private fun applyCurrencySnapshot(
        currencies: List<WorldCurrencyRate>,
        selected: WorldCurrencyRate,
        isLive: Boolean,
        isRefreshing: Boolean,
    ) {
        updateAndRecalculate {
            it.copy(
                currencies = currencies,
                selectedCurrency = selected,
                goldPriceText = formatRateNumber(DEFAULT_GOLD_USD * selected.ratePerUsd),
                silverPriceText = formatRateNumber(DEFAULT_SILVER_USD * selected.ratePerUsd),
                isLiveRates = isLive,
                isRefreshingRates = isRefreshing,
            )
        }
    }

    private fun updateAndRecalculate(transform: (ZakatUiState) -> ZakatUiState) {
        _uiState.update { current ->
            val updated = transform(current)
            val input = ZakatInput(
                cashAndBank = updated.cashText.toDoubleOrNull() ?: 0.0,
                goldGrams = updated.goldGramsText.toDoubleOrNull() ?: 0.0,
                silverGrams = updated.silverGramsText.toDoubleOrNull() ?: 0.0,
                investmentsAndShares = updated.investmentsText.toDoubleOrNull() ?: 0.0,
                businessInventory = updated.businessInventoryText.toDoubleOrNull() ?: 0.0,
                receivables = updated.receivablesText.toDoubleOrNull() ?: 0.0,
                shortTermLiabilities = updated.liabilitiesText.toDoubleOrNull() ?: 0.0,
                goldPricePerGram = updated.goldPriceText.toDoubleOrNull() ?: 0.0,
                silverPricePerGram = updated.silverPriceText.toDoubleOrNull() ?: 0.0,
                nisabStandard = updated.nisabStandard,
            )
            updated.copy(breakdown = ZakatCalculator.calculate(input))
        }
    }

    private fun formatRateNumber(value: Double): String =
        String.format(Locale.US, "%.2f", value)

    private companion object {
        const val DEFAULT_GOLD_USD = 85.0
        const val DEFAULT_SILVER_USD = 1.05
    }
}
