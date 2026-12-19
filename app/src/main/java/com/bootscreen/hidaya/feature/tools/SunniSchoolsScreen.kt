package com.bootscreen.hidaya.feature.tools

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.bootscreen.hidaya.core.designsystem.components.IslamicScreenHeader
import com.bootscreen.hidaya.core.designsystem.icons.IslamicIcons
import com.bootscreen.hidaya.core.theme.IslamicThemeTokens
import com.bootscreen.hidaya.domain.model.AsrMadhab
import com.bootscreen.hidaya.domain.repository.AppPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SunniTraditionGuide(
    val id: String,
    val name: String,
    val founderOrBasis: String,
    val regions: String,
    val methodology: String,
    val prayerNotes: String,
    val recommendedAsrMadhab: AsrMadhab,
)

private val SUNNI_TRADITIONS = listOf(
    SunniTraditionGuide(
        id = "hanafi",
        name = "Hanafi",
        founderOrBasis = "Imam Abu Hanifa al-Nu'man (80–150 AH)",
        regions = "South Asia, Turkey, Central Asia, the Levant, and the Balkans",
        methodology = "Rooted in Kufa's scholarly circle, emphasizing Quran, established Sunnah, careful analogical reasoning (Qiyas), and juristic equity (Istihsan).",
        prayerNotes = "Asr begins when an object's shadow reaches twice its height plus the noon shadow. Hands are placed below the navel, and Amin is recited softly.",
        recommendedAsrMadhab = AsrMadhab.HANAFI,
    ),
    SunniTraditionGuide(
        id = "maliki",
        name = "Maliki",
        founderOrBasis = "Imam Malik ibn Anas (93–179 AH)",
        regions = "Morocco, Algeria, Tunisia, Libya, West Africa, and Sudan",
        methodology = "Anchored in the preserved communal practice of the people of Madinah ('Amal Ahl al-Madinah), Quran, Hadith, and public interest (Maslahah).",
        prayerNotes = "Standard Asr time (1x shadow). Many followers release hands at the sides (Sadl) during standing, and predominantly recite the Quran in Riwayat Warsh or Qalun.",
        recommendedAsrMadhab = AsrMadhab.SHAFI,
    ),
    SunniTraditionGuide(
        id = "shafii",
        name = "Shafi'i",
        founderOrBasis = "Imam Muhammad ibn Idris al-Shafi'i (150–204 AH)",
        regions = "Indonesia, Malaysia, East Africa, Yemen, Egypt, and Kurdistan",
        methodology = "Systematized classical Usul al-Fiqh principles balancing textual revelation (Quran & authentic Sunnah), consensus (Ijma), and strict Qiyas.",
        prayerNotes = "Standard Asr time (1x shadow). Hands rest above the navel; Fajr often includes the Qunut supplication in the second rak'ah.",
        recommendedAsrMadhab = AsrMadhab.SHAFI,
    ),
    SunniTraditionGuide(
        id = "hanbali",
        name = "Hanbali",
        founderOrBasis = "Imam Ahmad ibn Hanbal (164–241 AH)",
        regions = "Arabian Peninsula (Saudi Arabia, Qatar, Gulf) and international study circles",
        methodology = "Prioritizes explicit Quranic verses and authentic Prophetic reports (Hadith) and the understandings of the Companions above speculative analogy.",
        prayerNotes = "Standard Asr time (1x shadow). Places hands on the chest, says Amin aloud in audible prayers, and treats congregation closely with Prophetic descriptions.",
        recommendedAsrMadhab = AsrMadhab.SHAFI,
    ),
    SunniTraditionGuide(
        id = "athari",
        name = "Ahl al-Hadith / Athari Tradition",
        founderOrBasis = "Salafi & Classical Hadith Scholarship (Quran & Sahih Sunnah)",
        regions = "Saudi Arabia, South Asia (Ahl-i Hadith), Egypt, and global Hadith institutes",
        methodology = "Focuses directly on verified Sahih Hadith evidence across matters of worship rather than binding strictly to a single legal manual, while respecting the four Imams.",
        prayerNotes = "Follows standard majority Asr time (1x shadow) based on Hadith of Jibril's prayer timings, aloud Amin in audible prayers, and verified Prophetic adhkar.",
        recommendedAsrMadhab = AsrMadhab.SHAFI,
    ),
)

@HiltViewModel
class SunniSchoolsViewModel @Inject constructor(
    private val preferencesRepository: AppPreferencesRepository,
) : ViewModel() {

    val currentAsrMadhab: StateFlow<AsrMadhab> = preferencesRepository.preferences
        .map { it.asrMadhab }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AsrMadhab.SHAFI)

    fun applyAsrMadhab(madhab: AsrMadhab) {
        viewModelScope.launch {
            preferencesRepository.setAsrMadhab(madhab)
        }
    }
}

/**
 * Educational guide to Sunni jurisprudence traditions (Hanafi, Maliki, Shafi'i, Hanbali,
 * and Ahl al-Hadith) with quick prayer timing alignment.
 */
@Composable
fun SunniSchoolsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SunniSchoolsViewModel = hiltViewModel(),
) {
    val activeAsrMadhab by viewModel.currentAsrMadhab.collectAsStateWithLifecycle()
    val colors = IslamicThemeTokens.colors

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .navigationBarsPadding(),
    ) {
        IslamicScreenHeader(
            title = "Sunni Fiqh Traditions",
            subtitle = "Hanafi, Maliki, Shafi'i, Hanbali & Ahl al-Hadith",
            navigationIcon = IslamicIcons.ArrowLeft,
            navigationContentDescription = "Navigate back",
            onNavigationClick = onBack,
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(key = "intro") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.deepGreen,
                    border = BorderStroke(1.dp, colors.goldAccent.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "United in Creed, Diverse in Juristic Care",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.goldAccent,
                        )
                        Text(
                            text = "All Sunni schools share the Quran, authentic Sunnah, and Pillars of Islam. Their respected scholarly methods explain gentle differences in prayer posture, Asr calculation, and daily rulings.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textPrimary,
                        )
                    }
                }
            }

            items(SUNNI_TRADITIONS, key = { it.id }) { school ->
                val isApplied = activeAsrMadhab == school.recommendedAsrMadhab
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.surface,
                    border = BorderStroke(
                        1.dp,
                        if (isApplied) colors.primaryGreen.copy(alpha = 0.55f) else colors.outline,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = school.name,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.goldAccent,
                            )
                            Text(
                                text = if (school.recommendedAsrMadhab == AsrMadhab.HANAFI) "Asr 2x shadow" else "Asr 1x shadow",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textMuted,
                            )
                        }

                        Text(
                            text = school.founderOrBasis,
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textPrimary,
                        )

                        Text(
                            text = "Primary regions: ${school.regions}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.primaryGreen,
                        )

                        HorizontalDivider(color = colors.outline.copy(alpha = 0.5f))

                        Text(
                            text = school.methodology,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textPrimary,
                        )

                        Text(
                            text = school.prayerNotes,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted,
                        )

                        Spacer(modifier = Modifier.height(2.dp))
                        Button(
                            onClick = { viewModel.applyAsrMadhab(school.recommendedAsrMadhab) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isApplied) colors.surfaceHigh else colors.primaryGreen,
                                contentColor = if (isApplied) colors.goldAccent else colors.background,
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = if (isApplied) {
                                    "Prayer timings aligned"
                                } else {
                                    "Use ${school.name} Asr timing"
                                },
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }
    }
}
