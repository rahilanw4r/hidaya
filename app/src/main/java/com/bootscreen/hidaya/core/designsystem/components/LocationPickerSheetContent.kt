package com.bootscreen.hidaya.core.designsystem.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.bootscreen.hidaya.R
import com.bootscreen.hidaya.core.designsystem.icons.IslamicIcons
import com.bootscreen.hidaya.core.theme.IslamicThemeTokens
import com.bootscreen.hidaya.domain.LocationFailureReason
import com.bootscreen.hidaya.domain.LocationResolver
import com.bootscreen.hidaya.domain.model.PresetCities
import java.util.Locale

/**
 * Shared modal bottom-sheet body for switching between Device GPS,
 * searchable worldwide cities, or custom manual latitude/longitude coordinates.
 */
@Composable
fun LocationPickerSheetContent(
    useDeviceLocation: Boolean,
    hasLocationPermission: Boolean,
    isLocationServicesEnabled: Boolean,
    locationErrorReason: LocationFailureReason?,
    selectedCityId: String,
    useCustomCoordinates: Boolean,
    customLatitude: Double?,
    customLongitude: Double?,
    customLocationLabel: String?,
    lastGpsLabel: String?,
    onUseDeviceLocation: () -> Unit,
    onSelectCity: (String) -> Unit,
    onSaveCustomCoordinates: (latitude: Double, longitude: Double, label: String?) -> Unit,
    onOpenLocationSettings: () -> Unit,
    onOpenAppSettings: () -> Unit,
) {
    val colors = IslamicThemeTokens.colors
    var searchQuery by remember { mutableStateOf("") }
    var showCustomForm by remember(useCustomCoordinates) { mutableStateOf(useCustomCoordinates) }
    var latInput by remember(customLatitude) {
        mutableStateOf(customLatitude?.let { String.format(Locale.US, "%.4f", it) }.orEmpty())
    }
    var lonInput by remember(customLongitude) {
        mutableStateOf(customLongitude?.let { String.format(Locale.US, "%.4f", it) }.orEmpty())
    }
    var customLabelInput by remember(customLocationLabel) {
        mutableStateOf(customLocationLabel.orEmpty())
    }
    var customError by remember { mutableStateOf<String?>(null) }

    val filteredCities = remember(searchQuery) { PresetCities.search(searchQuery) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.location_picker_title),
            style = MaterialTheme.typography.titleLarge,
            color = colors.textPrimary,
        )

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (useDeviceLocation) {
                colors.deepGreen.copy(alpha = if (colors.isDark) 0.55f else 0.12f)
            } else {
                colors.surfaceHigh
            },
            border = BorderStroke(
                1.dp,
                if (useDeviceLocation) colors.primaryGreen else colors.outline,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onUseDeviceLocation),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = IslamicIcons.MapPin,
                        contentDescription = null,
                        tint = colors.goldAccent,
                        modifier = Modifier.size(20.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.location_use_gps),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                        )
                        val gpsSubtitle = when {
                            !hasLocationPermission -> "Grant approximate or precise location permission"
                            !isLocationServicesEnabled || locationErrorReason == LocationFailureReason.GPS_DISABLED ->
                                "Device Location Services (GPS) are turned off"
                            lastGpsLabel != null && useDeviceLocation ->
                                "Active • $lastGpsLabel"
                            else -> "Compute times automatically for your coordinates"
                        }
                        Text(
                            text = gpsSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted,
                        )
                    }
                    if (useDeviceLocation && hasLocationPermission && isLocationServicesEnabled) {
                        Icon(
                            imageVector = IslamicIcons.CheckCircle,
                            contentDescription = "Active",
                            tint = colors.goldAccent,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                if (useDeviceLocation && (!isLocationServicesEnabled || locationErrorReason == LocationFailureReason.GPS_DISABLED)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onOpenLocationSettings,
                            border = BorderStroke(1.dp, colors.goldAccent),
                        ) {
                            Text(stringResource(R.string.action_turn_on_gps), color = colors.goldAccent)
                        }
                    }
                } else if (useDeviceLocation && !hasLocationPermission) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = onOpenAppSettings) {
                            Text(stringResource(R.string.action_app_settings), color = colors.goldAccent)
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.location_pick_city_format, filteredCities.size),
                style = MaterialTheme.typography.labelLarge,
                color = colors.textMuted,
            )
            TextButton(onClick = { showCustomForm = !showCustomForm }) {
                Text(
                    text = stringResource(
                        if (showCustomForm) R.string.location_hide_custom else R.string.location_custom_lat_lon,
                    ),
                    color = colors.goldAccent,
                )
            }
        }

        AnimatedVisibility(visible = showCustomForm) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.surfaceHigh,
                border = BorderStroke(
                    1.dp,
                    if (!useDeviceLocation && useCustomCoordinates) colors.primaryGreen else colors.outline,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = stringResource(R.string.location_manual_coords),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = latInput,
                            onValueChange = {
                                latInput = it
                                customError = null
                            },
                            label = { Text(stringResource(R.string.location_latitude)) },
                            placeholder = { Text("23.8103") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = colors.primaryGreen,
                                unfocusedBorderColor = colors.outline,
                                focusedTextColor = colors.textPrimary,
                                unfocusedTextColor = colors.textPrimary,
                            ),
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = lonInput,
                            onValueChange = {
                                lonInput = it
                                customError = null
                            },
                            label = { Text(stringResource(R.string.location_longitude)) },
                            placeholder = { Text("90.4125") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = colors.primaryGreen,
                                unfocusedBorderColor = colors.outline,
                                focusedTextColor = colors.textPrimary,
                                unfocusedTextColor = colors.textPrimary,
                            ),
                            modifier = Modifier.weight(1f),
                        )
                    }
                    OutlinedTextField(
                        value = customLabelInput,
                        onValueChange = { customLabelInput = it },
                        label = { Text(stringResource(R.string.location_area_optional)) },
                        placeholder = { Text("e.g. Uttara, Dhaka") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.primaryGreen,
                            unfocusedBorderColor = colors.outline,
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    customError?.let { err ->
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.goldAccent,
                        )
                    }
                    Button(
                        onClick = {
                            val parsedLat = latInput.trim().toDoubleOrNull()
                            val parsedLon = lonInput.trim().toDoubleOrNull()
                            if (!LocationResolver.validateCoordinates(parsedLat, parsedLon)) {
                                customError = "Enter valid latitude (-90 to 90) and longitude (-180 to 180)."
                            } else {
                                onSaveCustomCoordinates(parsedLat!!, parsedLon!!, customLabelInput)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primaryGreen,
                            contentColor = colors.background,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 46.dp),
                    ) {
                        Text(stringResource(R.string.location_save_coords))
                    }
                }
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text(stringResource(R.string.location_search_city_hint)) },
            singleLine = true,
            leadingIcon = {
                Icon(
                    imageVector = IslamicIcons.Search,
                    contentDescription = null,
                    tint = colors.textMuted,
                    modifier = Modifier.size(18.dp),
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(
                            imageVector = IslamicIcons.Close,
                            contentDescription = "Clear search",
                            tint = colors.textMuted,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            },
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = colors.primaryGreen,
                unfocusedBorderColor = colors.outline,
                focusedContainerColor = colors.surfaceHigh,
                unfocusedContainerColor = colors.surfaceHigh,
                focusedTextColor = colors.textPrimary,
                unfocusedTextColor = colors.textPrimary,
            ),
            modifier = Modifier.fillMaxWidth(),
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 320.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(filteredCities, key = { it.id }) { city ->
                val selected = !useDeviceLocation && !useCustomCoordinates && selectedCityId == city.id
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) {
                        colors.deepGreen.copy(alpha = if (colors.isDark) 0.55f else 0.12f)
                    } else {
                        colors.surfaceHigh
                    },
                    border = BorderStroke(
                        1.dp,
                        if (selected) colors.primaryGreen else colors.outline,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelectCity(city.id) },
                ) {
                    Row(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = city.displayLabel,
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.textPrimary,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            )
                            Text(
                                text = city.timeZoneId.replace('_', ' '),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textMuted,
                            )
                        }
                        if (selected) {
                            Icon(
                                imageVector = IslamicIcons.CheckCircle,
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
