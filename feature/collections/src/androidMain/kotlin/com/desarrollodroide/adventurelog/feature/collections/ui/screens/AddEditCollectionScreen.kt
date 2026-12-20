package com.desarrollodroide.adventurelog.feature.collections.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsFormActionBar
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsFormTopBar
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsThemeHost
import com.desarrollodroide.adventurelog.feature.collections.ui.components.rememberCollectionsDiscardGuard
import com.desarrollodroide.adventurelog.feature.collections.ui.screens.addEdit.components.BasicInfoSection
import com.desarrollodroide.adventurelog.feature.collections.ui.screens.addEdit.components.DateSection
import com.desarrollodroide.adventurelog.feature.collections.ui.screens.addEdit.data.CollectionFormData
import com.desarrollodroide.adventurelog.feature.ui.components.ContentColumn
import com.desarrollodroide.adventurelog.feature.ui.components.HideShellChrome
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun AddEditCollectionScreen(
    onNavigateBack: () -> Unit,
    onSave: (CollectionFormData) -> Unit,
    modifier: Modifier = Modifier,
    initialData: CollectionFormData? = null,
    isSaving: Boolean = false,
) {
    val initialFormData = remember { initialData ?: CollectionFormData() }
    var formData by remember { mutableStateOf(initialFormData) }
    HideShellChrome()

    CollectionsThemeHost {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            containerColor = MiuixTheme.colorScheme.surface,
            contentWindowInsets = WindowInsets(0),
        ) {
            val leave = rememberCollectionsDiscardGuard(
                hasChanges = formData != initialFormData,
                thing = "行程",
                isEditing = initialData != null,
                onLeave = onNavigateBack,
            )

            ContentColumn {
                Column(Modifier.fillMaxSize()) {
                    CollectionsFormTopBar(
                        title = if (initialData != null) "编辑行程" else "新建行程",
                        onClose = leave,
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(top = 6.dp),
                    ) {
                        BasicInfoSection(
                            formData = formData,
                            onFormDataChange = { formData = it },
                        )

                        DateSection(
                            formData = formData,
                            onFormDataChange = { formData = it },
                        )

                        Spacer(modifier = Modifier.height(24.dp))
                    }

                    CollectionsFormActionBar(
                        onClick = { onSave(formData) },
                        text = when {
                            isSaving -> "保存中…"
                            initialData != null -> "更新行程"
                            else -> "创建行程"
                        },
                        enabled = formData.name.isNotBlank() && !isSaving,
                        onCancel = leave,
                    )
                }
            }
        }
    }
}
