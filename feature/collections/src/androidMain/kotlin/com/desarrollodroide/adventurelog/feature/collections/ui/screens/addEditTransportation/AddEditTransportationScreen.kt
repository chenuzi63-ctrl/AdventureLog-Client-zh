package com.desarrollodroide.adventurelog.feature.collections.ui.screens.addEditTransportation

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import com.desarrollodroide.adventurelog.feature.collections.viewmodel.PendingTransportationFile
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.coroutines.launch
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.desarrollodroide.adventurelog.core.model.ChinaTransportModeOption
import com.desarrollodroide.adventurelog.core.model.ChinaTripExtData
import com.desarrollodroide.adventurelog.core.model.GeocodeSearchResult
import com.desarrollodroide.adventurelog.core.model.Transportation
import com.desarrollodroide.adventurelog.feature.collections.localizeCollectionMessage
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsFormActionBar
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsFormTopBar
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsImagesSection
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsLoadingBox
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsThemeHost
import com.desarrollodroide.adventurelog.feature.collections.ui.components.rememberCollectionsDiscardGuard
import com.desarrollodroide.adventurelog.feature.collections.ui.screens.addEditTransportation.components.BasicInfoTransportationSection
import com.desarrollodroide.adventurelog.feature.collections.ui.screens.addEditTransportation.components.DateTransportationSection
import com.desarrollodroide.adventurelog.feature.collections.ui.screens.addEditTransportation.components.LocationTransportationSection
import com.desarrollodroide.adventurelog.feature.collections.ui.screens.addEditTransportation.data.TransportationFormData
import com.desarrollodroide.adventurelog.feature.collections.viewmodel.AddEditTransportationViewModel
import com.desarrollodroide.adventurelog.feature.ui.components.ContentColumn
import com.desarrollodroide.adventurelog.feature.ui.components.FloatingBottomBarSnackbarHost
import com.desarrollodroide.adventurelog.feature.ui.components.HideShellChrome
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun AddEditTransportationScreen(
    transportationId: String?,
    transportation: Transportation?,
    collectionId: String? = null,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel = koinViewModel<AddEditTransportationViewModel> {
        parametersOf(transportationId, transportation, collectionId)
    }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) {
            onNavigateBack()
            viewModel.clearSavedState()
        }
    }

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let { message ->
            snackbarHostState.showSnackbar(localizeCollectionMessage(message))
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
            AddEditTransportationContent(
                files = uiState.files,
                onFilesChange = viewModel::changeFiles,
                isEditMode = transportationId != null,
                existingTransportation = uiState.existingTransportation,
                existingChinaExt = uiState.existingChinaExt,
                chinaExtLoaded = uiState.chinaExtLoaded,
                transportationTypes = uiState.transportationTypes,
                isLoading = uiState.isLoading,
                onNavigateBack = onNavigateBack,
                onSave = { formData -> viewModel.saveTransportation(formData) },
                locationSearchResults = uiState.locationSearchResults,
                isSearchingLocation = uiState.isSearchingLocation,
                onSearchLocation = { query -> viewModel.searchLocations(query) },
                onClearLocationSearch = { viewModel.clearLocationSearch() },
                collectionStart = uiState.collectionStart,
                collectionEnd = uiState.collectionEnd,
            )
        }
    }
}

