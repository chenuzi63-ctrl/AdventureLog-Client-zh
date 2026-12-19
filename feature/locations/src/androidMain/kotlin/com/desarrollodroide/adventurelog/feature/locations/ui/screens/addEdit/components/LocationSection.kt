package com.desarrollodroide.adventurelog.feature.locations.ui.screens.addEdit.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocationCity
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.adventurelog.china.contract.ChinaPoiSearchItemUiModel
import com.adventurelog.china.ui.components.ChinaPoiSearchResultItem
import com.desarrollodroide.adventurelog.core.constants.ThemeMode
import com.desarrollodroide.adventurelog.core.model.ChinaPoiCategoryLabels
import com.desarrollodroide.adventurelog.core.model.GeocodeSearchResult
import com.desarrollodroide.adventurelog.feature.locations.ui.screens.addEdit.data.LocationFormData
import com.desarrollodroide.adventurelog.feature.ui.components.CompactPrimaryButton
import com.desarrollodroide.adventurelog.feature.ui.components.SectionCard
import com.desarrollodroide.adventurelog.feature.ui.components.StyledTextField
import com.desarrollodroide.adventurelog.feature.ui.theme.ChinaMiuixTheme

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LocationSection(
    formData: LocationFormData,
    onFormDataChange: (LocationFormData) -> Unit,
    locationSearchResults: List<GeocodeSearchResult> = emptyList(),
    locationSearchCity: String = "",
    locationSearchDegraded: Boolean = false,
    locationSearchDegradedMessage: String? = null,
    isSearchingLocation: Boolean = false,
    onSearchCityChange: (String) -> Unit = {},
    onSearchLocation: (String) -> Unit = {},
    onClearLocationSearch: () -> Unit = {},
    onAddressCopied: (String) -> Unit = {},
    onReverseGeocode: (Double, Double) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showSearchResults by remember { mutableStateOf(false) }
    val clipboardManager = LocalClipboardManager.current
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    // Debounce search (2+ chars so short Chinese landmarks like "故宫" / "西湖" work directly)
    LaunchedEffect(searchQuery, locationSearchCity) {
        if (searchQuery.trim().length >= 2) {
            kotlinx.coroutines.delay(500) // Wait 500ms after user stops typing
            onSearchLocation(searchQuery)
            showSearchResults = true
        } else if (searchQuery.isEmpty()) {
            showSearchResults = false
            onClearLocationSearch()
        }
    }

    SectionCard(
        title = "位置",
        icon = Icons.Outlined.LocationOn,
        expanded = expanded,
        onExpandedChange = { expanded = it }
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Location display field
            StyledTextField(
                value = formData.location,
                onValueChange = {
                    onFormDataChange(formData.copy(location = it))
                },
                label = "位置",
                icon = Icons.Default.LocationOn,
                singleLine = true
            )

            // City filter (optional, passed to /api/china/map/search/?city=...)
            StyledTextField(
                value = locationSearchCity,
                onValueChange = onSearchCityChange,
                label = "限定城市（可选，如：北京）",
                icon = Icons.Outlined.LocationCity,
                singleLine = true
            )

            // Search field
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    StyledTextField(
                        value = searchQuery,
                        onValueChange = {
                            searchQuery = it
                            // Debounced search is handled by LaunchedEffect
                        },
                        label = "搜索国内地点 / POI",
                        icon = Icons.Default.Search,
                        singleLine = true
                    )
                }

                if (searchQuery.isNotEmpty()) {
                    if (isSearchingLocation) {
                        LoadingIndicator(modifier = Modifier.padding(top = 4.dp))
                    } else {
                        CompactPrimaryButton(
                            onClick = {
                                onSearchLocation(searchQuery)
                                showSearchResults = true
                            },
                            text = "搜索",
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }

            // Soft Chinese degraded notice when AMap falls back to OSM
            if (showSearchResults && locationSearchDegraded) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isDark) Color(0xFF3E2E14) else Color(0xFFFFF4E0),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = if (isDark) Color(0xFFFFC266) else Color(0xFFB36B00),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = locationSearchDegradedMessage
                                ?: ChinaPoiCategoryLabels.DEFAULT_DEGRADED_MESSAGE,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isDark) Color(0xFFFFDFB0) else Color(0xFF6B4200),
                        )
                    }
                }
            }

            // Search results rendered with PR #3 ChinaPoiSearchResultItem (no third-party nav buttons)
            if (showSearchResults && locationSearchResults.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "搜索结果",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    ChinaMiuixTheme(themeMode = if (isDark) ThemeMode.DARK else ThemeMode.LIGHT) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            locationSearchResults.forEachIndexed { index, result ->
                                val itemModel = ChinaPoiSearchItemUiModel(
                                    id = result.addressType?.takeIf { it.isNotBlank() }
                                        ?: "poi_${index}_${result.latitude}_${result.longitude}",
                                    name = result.name,
                                    address = result.displayName,
                                    categoryLabel = ChinaPoiCategoryLabels.labelFor(result.category),
                                    providerLabel = ChinaPoiCategoryLabels.providerLabelFor(result.poweredBy),
                                )
                                ChinaPoiSearchResultItem(
                                    model = itemModel,
                                    onSelect = {
                                        onFormDataChange(
                                            formData.copy(
                                                location = result.displayName,
                                                latitude = result.latitude,
                                                longitude = result.longitude
                                            )
                                        )
                                        searchQuery = ""
                                        showSearchResults = false
                                        onClearLocationSearch()
                                    },
                                    onCopyAddress = {
                                        clipboardManager.setText(AnnotatedString(result.displayName))
                                        onAddressCopied(result.displayName)
                                    },
                                )
                            }
                        }
                    }
                }
            }

            // Map
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                )
            ) {
                LocationMapSection(
                    latitude = formData.latitude,
                    longitude = formData.longitude,
                    onMapClick = { lat, lon ->
                        onFormDataChange(
                            formData.copy(
                                latitude = lat.toString(),
                                longitude = lon.toString()
                            )
                        )
                        // Trigger reverse geocoding to get location name
                        onReverseGeocode(lat, lon)
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Coordinates info (optional display)
            if (formData.latitude != null && formData.longitude != null) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Primary: the pin is set, the row reports something done.
                        IconTile(
                            Icons.Default.LocationOn,
                            container = MaterialTheme.colorScheme.primary,
                            content = MaterialTheme.colorScheme.onPrimary
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "已设置位置",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "纬度：${formData.latitude}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "经度：${formData.longitude}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        IconButton(
                            onClick = {
                                onFormDataChange(
                                    formData.copy(
                                        location = "",
                                        latitude = null,
                                        longitude = null
                                    )
                                )
                                searchQuery = ""
                                showSearchResults = false
                                onClearLocationSearch()
                            },
                            shapes = IconButtonDefaults.shapes()
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CleaningServices,
                                contentDescription = "清除位置",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

/** A row's leading icon on a 40dp rounded square, as the settings and sort rows carry theirs. */
@Composable
private fun IconTile(
    icon: ImageVector,
    container: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    content: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = container,
        contentColor = content,
        modifier = Modifier.size(40.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
        }
    }
}
