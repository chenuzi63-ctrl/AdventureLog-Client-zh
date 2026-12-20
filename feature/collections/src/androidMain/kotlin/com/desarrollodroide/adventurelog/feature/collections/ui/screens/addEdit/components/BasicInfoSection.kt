package com.desarrollodroide.adventurelog.feature.collections.ui.screens.addEdit.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsDescriptionSection
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsSectionCard
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsTextField
import com.desarrollodroide.adventurelog.feature.collections.ui.components.PublicSwitchRow
import com.desarrollodroide.adventurelog.feature.collections.ui.screens.addEdit.data.CollectionFormData
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun BasicInfoSection(
    formData: CollectionFormData,
    onFormDataChange: (CollectionFormData) -> Unit,
    onNavigateBack: (() -> Unit)? = null,
) {
    var expanded by remember { mutableStateOf(true) }
    val colors = MiuixTheme.colorScheme

    CollectionsSectionCard(
        title = "行程信息",
        icon = ChinaIcons.Folder,
        expanded = expanded,
        onExpandedChange = { expanded = it },
        leadingContent = onNavigateBack?.let { back ->
            {
                IconButton(
                    onClick = back,
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        imageVector = ChinaIcons.Back,
                        contentDescription = "返回",
                        tint = colors.onSurfaceVariantActions,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            CollectionsTextField(
                value = formData.name,
                onValueChange = { onFormDataChange(formData.copy(name = it)) },
                label = "行程名称",
                leadingIcon = ChinaIcons.Edit,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            )

            CollectionsDescriptionSection(
                description = formData.description,
                onDescriptionChange = { onFormDataChange(formData.copy(description = it)) },
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 14.dp,
                colors = CardDefaults.defaultColors(
                    color = colors.surfaceContainerHigh,
                    contentColor = colors.onSurfaceContainer,
                ),
                insideMargin = PaddingValues(0.dp),
            ) {
                PublicSwitchRow(
                    title = "公开行程",
                    checked = formData.isPublic,
                    onCheckedChange = { onFormDataChange(formData.copy(isPublic = it)) },
                )
            }

            CollectionsTextField(
                value = formData.link,
                onValueChange = { onFormDataChange(formData.copy(link = it)) },
                label = "链接",
                leadingIcon = ChinaIcons.Link,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Done,
                ),
            )
        }
    }
}
