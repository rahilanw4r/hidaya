package com.bootscreen.hidaya.feature.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.bootscreen.hidaya.core.designsystem.components.IslamicScreenHeader
import com.bootscreen.hidaya.core.designsystem.icons.IslamicIcons
import com.bootscreen.hidaya.core.theme.IslamicThemeTokens
import com.bootscreen.hidaya.domain.model.FiqhPreference
import com.bootscreen.hidaya.domain.model.FiqhRegionalRecommender
import com.bootscreen.hidaya.domain.repository.AppPreferences
import com.bootscreen.hidaya.domain.repository.AppPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class FiqhPreferenceViewModel @Inject constructor(
    private val preferencesRepository: AppPreferencesRepository,
) : ViewModel() {

    val preferences: StateFlow<AppPreferences> = preferencesRepository.preferences.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AppPreferences(),
    )

    fun selectPreference(preference: FiqhPreference, applySuggestedAsr: Boolean = false) {
        viewModelScope.launch {
            preferencesRepository.setFiqhPreference(preference, markCompleted = true)
            if (applySuggestedAsr) {
                preference.suggestedAsrMadhab?.let { madhab ->
                    preferencesRepository.setAsrMadhab(madhab)
                }
            }
        }
    }
}

/**
 * Dedicated Fiqh / Madhhab & religious approach selection screen.
 *
 * Uses only broad country-level suggestions (never precise GPS coordinates) and never
 * assigns a preference without explicit user confirmation.
 */
@Composable
fun FiqhPreferenceScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FiqhPreferenceViewModel = hiltViewModel(),
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val colors = IslamicThemeTokens.colors
    val regionSuggestion = remember {
        FiqhRegionalRecommender.suggestForCountryCode(Locale.getDefault().country)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding(),
    ) {
        IslamicScreenHeader(
            title = "Fiqh Preference",
            subtitle = "Choose how prayer guidance is tailored for you",
            navigationIcon = IslamicIcons.ArrowLeft,
            navigationContentDescription = "Navigate back",
            onNavigationClick = onBack,
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!prefs.hasCompletedFiqhSetup && regionSuggestion != null) {
                item(key = "regional_suggestion") {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = colors.deepGreen,
                        border = BorderStroke(1.dp, colors.onHeroGold.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "Regional Suggestion • ${regionSuggestion.regionLabel}",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.onHeroGold,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = regionSuggestion.reason,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onHeroPrimary,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = {
                                        viewModel.selectPreference(
                                            regionSuggestion.preference,
                                            applySuggestedAsr = true,
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.onHeroGold,
                                        contentColor = colors.deepGreen,
                                    ),
                                ) {
                                    Text("Use ${regionSuggestion.preference.displayName}")
                                }
                                OutlinedButton(
                                    onClick = {
                                        viewModel.selectPreference(prefs.fiqhPreference, applySuggestedAsr = false)
                                    },
                                    border = BorderStroke(1.dp, colors.onHeroMuted.copy(alpha = 0.5f)),
                                ) {
                                    Text("Choose manually", color = colors.onHeroPrimary)
                                }
                            }
                        }
                    }
                }
            }

            items(FiqhPreference.entries, key = { it.name }) { option ->
                val selected = prefs.fiqhPreference == option
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (selected) colors.selectedTint else colors.surface,
                    border = BorderStroke(
                        1.dp,
                        if (selected) colors.selectedAccentText else colors.outline,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(role = Role.RadioButton) {
                            viewModel.selectPreference(option, applySuggestedAsr = false)
                        },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = option.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) colors.selectedAccentText else colors.textPrimary,
                            )
                            Text(
                                text = option.shortSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted,
                            )
                            if (option.isMethodologyNote) {
                                Text(
                                    text = "Note: You can separately adjust your Asr calculation method in Prayer Settings.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.selectedAccentText,
                                )
                            }
                        }
                        if (selected) {
                            Icon(
                                imageVector = IslamicIcons.CheckCircle,
                                contentDescription = "Selected",
                                tint = colors.selectedAccentText,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(20.dp),
                            )
                        }
                    }
                }
            }

            item(key = "note_footer") {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "You can change your Fiqh preference anytime from the menu or Settings. All classical differences are presented respectfully.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
