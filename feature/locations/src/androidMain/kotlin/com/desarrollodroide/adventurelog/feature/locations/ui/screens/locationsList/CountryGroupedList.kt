package com.desarrollodroide.adventurelog.feature.locations.ui.screens.locationsList

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.desarrollodroide.adventurelog.core.model.Location
import com.desarrollodroide.adventurelog.feature.locations.model.CountryGroup
import com.desarrollodroide.adventurelog.feature.locations.ui.components.LocationListCard
import com.desarrollodroide.adventurelog.feature.ui.components.ContentColumn
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 按国家分组展示地点列表（纯 Miuix 0.9.4）。
 */
@Composable
internal fun CountryGroupedList(
    groups: List<CountryGroup>,
    onPlaceClick: (Location) -> Unit,
    onEdit: (Location) -> Unit,
    onAddPhoto: (Location) -> Unit,
    onDuplicate: (Location) -> Unit,
    onShare: (Location) -> Unit,
    onDelete: (Location) -> Unit,
    onManageCollections: (Location) -> Unit,
) {
    ContentColumn {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            groups.forEach { group ->
                item(key = "header-${group.country}", contentType = "header") {
                    CountryHeading(group, Modifier.padding(top = 12.dp, bottom = 4.dp))
                }
                items(group.locations, key = { it.id }, contentType = { "place" }) { place ->
                    LocationListCard(
                        location = place,
                        onClick = { onPlaceClick(place) },
                        onEdit = { onEdit(place) },
                        onAddPhoto = { onAddPhoto(place) },
                        onDuplicate = { onDuplicate(place) },
                        onShare = { onShare(place) },
                        onDelete = { onDelete(place) },
                        onManageCollections = { onManageCollections(place) },
                    )
                }
            }
        }
    }
}

@Composable
private fun CountryHeading(group: CountryGroup, modifier: Modifier = Modifier) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        flagOf(group.countryCode)?.let { Text(text = it, fontSize = 22.sp) }
        Text(
            text = group.country ?: "其他地区",
            style = MiuixTheme.textStyles.title3,
            fontWeight = FontWeight.Bold,
            color = colors.onSurface,
            modifier = Modifier.weight(1f, fill = false),
        )
        Surface(
            shape = CircleShape,
            color = colors.secondaryContainer,
            contentColor = colors.onSecondaryContainer,
        ) {
            Text(
                text = group.locations.size.toString(),
                style = MiuixTheme.textStyles.footnote1,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSecondaryContainer,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
            )
        }
    }
}

/** "JP" → 🇯🇵, from the two regional-indicator letters; null for anything that is not a code. */
internal fun flagOf(code: String?): String? {
    val letters = code?.trim()?.uppercase() ?: return null
    if (letters.length != 2 || !letters.all { it in 'A'..'Z' }) return null
    return letters.map { String(Character.toChars(0x1F1E6 + (it - 'A'))) }.joinToString("")
}

/** 国家分组首次加载指示器。 */
@Composable
internal fun CountryGroupsLoading() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(size = 32.dp)
    }
}
