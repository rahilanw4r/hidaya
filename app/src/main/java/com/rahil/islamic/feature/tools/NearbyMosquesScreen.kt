package com.rahil.islamic.feature.tools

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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.rahil.islamic.core.designsystem.components.IslamicScreenHeader
import com.rahil.islamic.core.designsystem.icons.IslamicIcons
import com.rahil.islamic.core.theme.IslamicThemeTokens
import com.rahil.islamic.data.tools.MosqueFinderRepository
import com.rahil.islamic.data.tools.MosqueLocatorMath
import com.rahil.islamic.domain.model.NearbyMosque
import com.rahil.islamic.domain.model.PresetCities
import com.rahil.islamic.domain.repository.AppPreferencesRepository
import com.rahil.islamic.domain.repository.LocationRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class NearbyMosquesUiState(
    val isLoading: Boolean = true,
    val locationLabel: String = "",
    val latitude: Double = PresetCities.DEFAULT.latitude,
    val longitude: Double = PresetCities.DEFAULT.longitude,
    val mosques: List<NearbyMosque> = emptyList(),
    val errorMessage: String? = null,
)

@HiltViewModel
class NearbyMosquesViewModel @Inject constructor(
    private val locationRepository: LocationRepository,
    private val preferencesRepository: AppPreferencesRepository,
    private val mosqueFinderRepository: MosqueFinderRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(NearbyMosquesUiState())
    val uiState: StateFlow<NearbyMosquesUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val prefs = preferencesRepository.preferences.first()
            var lat: Double
            var lon: Double
            var label: String
            if (prefs.useDeviceLocation && locationRepository.hasLocationPermission()) {
                val gps = locationRepository.getCurrentLocation().getOrNull()
                if (gps != null) {
                    lat = gps.latitude
                    lon = gps.longitude
                    label = gps.cityName ?: "GPS Coordinates"
                } else {
                    val city = PresetCities.ALL.firstOrNull { it.id == prefs.manualCityId } ?: PresetCities.DEFAULT
                    lat = city.latitude
                    lon = city.longitude
                    label = city.displayLabel
                }
            } else {
                val city = PresetCities.ALL.firstOrNull { it.id == prefs.manualCityId } ?: PresetCities.DEFAULT
                lat = city.latitude
                lon = city.longitude
                label = city.displayLabel
            }

            mosqueFinderRepository.findNearestMosques(lat, lon)
                .onSuccess { list ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            locationLabel = label,
                            latitude = lat,
                            longitude = lon,
                            mosques = list,
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            locationLabel = label,
                            latitude = lat,
                            longitude = lon,
                            errorMessage = err.message ?: "Unable to fetch nearby mosques right now.",
                        )
                    }
                }
        }
    }
}

/**
 * Displays the nearest mosques sorted by distance from the user's current location with 1-tap navigation.
 */
@Composable
fun NearbyMosquesScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: NearbyMosquesViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = IslamicThemeTokens.colors
    val context = LocalContext.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .navigationBarsPadding(),
    ) {
        IslamicScreenHeader(
            title = "Nearest Mosques",
            subtitle = if (uiState.locationLabel.isNotBlank()) "Around ${uiState.locationLabel}" else "Discover masajid nearby",
            navigationIcon = IslamicIcons.ArrowLeft,
            navigationContentDescription = "Navigate back",
            onNavigationClick = onBack,
            actionIcon = IslamicIcons.Refresh,
            actionContentDescription = "Refresh nearby mosques",
            onActionClick = viewModel::refresh,
        )

        when {
            uiState.isLoading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CircularProgressIndicator(color = colors.primaryGreen)
                        Text(
                            text = "Locating nearest masajid...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textMuted,
                        )
                    }
                }
            }

            uiState.errorMessage != null && uiState.mosques.isEmpty() -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.outline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "Could not load mosque directory",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary,
                            )
                            Text(
                                text = uiState.errorMessage ?: "Please check your internet connection or open your Maps app.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = viewModel::refresh,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.primaryGreen,
                                        contentColor = colors.background,
                                    ),
                                ) {
                                    Text("Retry")
                                }
                                Button(
                                    onClick = { launchNearbyMosquesMap(context, uiState.latitude, uiState.longitude) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.surfaceHigh,
                                        contentColor = colors.goldAccent,
                                    ),
                                ) {
                                    Text("Open Maps")
                                }
                            }
                        }
                    }
                }
            }

            uiState.mosques.isEmpty() -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.outline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "No listed mosques found within 25 km",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary,
                            )
                            Button(
                                onClick = { launchNearbyMosquesMap(context, uiState.latitude, uiState.longitude) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.primaryGreen,
                                    contentColor = colors.background,
                                ),
                            ) {
                                Text("Search in Maps App")
                            }
                        }
                    }
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(uiState.mosques, key = { "${it.name}_${it.latitude}_${it.longitude}" }) { mosque ->
                        MosqueCard(
                            mosque = mosque,
                            onDirections = { openMosqueDirections(context, mosque) },
                        )
                    }
                    item(key = "maps_fallback") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = colors.surfaceHigh,
                            border = BorderStroke(1.dp, colors.outline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { launchNearbyMosquesMap(context, uiState.latitude, uiState.longitude) },
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "View all mosques on Maps",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.goldAccent,
                                )
                                Icon(
                                    imageVector = IslamicIcons.ChevronRight,
                                    contentDescription = null,
                                    tint = colors.goldAccent,
                                    modifier = Modifier.size(18.dp),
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
private fun MosqueCard(
    mosque: NearbyMosque,
    onDirections: () -> Unit,
) {
    val colors = IslamicThemeTokens.colors
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onDirections),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(colors.deepGreen, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = IslamicIcons.MapPin,
                    contentDescription = null,
                    tint = colors.goldAccent,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = mosque.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = mosque.address,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${MosqueLocatorMath.formatDistance(mosque.distanceKm)}  •  ${MosqueLocatorMath.compassLabel(mosque.bearingDegrees)} (${mosque.bearingDegrees.toInt()} deg)",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.primaryGreen,
                )
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = colors.surfaceHigh,
                border = BorderStroke(1.dp, colors.goldAccent.copy(alpha = 0.55f)),
                modifier = Modifier.clickable(onClick = onDirections),
            ) {
                Text(
                    text = "Go",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.goldAccent,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                )
            }
        }
    }
}

private fun openMosqueDirections(context: Context, mosque: NearbyMosque) {
    val label = Uri.encode(mosque.name)
    val geoUri = Uri.parse("geo:${mosque.latitude},${mosque.longitude}?q=${mosque.latitude},${mosque.longitude}($label)")
    val geoIntent = Intent(Intent.ACTION_VIEW, geoUri)
    if (geoIntent.resolveActivity(context.packageManager) != null) {
        context.startActivity(geoIntent)
        return
    }
    val webUri = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=${mosque.latitude},${mosque.longitude}")
    val webIntent = Intent(Intent.ACTION_VIEW, webUri)
    if (webIntent.resolveActivity(context.packageManager) != null) {
        context.startActivity(webIntent)
    } else {
        Toast.makeText(context, "No maps or browser app installed", Toast.LENGTH_SHORT).show()
    }
}
