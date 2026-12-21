package com.desarrollodroide.adventurelog.feature.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import com.desarrollodroide.adventurelog.feature.ui.theme.WithMiuixThemeFallback
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 地点位置快捷操作面板（纯 Miuix 0.9.4，宿主为公共 [TopLevelBottomSheet]）：
 * 不唤起任何第三方外部导航软件，仅提供“复制地址”与“复制经纬度”。
 *
 * @param show 由调用方持有；关闭时宿主会播完 Miuix 的收起动画再卸载。
 */
@Composable
fun OpenInMapsSheet(
    latitude: String,
    longitude: String,
    placeName: String,
    address: String? = null,
    shareUrl: String? = null,
    onDismiss: () -> Unit,
    onCannotOpen: () -> Unit = {},
    show: Boolean = true,
) {
    val clipboard = LocalClipboardManager.current
    val hasCoordinates = latitude.isNotBlank() && longitude.isNotBlank()
    val coordinates = if (hasCoordinates) "$latitude, $longitude" else ""
    val addressText = address?.takeIf { it.isNotBlank() } ?: placeName

    WithMiuixThemeFallback {
        TopLevelBottomSheet(
            show = show,
            title = "位置操作",
            onDismissRequest = onDismiss,
            insideMargin = DpSize(0.dp, 0.dp),
        ) {
            val colors = MiuixTheme.colorScheme
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = placeName,
                        style = MiuixTheme.textStyles.title3,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!address.isNullOrBlank() && address != placeName) {
                        Text(
                            text = address,
                            style = MiuixTheme.textStyles.body2,
                            color = colors.onSurfaceVariantSummary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (hasCoordinates) {
                        Text(
                            text = "经纬度：$coordinates",
                            style = MiuixTheme.textStyles.footnote1,
                            color = colors.onSurfaceVariantSummary,
                        )
                    }
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 18.dp,
                    insideMargin = PaddingValues(0.dp),
                    colors = CardDefaults.defaultColors(color = colors.surfaceContainerHigh),
                ) {
                    if (addressText.isNotBlank()) {
                        MapChoiceRow(
                            icon = ChinaIcons.Location,
                            title = "复制地址",
                            subtitle = addressText,
                            onClick = {
                                clipboard.setText(AnnotatedString(addressText))
                                onDismiss()
                            },
                        )
                    }
                    if (addressText.isNotBlank() && hasCoordinates) {
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    }
                    if (hasCoordinates) {
                        MapChoiceRow(
                            icon = ChinaIcons.Copy,
                            title = "复制经纬度",
                            subtitle = coordinates,
                            onClick = {
                                clipboard.setText(AnnotatedString(coordinates))
                                onDismiss()
                            },
                        )
                    }
                }

                TextButton(
                    text = "关闭",
                    onClick = onDismiss,
                    colors = ButtonDefaults.textButtonColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun MapChoiceRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .squircleBackground(color = colors.secondaryContainer, cornerRadius = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(20.dp),
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MiuixTheme.textStyles.body1,
                fontWeight = FontWeight.Medium,
                color = colors.onSurfaceContainer,
            )
            Text(
                text = subtitle,
                style = MiuixTheme.textStyles.footnote1,
                color = colors.onSurfaceVariantSummary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
