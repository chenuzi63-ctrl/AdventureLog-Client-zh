package com.desarrollodroide.adventurelog.feature.locations.ui.screens.addEdit.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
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
import androidx.compose.ui.unit.dp
import com.desarrollodroide.adventurelog.core.model.userTags
import com.desarrollodroide.adventurelog.feature.locations.ui.components.LocationsSectionCard
import com.desarrollodroide.adventurelog.feature.locations.ui.components.LocationsTextField
import com.desarrollodroide.adventurelog.feature.locations.ui.screens.addEdit.data.LocationFormData
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TagsSection(
    formData: LocationFormData,
    onFormDataChange: (LocationFormData) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    var tagInput by remember { mutableStateOf("") }
    val shown = formData.tags.userTags()
    val colors = MiuixTheme.colorScheme

    val addTag = {
        val cleaned = tagInput.trim()
        if (cleaned.isNotEmpty()) {
            onFormDataChange(formData.copy(tags = formData.tags + cleaned))
            tagInput = ""
        }
    }

    LocationsSectionCard(
        title = "标签 (${shown.size})",
        icon = ChinaIcons.Pin,
        expanded = expanded,
        onExpandedChange = { expanded = it },
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LocationsTextField(
                    value = tagInput,
                    onValueChange = { tagInput = it },
                    label = "添加标签",
                    leadingIcon = ChinaIcons.Pin,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { addTag() }),
                    modifier = Modifier.weight(1f),
                )

                val canAdd = tagInput.isNotBlank()
                IconButton(
                    onClick = addTag,
                    enabled = canAdd,
                    backgroundColor = if (canAdd) colors.primary else colors.disabledPrimaryButton,
                    cornerRadius = 14.dp,
                    minWidth = 46.dp,
                    minHeight = 46.dp,
                ) {
                    Icon(
                        imageVector = ChinaIcons.Add,
                        contentDescription = "添加标签",
                        tint = if (canAdd) colors.onPrimary else colors.disabledOnPrimaryButton,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            if (shown.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    shown.forEach { tag ->
                        RemovableTagChip(
                            text = tag,
                            onRemove = {
                                onFormDataChange(
                                    formData.copy(tags = formData.tags.filter { it != tag }),
                                )
                            },
                        )
                    }
                }
            } else {
                Text(
                    text = "暂无标签",
                    style = MiuixTheme.textStyles.body2,
                    color = colors.onSurfaceVariantSummary,
                    modifier = Modifier.padding(vertical = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun RemovableTagChip(
    text: String,
    onRemove: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Surface(
        shape = CircleShape,
        color = colors.secondaryContainer,
        contentColor = colors.onSecondaryContainer,
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = text,
                style = MiuixTheme.textStyles.body2,
                fontWeight = FontWeight.Medium,
                color = colors.onSecondaryContainer,
            )
            Icon(
                imageVector = ChinaIcons.Close,
                contentDescription = "移除标签 $text",
                tint = colors.onSecondaryContainer,
                modifier = Modifier
                    .size(16.dp)
                    .clickable(onClick = onRemove),
            )
        }
    }
}
