package com.rahil.islamic.feature.tools

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rahil.islamic.core.designsystem.components.IslamicScreenHeader
import com.rahil.islamic.core.designsystem.components.SectionHeader
import com.rahil.islamic.core.designsystem.icons.IslamicIcons
import com.rahil.islamic.core.theme.IslamicThemeTokens
import com.rahil.islamic.domain.model.NisabStandard
import java.text.NumberFormat
import java.util.Locale

/**
 * Zakat al-Mal calculator screen supporting Gold (87.48 g) and Silver (612.36 g) Nisab standards
 * with editable metal prices per gram and instant 2.5% calculation.
 */
@Composable
fun ZakatScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ZakatViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = IslamicThemeTokens.colors
    val breakdown = uiState.breakdown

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
                        text = formatAmount(breakdown.zakatDue),
                        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.goldAccent,
                    )

                    HorizontalDivider(color = colors.outline)

                    SummaryRow("Total Zakatable Assets", formatAmount(breakdown.totalAssets))
                    SummaryRow("Short-term Liabilities", formatAmount(breakdown.liabilities))
                    SummaryRow("Net Zakatable Wealth", formatAmount(breakdown.netZakatableWealth))
                    SummaryRow(
                        "Nisab Threshold (${uiState.nisabStandard.label})",
                        formatAmount(breakdown.nisabThreshold),
                    )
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

private fun formatAmount(amount: Double): String {
    val formatter = NumberFormat.getNumberInstance(Locale.US).apply {
        minimumFractionDigits = 2
        maximumFractionDigits = 2
    }
    return formatter.format(amount)
}
