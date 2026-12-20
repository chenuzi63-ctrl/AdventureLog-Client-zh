package com.desarrollodroide.adventurelog.feature.collections.ui.screens.addEditTransportation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.desarrollodroide.adventurelog.core.model.GeocodeSearchResult
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsLocationSearchSheet
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsSectionCard
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsTextField
import com.desarrollodroide.adventurelog.feature.collections.ui.screens.addEditTransportation.data.TransportationFormData
import com.desarrollodroide.adventurelog.feature.ui.components.MapView
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun LocationTransportationSection(
    formData: TransportationFormData,
    onFormDataChange: (TransportationFormData) -> Unit,
    locationSearchResults: List<GeocodeSearchResult>,
    isSearchingLocation: Boolean,
    onSearchLocation: (String) -> Unit,
    onClearLocationSearch: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    var showFromLocationSearch by remember { mutableStateOf(false) }
    var showToLocationSearch by remember { mutableStateOf(false) }
    val colors = MiuixTheme.colorScheme

    CollectionsSectionCard(
        title = "位置信息",
        icon = ChinaIcons.Location,
        expanded = expanded,
        onExpandedChange = { expanded = it },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CollectionsTextField(
                    value = formData.fromLocation,
                    onValueChange = { onFormDataChange(formData.copy(fromLocation = it)) },
                    label = "出发地点",
                    leadingIcon = ChinaIcons.World,
                    modifier = Modifier.weight(1f),
                )

                IconButton(
                    onClick = { showFromLocationSearch = true },
                    backgroundColor = colors.primaryContainer,
                    cornerRadius = 14.dp,
                    minWidth = 52.dp,
                    minHeight = 52.dp,
                ) {
                    Icon(
                        imageVector = ChinaIcons.Search,
                        contentDescription = "搜索地点",
                        tint = colors.onPrimaryContainer,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CollectionsTextField(
                    value = formData.toLocation,
                    onValueChange = { onFormDataChange(formData.copy(toLocation = it)) },
                    label = "目的地点",
                    leadingIcon = ChinaIcons.Location,
                    modifier = Modifier.weight(1f),
                )

                IconButton(
                    onClick = { showToLocationSearch = true },
                    backgroundColor = colors.primaryContainer,
                    cornerRadius = 14.dp,
                    minWidth = 52.dp,
                    minHeight = 52.dp,
                ) {
                    Icon(
                        imageVector = ChinaIcons.Search,
                        contentDescription = "搜索地点",
                        tint = colors.onPrimaryContainer,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Text(
                text = "路线地图",
                style = MiuixTheme.textStyles.body1,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurfaceContainer,
            )

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp)
                    .squircleClip(16.dp),
                cornerRadius = 16.dp,
                insideMargin = PaddingValues(0.dp),
            ) {
                MapView(
                    originLat = formData.originLatitude?.toDoubleOrNull(),
                    originLng = formData.originLongitude?.toDoubleOrNull(),
                    destinationLat = formData.destinationLatitude?.toDoubleOrNull(),
                    destinationLng = formData.destinationLongitude?.toDoubleOrNull(),
                    onMapClick = { _, _ -> },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    CollectionsLocationSearchSheet(
        show = showFromLocationSearch,
        title = "搜索出发地点",
        searchResults = locationSearchResults,
        isSearching = isSearchingLocation,
        onSearch = onSearchLocation,
        onLocationSelected = { result ->
            onFormDataChange(
                formData.copy(
                    fromLocation = result.displayName,
                    originLatitude = result.latitude,
                    originLongitude = result.longitude,
                ),
            )
            showFromLocationSearch = false
            onClearLocationSearch()
        },
        onDismiss = {
            showFromLocationSearch = false
            onClearLocationSearch()
        },
    )

    CollectionsLocationSearchSheet(
        show = showToLocationSearch,
        title = "搜索目的地点",
        searchResults = locationSearchResults,
        isSearching = isSearchingLocation,
        onSearch = onSearchLocation,
        onLocationSelected = { result ->
            onFormDataChange(
                formData.copy(
                    toLocation = result.displayName,
                    destinationLatitude = result.latitude,
                    destinationLongitude = result.longitude,
                ),
            )
            showToLocationSearch = false
            onClearLocationSearch()
        },
        onDismiss = {
            showToLocationSearch = false
            onClearLocationSearch()
        },
    )
}
