package com.rahil.islamic.feature.tools

import androidx.lifecycle.ViewModel
import com.rahil.islamic.domain.ZakatCalculator
import com.rahil.islamic.domain.model.NisabStandard
import com.rahil.islamic.domain.model.ZakatBreakdown
import com.rahil.islamic.domain.model.ZakatInput
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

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
)

@HiltViewModel
class ZakatViewModel @Inject constructor() : ViewModel() {

    private val _uiState = MutableStateFlow(ZakatUiState())
    val uiState: StateFlow<ZakatUiState> = _uiState.asStateFlow()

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
        _uiState.value = ZakatUiState()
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
}
