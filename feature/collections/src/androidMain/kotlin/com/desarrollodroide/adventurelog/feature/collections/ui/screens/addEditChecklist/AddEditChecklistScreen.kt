package com.desarrollodroide.adventurelog.feature.collections.ui.screens.addEditChecklist

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adventurelog.china.ui.components.PackingTemplatePickerContent
import com.desarrollodroide.adventurelog.core.model.Checklist
import com.desarrollodroide.adventurelog.feature.collections.localizeCollectionMessage
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsDateTimePickerField
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsErrorCard
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsFormActionBar
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsFormTopBar
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsLoadingBox
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsSectionCard
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsTextField
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsThemeHost
import com.desarrollodroide.adventurelog.feature.collections.ui.components.PublicSwitchRow
import com.desarrollodroide.adventurelog.feature.collections.ui.components.rememberCollectionsDiscardGuard
import com.desarrollodroide.adventurelog.feature.collections.ui.components.toPackingTemplateUiModel
import com.desarrollodroide.adventurelog.feature.collections.viewmodel.AddEditChecklistViewModel
import com.desarrollodroide.adventurelog.feature.ui.components.ContentColumn
import com.desarrollodroide.adventurelog.feature.ui.components.FloatingBottomBarSnackbarHost
import com.desarrollodroide.adventurelog.feature.ui.components.HideShellChrome
import com.desarrollodroide.adventurelog.feature.ui.components.TopLevelBottomSheet
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import org.koin.compose.viewmodel.koinViewModel
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun AddEditChecklistScreen(
    collectionId: String,
    existingChecklist: Checklist?,
    onDone: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AddEditChecklistViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val templateSheet by viewModel.templateSheet.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var listOpen by remember { mutableStateOf(true) }

    LaunchedEffect(existingChecklist?.id) { viewModel.load(collectionId, existingChecklist?.id) }
    HideShellChrome()

    LaunchedEffect(state.saved) { if (state.saved) onDone() }
    LaunchedEffect(state.error) {
        state.error?.let {
            snackbarHostState.showSnackbar(localizeCollectionMessage(it))
            viewModel.clearError()
        }
    }

    CollectionsThemeHost {
        val colors = MiuixTheme.colorScheme
        Scaffold(
            modifier = modifier.fillMaxSize(),
            snackbarHost = { FloatingBottomBarSnackbarHost(
                state = snackbarHostState,
                bottomBarClearance = 16.dp,
            ) },
            containerColor = colors.surface,
            contentWindowInsets = WindowInsets(0),
        ) {
            val leave = rememberCollectionsDiscardGuard(
                hasChanges = !state.isLoading && viewModel.hasChanges(state),
                thing = "清单",
                isEditing = existingChecklist != null,
                onLeave = onCancel,
            )

            if (state.isLoading || state.loadError != null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    if (state.loadError == null) {
                        CollectionsLoadingBox(message = "正在加载清单…")
                    } else {
                        CollectionsErrorCard(
                            message = state.loadError!!,
                            onRetry = { viewModel.retryLoad(collectionId) },
                            onCancel = onCancel,
                        )
                    }
                }
                return@Scaffold
            }

            Box(modifier = Modifier.fillMaxSize()) {
                ContentColumn {
                    Column(Modifier.fillMaxSize()) {
                        CollectionsFormTopBar(
                            title = if (existingChecklist == null) "新建清单" else "编辑清单",
                            onClose = leave,
                            actions = {
                                if (state.lines.isNotEmpty()) {
                                    Text(
                                        text = "${state.doneCount} / ${state.lines.size}",
                                        style = MiuixTheme.textStyles.body1,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = FontFamily.Monospace,
                                        color = colors.primary,
                                        modifier = Modifier.padding(end = 12.dp),
                                    )
                                }
                            },
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CollectionsSectionCard(
                                inset = 0.dp,
                                title = "清单",
                                icon = ChinaIcons.Tasks,
                                expanded = listOpen,
                                onExpandedChange = { listOpen = it },
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    CollectionsTextField(
                                        value = state.name,
                                        onValueChange = viewModel::onNameChange,
                                        label = "标题",
                                        leadingIcon = ChinaIcons.Edit,
                                        modifier = Modifier.fillMaxWidth(),
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "清单条目",
                                            style = MiuixTheme.textStyles.footnote1,
                                            fontWeight = FontWeight.Medium,
                                            color = colors.onSurfaceVariantSummary,
                                        )
                                        TextButton(
                                            text = "从模板导入",
                                            onClick = viewModel::openTemplatePicker,
                                            minHeight = 36.dp,
                                        )
                                    }

                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        cornerRadius = 14.dp,
                                        colors = CardDefaults.defaultColors(
                                            color = colors.surfaceContainerHigh,
                                            contentColor = colors.onSurfaceContainer,
                                        ),
                                        insideMargin = PaddingValues(vertical = 4.dp),
                                    ) {
                                        Column {
                                            state.lines.forEachIndexed { index, line ->
                                                if (index > 0) {
                                                    HorizontalDivider(color = colors.dividerLine.copy(alpha = 0.4f))
                                                }
                                                ChecklistLineRow(
                                                    name = line.name,
                                                    checked = line.checked,
                                                    onToggle = { viewModel.toggleLine(index) },
                                                    onRemove = { viewModel.removeLine(index) },
                                                )
                                            }

                                            if (state.lines.isEmpty()) {
                                                Text(
                                                    text = "清单里还没有项目。",
                                                    style = MiuixTheme.textStyles.body2,
                                                    color = colors.onSurfaceVariantSummary,
                                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                                )
                                            }
                                        }
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        CollectionsTextField(
                                            value = state.draft,
                                            onValueChange = viewModel::onDraftChange,
                                            label = "添加项目",
                                            leadingIcon = ChinaIcons.Add,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        TextButton(
                                            text = "添加",
                                            onClick = viewModel::addLine,
                                            enabled = state.draft.isNotBlank(),
                                            minHeight = 46.dp,
                                            insideMargin = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                            colors = ButtonDefaults.textButtonColorsPrimary(),
                                        )
                                    }
                                }
                            }

                            CollectionsDateTimePickerField(
                                label = "日期（可选）",
                                value = state.date,
                                onValueChange = viewModel::onDateChange,
                                modifier = Modifier.fillMaxWidth(),
                            )

                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = 18.dp,
                                insideMargin = PaddingValues(0.dp),
                            ) {
                                PublicSwitchRow(
                                    title = "公开清单",
                                    checked = state.isPublic,
                                    onCheckedChange = viewModel::onPublicChange,
                                )
                            }
                        }

                        CollectionsFormActionBar(
                            onClick = { viewModel.save(collectionId) },
                            text = if (state.isSaving) "保存中…" else "保存",
                            enabled = state.canSave,
                            onCancel = leave,
                        )
                    }
                }

                TopLevelBottomSheet(
                    show = templateSheet.isVisible,
                    title = "选择行前清单模板",
                    onDismissRequest = viewModel::dismissTemplatePicker,
                ) {
                    when {
                        templateSheet.isLoading -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 36.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(size = 28.dp)
                            }
                        }
                        templateSheet.errorMessage != null && templateSheet.templates.isEmpty() -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(
                                    text = localizeCollectionMessage(templateSheet.errorMessage),
                                    style = MiuixTheme.textStyles.body2,
                                    color = colors.error,
                                )
                                TextButton(
                                    text = "重试",
                                    onClick = viewModel::loadPackingTemplates,
                                )
                            }
                        }
                        else -> {
                            PackingTemplatePickerContent(
                                templates = templateSheet.templates.map { it.toPackingTemplateUiModel() },
                                selectedIds = templateSheet.selectedTemplateIds,
                                onToggleTemplate = viewModel::togglePackingTemplate,
                                onConfirmAppend = viewModel::confirmAppendTemplates,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 清单单行条目（纯 Miuix 0.9.4 [Checkbox] + 整行无障碍切换语义）。
 */
@Composable
internal fun ChecklistLineRow(
    name: String,
    checked: Boolean,
    onToggle: () -> Unit,
    onRemove: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = { onToggle() })
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(
            state = if (checked) ToggleableState.On else ToggleableState.Off,
            onClick = null,
            modifier = Modifier.padding(8.dp),
        )
        Text(
            text = name,
            style = MiuixTheme.textStyles.body1,
            textDecoration = if (checked) TextDecoration.LineThrough else TextDecoration.None,
            color = if (checked) colors.onSurfaceVariantSummary else colors.onSurfaceContainer,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 4.dp),
        )
        IconButton(onClick = onRemove) {
            Icon(
                imageVector = ChinaIcons.Close,
                contentDescription = "移除$name",
                modifier = Modifier.size(18.dp),
                tint = colors.onSurfaceVariantActions,
            )
        }
    }
}
