package com.desarrollodroide.adventurelog.feature.collections.ui.screens.addEditNote

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.desarrollodroide.adventurelog.core.model.Note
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
import com.desarrollodroide.adventurelog.feature.collections.viewmodel.AddEditNoteViewModel
import com.desarrollodroide.adventurelog.feature.ui.components.ContentColumn
import com.desarrollodroide.adventurelog.feature.ui.components.FloatingBottomBarSnackbarHost
import com.desarrollodroide.adventurelog.feature.ui.components.HideShellChrome
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import org.koin.compose.viewmodel.koinViewModel
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun AddEditNoteScreen(
    collectionId: String,
    existingNote: Note?,
    onDone: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AddEditNoteViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var detailsOpen by remember { mutableStateOf(true) }

    LaunchedEffect(existingNote?.id) { viewModel.load(collectionId, existingNote?.id) }
    HideShellChrome()

    LaunchedEffect(state.saved) { if (state.saved) onDone() }
    LaunchedEffect(state.error) {
        state.error?.let {
            snackbarHostState.showSnackbar(localizeCollectionMessage(it))
            viewModel.clearError()
        }
    }

    CollectionsThemeHost {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            snackbarHost = { FloatingBottomBarSnackbarHost(
                state = snackbarHostState,
                bottomBarClearance = 16.dp,
            ) },
            containerColor = MiuixTheme.colorScheme.surface,
            contentWindowInsets = WindowInsets(0),
        ) {
            val leave = rememberCollectionsDiscardGuard(
                hasChanges = !state.isLoading && viewModel.hasChanges(state),
                thing = "笔记",
                isEditing = existingNote != null,
                onLeave = onCancel,
            )

            if (state.isLoading || state.loadError != null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    if (state.loadError == null) {
                        CollectionsLoadingBox(message = "正在加载笔记…")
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

            ContentColumn {
                Column(Modifier.fillMaxSize()) {
                    CollectionsFormTopBar(
                        title = if (existingNote == null) "新建笔记" else "编辑笔记",
                        onClose = leave,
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
                            title = "笔记",
                            icon = ChinaIcons.Notes,
                            expanded = detailsOpen,
                            onExpandedChange = { detailsOpen = it },
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                CollectionsTextField(
                                    value = state.name,
                                    onValueChange = viewModel::onNameChange,
                                    label = "标题",
                                    leadingIcon = ChinaIcons.Edit,
                                    modifier = Modifier.fillMaxWidth(),
                                )

                                CollectionsTextField(
                                    value = state.content,
                                    onValueChange = viewModel::onContentChange,
                                    label = "笔记",
                                    leadingIcon = ChinaIcons.Notes,
                                    singleLine = false,
                                    minLines = 6,
                                    modifier = Modifier.fillMaxWidth(),
                                )

                                CollectionsDateTimePickerField(
                                    label = "日期（可选）",
                                    value = state.date,
                                    onValueChange = viewModel::onDateChange,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 18.dp,
                            insideMargin = PaddingValues(0.dp),
                        ) {
                            PublicSwitchRow(
                                title = "公开笔记",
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
        }
    }
}
