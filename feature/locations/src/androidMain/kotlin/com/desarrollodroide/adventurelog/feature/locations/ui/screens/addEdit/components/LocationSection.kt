package com.desarrollodroide.adventurelog.feature.locations.ui.screens.addEdit.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.adventurelog.china.contract.ChinaPoiSearchItemUiModel
import com.adventurelog.china.ui.components.ChinaPoiSearchResultItem
import com.desarrollodroide.adventurelog.core.model.ChinaPoiCategoryLabels
import com.desarrollodroide.adventurelog.core.model.GeocodeSearchResult
import com.desarrollodroide.adventurelog.feature.locations.ui.components.LocationsIconBadge
import com.desarrollodroide.adventurelog.feature.locations.ui.components.LocationsSectionCard
import com.desarrollodroide.adventurelog.feature.locations.ui.components.LocationsTextField
import com.desarrollodroide.adventurelog.feature.locations.ui.screens.addEdit.data.LocationFormData
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons

import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme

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
    onSearchLocationNow: (String) -> Unit = onSearchLocation,
    onClearLocationSearch: () -> Unit = {},
    onAddressCopied: (String) -> Unit = {},
    onReverseGeocode: (Double, Double) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showSearchResults by remember { mutableStateOf(false) }
    val clipboardManager = LocalClipboardManager.current
    val colors = MiuixTheme.colorScheme
    val isDark = colors.surface.luminance() < 0.5f

    // 2 字起检索；ViewModel 统一负责防抖，手动搜索会取消这里的待执行任务。
    LaunchedEffect(searchQuery, locationSearchCity) {
        if (searchQuery.trim().length >= 2) {
            onSearchLocation(searchQuery)
            showSearchResults = true
        } else if (searchQuery.isEmpty()) {
            showSearchResults = false
            onClearLocationSearch()
        }
    }

    LocationsSectionCard(
        title = "位置",
        icon = ChinaIcons.Location,
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = modifier,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            LocationsTextField(
                value = formData.location,
                onValueChange = { onFormDataChange(formData.copy(location = it)) },
                label = "详细地址或位置名称",
                leadingIcon = ChinaIcons.Location,
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            )

            LocationsTextField(
                value = locationSearchCity,
                onValueChange = onSearchCityChange,
                label = "限定城市（可选，如：北京）",
                leadingIcon = ChinaIcons.Map,
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LocationsTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = "搜索国内地点 / POI",
                    leadingIcon = ChinaIcons.Search,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            if (searchQuery.isNotBlank()) {
                                onSearchLocationNow(searchQuery)
                                showSearchResults = true
                            }
                        },
                    ),
                    modifier = Modifier.weight(1f),
                )

                if (searchQuery.isNotEmpty()) {
                    if (isSearchingLocation) {
                        Box(
                            modifier = Modifier.size(44.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(size = 22.dp)
                        }
                    } else {
                        TextButton(
                            text = "搜索",
                            onClick = {
                                onSearchLocationNow(searchQuery)
                                showSearchResults = true
                            },
                            colors = ButtonDefaults.textButtonColorsPrimary(),
                            insideMargin = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        )
                    }
                }
            }

            if (showSearchResults && locationSearchDegraded) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isDark) Color(0xFF3E2E14) else Color(0xFFFFF4E0),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = ChinaIcons.Info,
                            contentDescription = null,
                            tint = if (isDark) Color(0xFFFFC266) else Color(0xFFB36B00),
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = locationSearchDegradedMessage
                                ?: ChinaPoiCategoryLabels.DEFAULT_DEGRADED_MESSAGE,
                            style = MiuixTheme.textStyles.footnote1,
                            color = if (isDark) Color(0xFFFFDFB0) else Color(0xFF6B4200),
                        )
                    }
                }
            }

            if (showSearchResults && locationSearchResults.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "搜索结果",
                        style = MiuixTheme.textStyles.footnote1,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.primary,
                    )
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
                                        longitude = result.longitude,
                                    ),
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

            // 交互式地图选点
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp),
                cornerRadius = 18.dp,
                insideMargin = PaddingValues(0.dp),
                colors = CardDefaults.defaultColors(
                    color = colors.surfaceContainerHigh,
                    contentColor = colors.onSurfaceContainer,
                ),
            ) {
                LocationMapSection(
                    latitude = formData.latitude,
                    longitude = formData.longitude,
                    onMapClick = { lat, lon ->
                        onFormDataChange(
                            formData.copy(
                                latitude = lat.toString(),
                                longitude = lon.toString(),
                            ),
                        )
                        onReverseGeocode(lat, lon)
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }

            if (formData.latitude != null && formData.longitude != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 14.dp,
                    colors = CardDefaults.defaultColors(
                        color = colors.surfaceContainerHigh,
                        contentColor = colors.onSurfaceContainer,
                    ),
                    insideMargin = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        LocationsIconBadge(
                            icon = ChinaIcons.Location,
                            tint = colors.onPrimary,
                            containerColor = colors.primary,
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = "已设置位置坐标",
                                style = MiuixTheme.textStyles.body1,
                                fontWeight = FontWeight.Medium,
                                color = colors.onSurfaceContainer,
                            )
                            Text(
                                text = "纬度：${formData.latitude}  经度：${formData.longitude}",
                                style = MiuixTheme.textStyles.footnote1,
                                color = colors.onSurfaceVariantSummary,
                            )
                        }
                        IconButton(
                            onClick = {
                                onFormDataChange(
                                    formData.copy(
                                        location = "",
                                        latitude = null,
                                        longitude = null,
                                    ),
                                )
                                searchQuery = ""
                                showSearchResults = false
                                onClearLocationSearch()
                            },
                        ) {
                            Icon(
                                imageVector = ChinaIcons.Clear,
                                contentDescription = "清除位置",
                                tint = colors.onSurfaceVariantActions,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
