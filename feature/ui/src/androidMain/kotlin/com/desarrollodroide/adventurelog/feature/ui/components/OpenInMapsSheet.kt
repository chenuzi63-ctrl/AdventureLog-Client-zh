package com.desarrollodroide.adventurelog.feature.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.desarrollodroide.adventurelog.feature.ui.theme.AdventureType

/**
 * 地点位置快捷操作面板：不唤起任何第三方外部导航软件，仅提供“复制地址”与“复制经纬度”。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OpenInMapsSheet(
    latitude: String,
    longitude: String,
    placeName: String,
    address: String? = null,
    shareUrl: String? = null,
    onDismiss: () -> Unit,
    onCannotOpen: () -> Unit = {}
) {
    val clipboard = LocalClipboardManager.current
    val hasCoordinates = latitude.isNotBlank() && longitude.isNotBlank()
    val coordinates = if (hasCoordinates) "$latitude, $longitude" else ""
    val addressText = address?.takeIf { it.isNotBlank() } ?: placeName

    val copies = buildList {
        if (addressText.isNotBlank()) {
            add(MapChoice(Icons.Outlined.Place, "复制地址") {
                clipboard.setText(AnnotatedString(addressText))
                onDismiss()
            })
        }
        if (hasCoordinates) {
            add(MapChoice(Icons.Outlined.ContentCopy, "复制经纬度") {
                clipboard.setText(AnnotatedString(coordinates))
                onDismiss()
            })
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = placeName,
                    style = AdventureType.display(30.sp),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (!address.isNullOrBlank() && address != placeName) {
                    Text(
                        text = address,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (hasCoordinates) {
                    Text(
                        text = coordinates,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (copies.isNotEmpty()) {
                MapChoiceGroup(copies)
            }
        }
    }
}

private class MapChoice(val icon: ImageVector, val label: String, val onClick: () -> Unit)

@Composable
private fun MapChoiceGroup(choices: List<MapChoice>) {
    Column(verticalArrangement = Arrangement.spacedBy(SegmentedListDefaults.Gap)) {
        choices.forEachIndexed { index, choice ->
            MapAction(choice, SegmentedListDefaults.shapeFor(index, choices.size))
        }
    }
}

@Composable
private fun MapAction(choice: MapChoice, shape: Shape) {
    Surface(shape = shape, color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .clickable(role = Role.Button, onClick = choice.onClick)
                .heightIn(min = 60.dp)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(choice.icon, contentDescription = null, modifier = Modifier.size(22.dp))
                }
            }
            Text(text = choice.label, style = MaterialTheme.typography.titleMedium)
        }
    }
}
