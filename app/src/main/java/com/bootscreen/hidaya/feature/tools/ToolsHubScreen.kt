package com.bootscreen.hidaya.feature.tools

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.bootscreen.hidaya.core.designsystem.components.IslamicScreenHeader
import com.bootscreen.hidaya.core.designsystem.components.SectionHeader
import com.bootscreen.hidaya.core.designsystem.icons.IslamicIcons
import com.bootscreen.hidaya.core.theme.IslamicThemeTokens
import com.bootscreen.hidaya.domain.LocationResolver
import com.bootscreen.hidaya.domain.repository.AppPreferencesRepository
import com.bootscreen.hidaya.domain.repository.LocationRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class ToolsHubUiState(
    val latitude: Double? = null,
    val longitude: Double? = null,
    val cityLabel: String = "",
)

@HiltViewModel
class ToolsHubViewModel @Inject constructor(
    private val preferencesRepository: AppPreferencesRepository,
    private val locationRepository: LocationRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ToolsHubUiState())
    val uiState: StateFlow<ToolsHubUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val prefs = preferencesRepository.preferences.first()
            val liveGps = if (prefs.useDeviceLocation &&
                locationRepository.hasLocationPermission() &&
                locationRepository.isLocationServicesEnabled()
            ) {
                locationRepository.getCurrentLocation().getOrNull()?.also { loc ->
                    preferencesRepository.saveLastGpsLocation(
                        latitude = loc.latitude,
                        longitude = loc.longitude,
                        altitudeMeters = loc.altitudeMeters,
                        cityName = loc.cityName,
                    )
                }
            } else {
                null
            }
            val resolved = LocationResolver.resolve(prefs = prefs, liveGps = liveGps)
            _uiState.value = ToolsHubUiState(
                latitude = resolved.latitude,
                longitude = resolved.longitude,
                cityLabel = resolved.label,
            )
        }
    }
}

/**
 * Hub for extra Islamic utilities: Adhkar & Duas, 99 Names of Allah, Tasbih Counter,
 * Hijri Calendar & Events, Ramadan Timetable, Zakat Calculator, and Nearby Mosques.
 */
@Composable
fun ToolsHubScreen(
    onBack: () -> Unit,
    onOpenAdhkar: () -> Unit,
    onOpenHisnulMuslim: () -> Unit,
    onOpenSukoon: () -> Unit,
    onOpenSunniSchools: () -> Unit,
    onOpenNearbyMosques: () -> Unit,
    onOpenNamesOfAllah: () -> Unit,
    onOpenTasbih: () -> Unit,
    onOpenCalendar: (initialRamadanTab: Boolean) -> Unit,
    onOpenZakat: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ToolsHubViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = IslamicThemeTokens.colors
    val context = LocalContext.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        IslamicScreenHeader(
            title = "Islamic Tools",
            subtitle = "Daily worship and calendar utilities",
            navigationIcon = IslamicIcons.ArrowLeft,
            navigationContentDescription = "Navigate back",
            onNavigationClick = onBack,
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            SectionHeader(title = "Remembrance & Calm")

            ToolActionCard(
                icon = IslamicIcons.Moon,
                title = "Sukoon (Emotional Peace)",
                subtitle = "Verified Quran & Sunnah duas for anxiety, sadness, anger, patience & calm",
                onClick = onOpenSukoon,
                accentGold = true,
            )

            ToolActionCard(
                icon = IslamicIcons.Books,
                title = "Hisnul Muslim (Fortress of the Muslim)",
                subtitle = "Complete 132 authentic chapters with Arabic, sources, and tap counters",
                onClick = onOpenHisnulMuslim,
                accentGold = true,
            )

            ToolActionCard(
                icon = IslamicIcons.Sun,
                title = "Adhkar & Duas",
                subtitle = "Morning, evening, after salah, home, travel & daily supplications",
                onClick = onOpenAdhkar,
            )

            ToolActionCard(
                icon = IslamicIcons.Star,
                title = "99 Names of Allah",
                subtitle = "Asma-ul-Husna with Arabic calligraphy, transliteration, and meanings",
                onClick = onOpenNamesOfAllah,
            )

            ToolActionCard(
                icon = IslamicIcons.Beads,
                title = "Tasbih Counter",
                subtitle = "Minimal dhikr counter with haptic feedback and preset targets",
                onClick = onOpenTasbih,
            )

            ToolActionCard(
                icon = IslamicIcons.Quran,
                title = "Sunni Fiqh Traditions",
                subtitle = "Hanafi, Maliki, Shafi'i, Hanbali & Ahl al-Hadith guides with Asr alignment",
                onClick = onOpenSunniSchools,
            )

            SectionHeader(title = "Calendar, Giving & Community")

            ToolActionCard(
                icon = IslamicIcons.Calendar,
                title = "Hijri Calendar & Events",
                subtitle = "Umm al-Qura monthly view and key Islamic dates",
                onClick = { onOpenCalendar(false) },
            )

            ToolActionCard(
                icon = IslamicIcons.Moon,
                title = "Ramadan Timetable",
                subtitle = "30-day Sehri (Fajr) & Iftar (Maghrib) schedule for your location",
                onClick = { onOpenCalendar(true) },
            )

            ToolActionCard(
                icon = IslamicIcons.Books,
                title = "Zakat Calculator",
                subtitle = "Calculate annual 2.5% Zakat against Gold or Silver Nisab",
                onClick = onOpenZakat,
            )

            ToolActionCard(
                icon = IslamicIcons.MapPin,
                title = "Nearby Mosques",
                subtitle = if (uiState.cityLabel.isNotBlank()) {
                    "Find nearest mosques around ${uiState.cityLabel} with distance & directions"
                } else {
                    "Find nearest mosques with distance and directions"
                },
                onClick = onOpenNearbyMosques,
                accentGold = true,
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun ToolActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    accentGold: Boolean = false,
) {
    val colors = IslamicThemeTokens.colors
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (accentGold) colors.goldAccent.copy(alpha = 0.4f) else colors.outline,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(
                        color = if (accentGold) colors.goldAccent.copy(alpha = 0.14f) else colors.surfaceHigh,
                        shape = RoundedCornerShape(12.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (accentGold) colors.goldAccent else colors.primaryGreen,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = IslamicIcons.ChevronRight,
                contentDescription = null,
                tint = colors.textMuted,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

internal fun launchNearbyMosquesMap(
    context: Context,
    latitude: Double?,
    longitude: Double?,
) {
    val geoUri = if (latitude != null && longitude != null) {
        Uri.parse("geo:$latitude,$longitude?q=mosque")
    } else {
        Uri.parse("geo:0,0?q=mosque")
    }
    val geoIntent = Intent(Intent.ACTION_VIEW, geoUri)
    if (geoIntent.resolveActivity(context.packageManager) != null) {
        context.startActivity(geoIntent)
        return
    }
    val webUri = if (latitude != null && longitude != null) {
        Uri.parse("https://www.google.com/maps/search/mosque/@$latitude,$longitude,14z")
    } else {
        Uri.parse("https://www.google.com/maps/search/mosque")
    }
    val webIntent = Intent(Intent.ACTION_VIEW, webUri)
    if (webIntent.resolveActivity(context.packageManager) != null) {
        context.startActivity(webIntent)
    } else {
        Toast.makeText(context, "No maps or browser app installed", Toast.LENGTH_SHORT).show()
    }
}