@Composable
fun AddEditTransportationContent(
    files: List<PendingTransportationFile> = emptyList(),
    onFilesChange: (List<PendingTransportationFile>) -> Unit = {},
    isEditMode: Boolean = false,
    existingTransportation: Transportation? = null,
    existingChinaExt: ChinaTripExtData.Transportation? = null,
    chinaExtLoaded: Boolean = true,
    transportationTypes: List<String>,
    isLoading: Boolean = false,
    onNavigateBack: () -> Unit,
    onSave: (TransportationFormData) -> Unit,
    locationSearchResults: List<GeocodeSearchResult> = emptyList(),
    isSearchingLocation: Boolean = false,
    onSearchLocation: (String) -> Unit = {},
    onClearLocationSearch: () -> Unit = {},
    collectionStart: String? = null,
    collectionEnd: String? = null,
    modifier: Modifier = Modifier,
) {
    val initialFormData = remember(existingTransportation, chinaExtLoaded) {
        if (existingTransportation != null) {
            TransportationFormData.fromTransportation(existingTransportation, existingChinaExt)
        } else {
            TransportationFormData().withChinaMode(ChinaTransportModeOption.HIGH_SPEED_RAIL)
        }
    }
    var formData by remember(initialFormData) { mutableStateOf(initialFormData) }
    val resolver = LocalContext.current.applicationContext.contentResolver
    val scope = rememberCoroutineScope()
    val currentFiles by rememberUpdatedState(files)
    var readingNames by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        scope.launch {
            readingNames = true
            try {
                val selected = withContext(Dispatchers.IO) {
                    uris.filter { it.scheme == "content" }.map { resolver.pendingFile(it) }
                }
                onFilesChange(currentFiles + selected)
            } finally {
                readingNames = false
            }
        }
    }
    HideShellChrome()

    CollectionsThemeHost {
        val leave = rememberCollectionsDiscardGuard(
            hasChanges = formData != initialFormData || files.isNotEmpty(),
            thing = "交通",
            isEditing = isEditMode,
            onLeave = onNavigateBack,
        )

        if (isEditMode && (existingTransportation == null || !chinaExtLoaded)) {
            Box(
                modifier = modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                CollectionsLoadingBox(message = "正在加载交通信息…")
            }
            return@CollectionsThemeHost
        }

        ContentColumn(modifier) {
            Column(Modifier.fillMaxSize()) {
                CollectionsFormTopBar(
                    title = if (isEditMode) "编辑交通" else "新建交通",
                    onClose = leave,
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(top = 6.dp),
                ) {
                    BasicInfoTransportationSection(
                        formData = formData,
                        transportationTypes = transportationTypes,
                        onFormDataChange = { formData = it },
                    )

                    DateTransportationSection(
                        formData = formData,
                        onFormDataChange = { formData = it },
                        collectionStart = collectionStart,
                        collectionEnd = collectionEnd,
                    )

                    LocationTransportationSection(
                        formData = formData,
                        onFormDataChange = { formData = it },
                        locationSearchResults = locationSearchResults,
                        isSearchingLocation = isSearchingLocation,
                        onSearchLocation = onSearchLocation,
                        onClearLocationSearch = onClearLocationSearch,
                    )

                    CollectionsImagesSection(
                        images = formData.images,
                        onImagesChange = { updatedImages ->
                            formData = formData.copy(images = updatedImages)
                        },
                    )

                    Column(Modifier.padding(horizontal = 16.dp)) {
                        TextButton(
                            text = "添加交通附件（每个最多 10 MiB）",
                            enabled = !isLoading && !readingNames,
                            onClick = { picker.launch(arrayOf("*/*")) },
                        )
                        files.forEach { file ->
                            Text(text = file.name, style = MiuixTheme.textStyles.body2)
                            TextButton(
                                text = "移除待上传附件",
                                enabled = !isLoading && !readingNames,
                                onClick = { onFilesChange(files - file) },
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                }

                CollectionsFormActionBar(
                    onClick = { onSave(formData) },
                    text = when {
                        isLoading -> "保存中…"
                        isEditMode -> "更新交通"
                        else -> "创建交通"
                    },
                    enabled = !isLoading && !readingNames,
                    onCancel = leave,
                )
            }
        }
    }
}

private const val MAX_ATTACHMENT_BYTES = 10 * 1024 * 1024

private fun ContentResolver.pendingFile(uri: Uri): PendingTransportationFile {
    val name = runCatching {
        query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) it.getString(0) else null
        }
    }.getOrNull()?.takeIf { it.isNotBlank() } ?: "attachment"
    return PendingTransportationFile(uri.toString(), name) {
        withContext(Dispatchers.IO) {
            checkNotNull(openInputStream(uri)).use { input ->
                val output = ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    require(output.size() + count <= MAX_ATTACHMENT_BYTES)
                    output.write(buffer, 0, count)
                }
                output.toByteArray()
            }
        }
    }
}
