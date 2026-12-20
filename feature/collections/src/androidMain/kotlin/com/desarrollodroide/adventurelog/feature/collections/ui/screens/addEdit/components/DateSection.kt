package com.desarrollodroide.adventurelog.feature.collections.ui.screens.addEdit.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsDateTimePickerField
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsSectionCard
import com.desarrollodroide.adventurelog.feature.collections.ui.screens.addEdit.data.CollectionFormData
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons

@Composable
fun DateSection(
    formData: CollectionFormData,
    onFormDataChange: (CollectionFormData) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    CollectionsSectionCard(
        title = "日期信息",
        icon = ChinaIcons.Calendar,
        expanded = expanded,
        onExpandedChange = { expanded = it },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            CollectionsDateTimePickerField(
                label = "开始日期",
                value = formData.startDate,
                latest = formData.endDate.takeIf { it.isNotBlank() },
                onValueChange = { picked ->
                    onFormDataChange(
                        formData.copy(
                            startDate = picked,
                            endDate = if (picked.isNotEmpty() && formData.endDate.isEmpty()) picked else formData.endDate,
                        ),
                    )
                },
            )

            CollectionsDateTimePickerField(
                label = "结束日期",
                value = formData.endDate,
                earliest = formData.startDate.takeIf { it.isNotBlank() },
                onValueChange = { picked ->
                    onFormDataChange(formData.copy(endDate = picked))
                },
            )
        }
    }
}
