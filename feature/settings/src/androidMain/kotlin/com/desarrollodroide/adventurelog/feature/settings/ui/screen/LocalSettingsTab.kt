package com.desarrollodroide.adventurelog.feature.settings.ui.screen

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.adventurelog.china.ui.components.AmapKeyConfigSheet
import com.adventurelog.china.ui.components.AmapKeyGuideCard
import com.adventurelog.china.ui.components.AmapKeyGuideDialog
import com.desarrollodroide.adventurelog.core.constants.ThemeMode
import com.desarrollodroide.adventurelog.core.data.LocalBackupManager
import com.desarrollodroide.adventurelog.feature.settings.domain.AndroidLocalBackupGateway
import com.desarrollodroide.adventurelog.feature.settings.domain.LocalBackupState
import com.desarrollodroide.adventurelog.feature.settings.platform.PlatformActionsProvider
import com.desarrollodroide.adventurelog.feature.settings.ui.components.AppearanceGroup
import com.desarrollodroide.adventurelog.feature.settings.ui.components.LocalBackupCard
import com.desarrollodroide.adventurelog.feature.settings.ui.components.RestoreConfirmDialog
import com.desarrollodroide.adventurelog.feature.settings.ui.components.RestoreRestartDialog
import com.desarrollodroide.adventurelog.feature.settings.ui.components.SettingsIconBadge
import com.desarrollodroide.adventurelog.feature.settings.ui.components.SettingsItemDivider
import com.desarrollodroide.adventurelog.feature.settings.ui.components.SettingsSection
import com.desarrollodroide.adventurelog.feature.settings.ui.components.defaultLocalBackupFileName
import com.desarrollodroide.adventurelog.feature.settings.ui.components.localizeSettingsMessage
import com.desarrollodroide.adventurelog.feature.settings.ui.components.restartApplication
import com.desarrollodroide.adventurelog.feature.settings.viewmodel.AmapKeyUiState
import com.desarrollodroide.adventurelog.feature.settings.viewmodel.LocalSettingsViewModel
import com.desarrollodroide.adventurelog.feature.ui.components.ContentColumn
import com.desarrollodroide.adventurelog.feature.ui.components.FloatingBottomBarSnackbarHost
import com.desarrollodroide.adventurelog.feature.ui.components.MaxContentWidth
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import org.koin.compose.getKoin
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.utils.overScrollVertical

@Composable
private fun rememberLocalSettingsViewModel(): LocalSettingsViewModel {
    val koin = getKoin()
    return viewModel(
        initializer = {
            koin.getOrNull<LocalSettingsViewModel>() ?: LocalSettingsViewModel(
                settingsRepository = koin.get(),
                amapConfigRepository = koin.getOrNull(),
                localBackupGateway = koin.getOrNull<LocalBackupManager>()?.let(::AndroidLocalBackupGateway),
            )
        },
    )
}

/**
 * 纯净本地单机设置页主入口（纯 Miuix 0.9.4）。
 *
 * 仅展示：高德 WebService Key 引导、整库 ZIP 备份与恢复、外观与主题、关于「旅迹」本地单机版。
 */
@Composable
fun LocalSettingsTab(
    modifier: Modifier = Modifier,
    viewModel: LocalSettingsViewModel = rememberLocalSettingsViewModel(),
) {
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val dynamicColors by viewModel.useDynamicColors.collectAsStateWithLifecycle()
    val hasAmapKey by viewModel.hasAmapKey.collectAsStateWithLifecycle()
    val amapKeyState by viewModel.amapKeyState.collectAsStateWithLifecycle()
    val localBackupState by viewModel.localBackupState.collectAsStateWithLifecycle()

    LocalSettingsContent(
        themeMode = themeMode,
        onThemeModeChanged = viewModel::setThemeMode,
        dynamicColors = dynamicColors,
        onDynamicColorsChanged = viewModel::setUseDynamicColors,
        hasAmapKey = hasAmapKey,
        amapKeyState = amapKeyState,
        onLoadAmapKey = viewModel::loadAmapKey,
        onTestAmapKey = viewModel::testAmapKey,
        onSaveAmapKey = viewModel::saveAmapKey,
        onClearAmapKey = viewModel::clearAmapKey,
        onResetAmapValidation = viewModel::resetAmapValidation,
        localBackupState = localBackupState,
        onExportLocalBackup = { uri -> viewModel.exportBackup(uri.toString()) },
        onImportLocalBackup = { uri -> viewModel.importBackup(uri.toString()) },
        messages = viewModel.messages,
        modifier = modifier,
    )
}

