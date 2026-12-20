package com.desarrollodroide.adventurelog.feature.locations.ui.screens.addEdit.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.desarrollodroide.adventurelog.core.model.TrailFormData
import com.desarrollodroide.adventurelog.feature.locations.ui.components.LocationsIconBadge
import com.desarrollodroide.adventurelog.feature.locations.ui.components.LocationsSectionCard
import com.desarrollodroide.adventurelog.feature.locations.ui.components.LocationsTextField
import com.desarrollodroide.adventurelog.feature.locations.ui.screens.addEdit.data.LocationFormData
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 外部徒步/骑行轨迹链接分组（纯 Miuix 0.9.4）。
 */
@Composable
fun TrailsSection(
    formData: LocationFormData,
    onFormDataChange: (LocationFormData) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var link by remember { mutableStateOf("") }
    val colors = MiuixTheme.colorScheme

    LocationsSectionCard(
        title = "轨迹 (${formData.trails.size})",
        icon = ChinaIcons.Map,
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = modifier,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            LocationsTextField(
                value = name,
                onValueChange = { name = it },
                label = "轨迹名称",
                leadingIcon = ChinaIcons.Map,
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            )

            LocationsTextField(
                value = link,
                onValueChange = { link = it },
                label = "外部链接（AllTrails、两步路等）",
                leadingIcon = ChinaIcons.Link,
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Done,
                ),
            )

            val canAdd = name.isNotBlank() && link.isNotBlank()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                Button(
                    onClick = {
                        onFormDataChange(
                            formData.copy(
                                trails = formData.trails + TrailFormData(
                                    name = name.trim(),
                                    link = link.trim(),
                                ),
                            ),
                        )
                        name = ""
                        link = ""
                    },
                    enabled = canAdd,
                    colors = ButtonDefaults.buttonColorsPrimary(),
                    insideMargin = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
                ) {
                    Icon(
                        imageVector = ChinaIcons.Add,
                        contentDescription = null,
                        tint = if (canAdd) colors.onPrimary else colors.disabledOnPrimaryButton,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "添加轨迹",
                        style = MiuixTheme.textStyles.button,
                        color = if (canAdd) colors.onPrimary else colors.disabledOnPrimaryButton,
                    )
                }
            }

            if (formData.trails.isNotEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 14.dp,
                    colors = CardDefaults.defaultColors(
                        color = colors.surfaceContainerHigh,
                        contentColor = colors.onSurfaceContainer,
                    ),
                ) {
                    formData.trails.forEachIndexed { index, trail ->
                        if (index > 0) {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 60.dp, end = 14.dp),
                                color = colors.dividerLine.copy(alpha = 0.45f),
                            )
                        }
                        TrailRow(
                            trail = trail,
                            onRemove = {
                                onFormDataChange(
                                    formData.copy(
                                        trails = formData.trails.filterIndexed { i, _ -> i != index },
                                    ),
                                )
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TrailRow(
    trail: TrailFormData,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        LocationsIconBadge(icon = ChinaIcons.Map)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = trail.name,
                style = MiuixTheme.textStyles.body1,
                fontWeight = FontWeight.Medium,
                color = colors.onSurfaceContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = trail.link,
                style = MiuixTheme.textStyles.footnote1,
                color = colors.onSurfaceVariantSummary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(onClick = onRemove) {
            Icon(
                imageVector = ChinaIcons.Delete,
                contentDescription = "移除轨迹",
                tint = colors.error,
                modifier = Modifier.size(19.dp),
            )
        }
    }
}
