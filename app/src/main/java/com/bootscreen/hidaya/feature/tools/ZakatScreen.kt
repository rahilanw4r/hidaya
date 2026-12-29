package com.bootscreen.hidaya.feature.tools

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bootscreen.hidaya.core.designsystem.components.IslamicScreenHeader
import com.bootscreen.hidaya.core.designsystem.components.SectionHeader
import com.bootscreen.hidaya.core.designsystem.icons.IslamicIcons
import com.bootscreen.hidaya.core.theme.IslamicThemeTokens
import com.bootscreen.hidaya.domain.model.NisabStandard
import java.text.NumberFormat
import java.util.Locale

/**
 * Zakat al-Mal calculator screen supporting Gold (87.48 g) and Silver (612.36 g) Nisab standards
 * with editable metal prices per gram and instant 2.5% calculation.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ZakatScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ZakatViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = IslamicThemeTokens.colors
    val breakdown = uiState.breakdown
    val currency = uiState.selectedCurrency
    var showCurrencyPicker by remember { mutableStateOf(false) }
    var currencyQuery by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        IslamicScreenHeader(
            title = "Zakat Calculator",
            subtitle = "Annual 2.5% calculation",
            navigationIcon = IslamicIcons.ArrowLeft,
            navigationContentDescription = "Navigate back",
            onNavigationClick = onBack,
            actionIcon = IslamicIcons.RotateCcw,
            actionContentDescription = "Reset values",
            onActionClick = viewModel::resetAll,
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = colors.surface,
                border = BorderStroke(
                    1.dp,
                    if (breakdown.isEligible) colors.goldAccent.copy(alpha = 0.65f) else colors.outline,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Estimated Zakat Due (2.5%)",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textMuted,
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (breakdown.isEligible) {
                                colors.primaryGreen.copy(alpha = 0.18f)
                            } else {
                                colors.surfaceHigh
                            },
                        ) {
                            Text(
                                text = if (breakdown.isEligible) "Eligible (Above Nisab)" else "Below Nisab",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (breakdown.isEligible) colors.primaryGreen else colors.textMuted,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }

                    Text(
                        text = formatCurrencyAmount(breakdown.zakatDue, currency.symbol),
                        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.goldAccent,
                    )

                    HorizontalDivider(color = colors.outline)

                    SummaryRow("Total Zakatable Assets", formatCurrencyAmount(breakdown.totalAssets, currency.symbol))
                    SummaryRow("Short-term Liabilities", formatCurrencyAmount(breakdown.liabilities, currency.symbol))
                    SummaryRow("Net Zakatable Wealth", formatCurrencyAmount(breakdown.netZakatableWealth, currency.symbol))
                    SummaryRow(
                        "Nisab Threshold (${uiState.nisabStandard.label})",
                        formatCurrencyAmount(breakdown.nisabThreshold, currency.symbol),
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showCurrencyPicker = true },
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Currency: ${currency.code} (${currency.symbol})",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary,
                        )
                        Text(
                            text = if (uiState.isLiveRates) {
                                "${currency.displayName}  •  Live FX rates (${uiState.currencies.size} currencies)"
                            } else {
                                "${currency.displayName}  •  166 world currencies (offline fallback)"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = viewModel::refreshRates,
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(
                                imageVector = IslamicIcons.Refresh,
                                contentDescription = "Refresh exchange rates",
                                tint = colors.goldAccent,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                        Icon(
                            imageVector = IslamicIcons.ChevronRight,
                            contentDescription = "Choose currency",
                            tint = colors.textMuted,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            SectionHeader(title = "Nisab Standard & Metal Rates")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                NisabStandard.entries.forEach { standard ->
                    val selected = uiState.nisabStandard == standard
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.selectNisabStandard(standard) },
                        label = { Text(standard.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.primaryGreen.copy(alpha = 0.22f),
                            selectedLabelColor = colors.goldAccent,
                            containerColor = colors.surface,
                            labelColor = colors.textMuted,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                DecimalField(
                    label = "Gold price / g",
                    value = uiState.goldPriceText,
                    onValueChange = viewModel::updateGoldPrice,
                    modifier = Modifier.weight(1f),
                )
                DecimalField(
                    label = "Silver price / g",
                    value = uiState.silverPriceText,
                    onValueChange = viewModel::updateSilverPrice,
                    modifier = Modifier.weight(1f),
                )
            }
            Text(
                text = "Enter metal rates per gram and asset values in your local currency.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted,
            )

            SectionHeader(title = "Zakatable Assets")
            DecimalField(
                label = "Cash & bank balances",
                value = uiState.cashText,
                onValueChange = viewModel::updateCash,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                DecimalField(
                    label = "Gold owned (grams)",
                    value = uiState.goldGramsText,
                    onValueChange = viewModel::updateGoldGrams,
                    modifier = Modifier.weight(1f),
                )
                DecimalField(
                    label = "Silver owned (grams)",
                    value = uiState.silverGramsText,
                    onValueChange = viewModel::updateSilverGrams,
                    modifier = Modifier.weight(1f),
                )
            }
            DecimalField(
                label = "Investments, shares & savings",
                value = uiState.investmentsText,
                onValueChange = viewModel::updateInvestments,
            )
            DecimalField(
                label = "Business trade inventory",
                value = uiState.businessInventoryText,
                onValueChange = viewModel::updateBusinessInventory,
            )
            DecimalField(
                label = "Money owed to you (receivables)",
                value = uiState.receivablesText,
                onValueChange = viewModel::updateReceivables,
            )

            SectionHeader(title = "Deductions")
            DecimalField(
                label = "Short-term debts & immediate bills due",
                value = uiState.liabilitiesText,
                onValueChange = viewModel::updateLiabilities,
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showCurrencyPicker) {
        val filteredCurrencies = remember(uiState.currencies, currencyQuery) {
            val q = currencyQuery.trim()
            if (q.isBlank()) {
                uiState.currencies
            } else {
                uiState.currencies.filter {
                    it.code.contains(q, ignoreCase = true) ||
                        it.displayName.contains(q, ignoreCase = true) ||
                        it.symbol.contains(q, ignoreCase = true)
                }
            }
        }
        ModalBottomSheet(
            onDismissRequest = { showCurrencyPicker = false },
            containerColor = colors.surface,
            contentColor = colors.textPrimary,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Select World Currency",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                )
                OutlinedTextField(
                    value = currencyQuery,
                    onValueChange = { currencyQuery = it },
                    singleLine = true,
                    placeholder = { Text("Search INR, PKR, SAR, USD, Euro...") },
                    leadingIcon = {
                        Icon(
                            imageVector = IslamicIcons.Search,
                            contentDescription = null,
                            tint = colors.textMuted,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(filteredCurrencies, key = { it.code }) { item ->
                        val selected = item.code == currency.code
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) colors.deepGreen else colors.surfaceHigh,
                            border = BorderStroke(
                                1.dp,
                                if (selected) colors.goldAccent.copy(alpha = 0.6f) else colors.outline,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.selectCurrency(item)
                                    showCurrencyPicker = false
                                    currencyQuery = ""
                                },
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${item.code}  •  ${item.displayName}",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.textPrimary,
                                    )
                                    Text(
                                        text = "1 USD = ${formatAmount(item.ratePerUsd)} ${item.code}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textMuted,
                                    )
                                }
                                Text(
                                    text = item.symbol,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = colors.goldAccent,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    val colors = IslamicThemeTokens.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = colors.textPrimary,
        )
    }
}

@Composable
private fun DecimalField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = IslamicThemeTokens.colors
    OutlinedTextField(
        value = value,
        onValueChange = { raw ->
            val sanitized = raw.filter { it.isDigit() || it == '.' }
            if (sanitized.count { it == '.' } <= 1) {
                onValueChange(sanitized)
            }
        },
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = colors.surface,
            unfocusedContainerColor = colors.surface,
            focusedBorderColor = colors.goldAccent,
            unfocusedBorderColor = colors.outline,
        ),
        modifier = modifier.fillMaxWidth(),
    )
}

private fun formatCurrencyAmount(amount: Double, symbol: String): String {
    return "$symbol ${formatAmount(amount)}"
}

private val ZAKAT_AMOUNT_FORMATTER: NumberFormat = NumberFormat.getNumberInstance(Locale.US).apply {
    minimumFractionDigits = 2
    maximumFractionDigits = 2
}

private fun formatAmount(amount: Double): String = synchronized(ZAKAT_AMOUNT_FORMATTER) {
    ZAKAT_AMOUNT_FORMATTER.format(amount)
}