@Composable
fun LocalSettingsContent(
    themeMode: ThemeMode,
    onThemeModeChanged: (ThemeMode) -> Unit,
    dynamicColors: Boolean,
    onDynamicColorsChanged: (Boolean) -> Unit,
    hasAmapKey: Boolean,
    amapKeyState: AmapKeyUiState,
    onLoadAmapKey: () -> Unit,
    onTestAmapKey: (String) -> Unit,
    onSaveAmapKey: (String, () -> Unit) -> Unit,
    onClearAmapKey: (() -> Unit) -> Unit,
    onResetAmapValidation: () -> Unit,
    localBackupState: LocalBackupState,
    onExportLocalBackup: (Uri) -> Unit,
    onImportLocalBackup: (Uri) -> Unit,
    messages: Flow<String> = emptyFlow(),
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val platformActions by PlatformActionsProvider.platformActions.collectAsState()
    val appVersion = remember(context, platformActions) {
        platformActions?.getAppVersion()?.takeIf { it.isNotBlank() }
            ?: resolveInstalledAppVersion(context)
    }

    val scrollBehavior = MiuixScrollBehavior()
    val snackbarHostState = remember { SnackbarHostState() }

    var amapSheetOpen by remember { mutableStateOf(false) }
    var amapGuideOpen by remember { mutableStateOf(false) }
    var confirmRestore by remember { mutableStateOf(false) }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip"),
    ) { uri ->
        if (uri != null) onExportLocalBackup(uri)
    }
    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) onImportLocalBackup(uri)
    }

    LaunchedEffect(messages) {
        messages.collect { raw ->
            val localized = localizeSettingsMessage(raw)
            if (localized.isNotBlank()) snackbarHostState.showSnackbar(localized)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = {
            FloatingBottomBarSnackbarHost(
                state = snackbarHostState,
                bottomBarClearance = 0.dp,
            )
        },
        topBar = {
            TopAppBar(
                title = "设置",
                largeTitle = "设置",
                subtitle = "本地单机偏好、高德增强与整库备份",
                scrollBehavior = scrollBehavior,
                defaultWindowInsetsPadding = false,
            )
        },
    ) { innerPadding ->
        ContentColumn(maxWidth = MaxContentWidth) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(scrollBehavior.nestedScrollConnection)
                    .overScrollVertical(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = innerPadding.calculateTopPadding() + 8.dp,
                    bottom = innerPadding.calculateBottomPadding() + 36.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item(key = "amapGuide") {
                    AmapKeyGuideCard(
                        hasKey = hasAmapKey,
                        onConfigureClick = {
                            onLoadAmapKey()
                            onResetAmapValidation()
                            amapSheetOpen = true
                        },
                        onTutorialClick = { amapGuideOpen = true },
                    )
                }

                item(key = "localBackup") {
                    LocalBackupCard(
                        state = localBackupState,
                        onExportClick = {
                            exportBackupLauncher.launch(defaultLocalBackupFileName())
                        },
                        onRestoreClick = { confirmRestore = true },
                    )
                }

                item(key = "appearance") {
                    AppearanceGroup(
                        themeMode = themeMode,
                        onThemeModeChanged = onThemeModeChanged,
                        dynamicColors = dynamicColors,
                        onDynamicColorsChanged = onDynamicColorsChanged,
                    )
                }

                item(key = "aboutLocal") {
                    LocalAboutCard(appVersion = appVersion)
                }

                item(key = "footerSpacer") {
                    Spacer(Modifier.height(12.dp))
                }
            }
        }
    }

    AmapKeyConfigSheet(
        show = amapSheetOpen,
        hasKey = hasAmapKey,
        savedKey = amapKeyState.savedKey,
        isTesting = amapKeyState.isTesting,
        isSaving = amapKeyState.isSaving,
        validationMessage = amapKeyState.validationMessage,
        validationSuccess = amapKeyState.validationSuccess,
        onTestKey = onTestAmapKey,
        onSaveKey = { key -> onSaveAmapKey(key) { amapSheetOpen = false } },
        onClearKey = { onClearAmapKey { amapSheetOpen = false } },
        onDraftChanged = onResetAmapValidation,
        onDismissRequest = { amapSheetOpen = false },
    )

    AmapKeyGuideDialog(
        show = amapGuideOpen,
        onDismissRequest = { amapGuideOpen = false },
        onOpenConfig = {
            onLoadAmapKey()
            onResetAmapValidation()
            amapSheetOpen = true
        },
    )

    RestoreConfirmDialog(
        show = confirmRestore,
        onDismiss = { confirmRestore = false },
        onConfirm = {
            confirmRestore = false
            importBackupLauncher.launch(arrayOf("application/zip", "application/octet-stream"))
        },
    )

    RestoreRestartDialog(
        show = localBackupState is LocalBackupState.RestoreSuccessPendingRestart,
        onRestartClick = { restartApplication(context) },
    )
}

@Composable
private fun LocalAboutCard(appVersion: String) {
    SettingsSection(
        title = "关于「旅迹」本地单机版",
        caption = "所有旅行记录、足迹与照片均保存在本机，断网即可完整使用。",
    ) {
        BasicComponent(
            title = "应用版本",
            summary = "旅迹本地单机版 · v${appVersion.ifBlank { "1.0.0" }}",
            startAction = { SettingsIconBadge(icon = ChinaIcons.Info) },
        )
        SettingsItemDivider()
        BasicComponent(
            title = "纯离线运行说明",
            summary = "足迹空间匹配、行政区划目录、地点行程与整库 ZIP 备份均在断网环境下完整可用。",
            startAction = { SettingsIconBadge(icon = ChinaIcons.Lock) },
        )
    }
}

private fun resolveInstalledAppVersion(context: Context): String = runCatching {
    context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
}.getOrDefault("").ifBlank { "1.0.0" }
