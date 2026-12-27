package com.desarrollodroide.adventurelog.feature.settings.ui.screen

import android.net.Uri
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.desarrollodroide.adventurelog.core.constants.ADVENTURELOG_CLIENT_GITHUB_URL
import com.desarrollodroide.adventurelog.core.constants.ADVENTURELOG_GITHUB_URL
import com.desarrollodroide.adventurelog.core.constants.ThemeMode
import com.desarrollodroide.adventurelog.core.model.UserDetails
import com.desarrollodroide.adventurelog.feature.settings.domain.LocalBackupState
import com.desarrollodroide.adventurelog.feature.settings.platform.FEEDBACK_ADDRESS
import com.desarrollodroide.adventurelog.feature.settings.platform.PlatformActionsProvider
import com.desarrollodroide.adventurelog.feature.settings.ui.components.AboutSection
import com.desarrollodroide.adventurelog.feature.settings.ui.components.AppearanceGroup
import com.desarrollodroide.adventurelog.feature.settings.ui.components.EditProfileDialog
import com.desarrollodroide.adventurelog.feature.settings.ui.components.LocalBackupCard
import com.desarrollodroide.adventurelog.feature.settings.ui.components.PreferencesGroup
import com.desarrollodroide.adventurelog.feature.settings.ui.components.PrivacyPolicyScreen
import com.desarrollodroide.adventurelog.feature.settings.ui.components.RestoreConfirmDialog
import com.desarrollodroide.adventurelog.feature.settings.ui.components.RestoreRestartDialog
import com.desarrollodroide.adventurelog.feature.settings.ui.components.SettingsAccountCard
import com.desarrollodroide.adventurelog.feature.settings.ui.components.SettingsIconBadge
import com.desarrollodroide.adventurelog.feature.settings.ui.components.SignInGroup
import com.desarrollodroide.adventurelog.feature.settings.ui.components.StorageSection
import com.desarrollodroide.adventurelog.feature.settings.ui.components.TermsOfUseScreen
import com.desarrollodroide.adventurelog.feature.settings.ui.components.VisitedRegionsCard
import com.desarrollodroide.adventurelog.feature.settings.ui.components.defaultLocalBackupFileName
import com.desarrollodroide.adventurelog.feature.settings.ui.components.exportBackup
import com.desarrollodroide.adventurelog.feature.settings.ui.components.importBackup
import com.desarrollodroide.adventurelog.feature.settings.ui.components.localizeSettingsMessage
import com.desarrollodroide.adventurelog.feature.settings.ui.components.restartApplication
import com.adventurelog.china.ui.components.AmapKeyConfigSheet
import com.adventurelog.china.ui.components.AmapKeyGuideCard
import com.adventurelog.china.ui.components.AmapKeyGuideDialog
import com.desarrollodroide.adventurelog.feature.settings.viewmodel.AmapKeyUiState
import com.desarrollodroide.adventurelog.feature.settings.viewmodel.EmailsSectionState
import com.desarrollodroide.adventurelog.feature.settings.viewmodel.ProfileForm
import com.desarrollodroide.adventurelog.feature.settings.viewmodel.ProfileSectionState
import com.desarrollodroide.adventurelog.feature.settings.viewmodel.SettingsViewModel
import com.desarrollodroide.adventurelog.feature.settings.viewmodel.StorageSectionState
import com.desarrollodroide.adventurelog.feature.ui.components.ContentColumn
import com.desarrollodroide.adventurelog.feature.ui.components.HideShellChrome
import com.desarrollodroide.adventurelog.feature.ui.components.LocalShellActionHost
import com.desarrollodroide.adventurelog.feature.ui.components.LocalShellRailActionHost
import com.desarrollodroide.adventurelog.feature.ui.components.MaxContentWidth
import com.desarrollodroide.adventurelog.feature.ui.components.MaxDashboardWidth
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import com.desarrollodroide.adventurelog.feature.ui.theme.ChinaMiuixDefaultKeyColor
import com.desarrollodroide.adventurelog.feature.ui.theme.ChinaMiuixTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel
import top.yukonga.miuix.kmp.basic.BasicComponentDefaults
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import com.desarrollodroide.adventurelog.feature.ui.components.FloatingBottomBarSnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TopAppBar
import com.desarrollodroide.adventurelog.feature.ui.components.TopLevelDialog
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical

@Composable
fun SettingsScreen(
    onLogout: () -> Unit,
) {
    val viewModel = koinViewModel<SettingsViewModel>()
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val emails by viewModel.emails.collectAsStateWithLifecycle()
    val storage by viewModel.storage.collectAsStateWithLifecycle()
    val user by viewModel.user.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val dynamicColors by viewModel.useDynamicColors.collectAsStateWithLifecycle()
    val regionsRefreshing by viewModel.regionsRefreshing.collectAsStateWithLifecycle()
    val regionsMessage by viewModel.regionsMessage.collectAsStateWithLifecycle()
    val backupInProgress by viewModel.backupInProgress.collectAsStateWithLifecycle()
    val localBackupState by viewModel.localBackupState.collectAsStateWithLifecycle()
    val isChangingPassword by viewModel.isChangingPassword.collectAsStateWithLifecycle()
    val hasAmapKey by viewModel.hasAmapKey.collectAsStateWithLifecycle()
    val amapKeyState by viewModel.amapKeyState.collectAsStateWithLifecycle()

    SettingsContent(
        themeMode = themeMode,
        onThemeModeChanged = viewModel::setThemeMode,
        dynamicColors = dynamicColors,
        onDynamicColorsChanged = viewModel::setUseDynamicColors,
        serverUrl = viewModel.getServerUrl(),
        user = user,
        profile = profile,
        onChangeProfile = viewModel::updateProfile,
        onSaveIdentity = viewModel::saveIdentity,
        isChangingPassword = isChangingPassword,
        onChangePassword = viewModel::changePassword,
        emails = emails,
        onAddEmail = viewModel::addEmail,
        onVerifyEmail = viewModel::verifyEmail,
        onSetPrimaryEmail = viewModel::setPrimaryEmail,
        onRemoveEmail = viewModel::removeEmail,
        onReloadEmails = viewModel::loadEmails,
        storage = storage,
        onReloadStorage = viewModel::loadStorage,
        regionsRefreshing = regionsRefreshing,
        onRefreshRegions = viewModel::refreshVisitedRegions,
        backupInProgress = backupInProgress,
        onDownloadBackup = viewModel::downloadBackup,
        localBackupState = localBackupState,
        onExportLocalBackup = viewModel::exportBackup,
        onImportLocalBackup = viewModel::importBackup,
        regionsMessage = regionsMessage,
        onRegionsMessageShown = viewModel::clearRegionsMessage,
        onLogout = onLogout,
        messages = viewModel.messages,
        hasAmapKey = hasAmapKey,
        amapKeyState = amapKeyState,
        onLoadAmapKey = viewModel::loadAmapKey,
        onTestAmapKey = viewModel::testAmapKey,
        onSaveAmapKey = viewModel::saveAmapKey,
        onClearAmapKey = viewModel::clearAmapKey,
        onResetAmapValidation = viewModel::resetAmapValidation,
    )
}

@Composable
fun SettingsContent(
    themeMode: ThemeMode,
    onThemeModeChanged: (ThemeMode) -> Unit,
    dynamicColors: Boolean,
    onDynamicColorsChanged: (Boolean) -> Unit,
    serverUrl: String,
    user: UserDetails?,
    profile: ProfileSectionState,
    onChangeProfile: ((ProfileForm) -> ProfileForm) -> Unit,
    onSaveIdentity: (username: String, firstName: String, lastName: String, onResult: (String?) -> Unit) -> Unit,
    isChangingPassword: Boolean,
    onChangePassword: (String, String, () -> Unit) -> Unit,
    emails: EmailsSectionState,
    onAddEmail: (String) -> Unit,
    onVerifyEmail: (String) -> Unit,
    onSetPrimaryEmail: (String) -> Unit,
    onRemoveEmail: (String) -> Unit,
    onReloadEmails: () -> Unit,
    storage: StorageSectionState,
    onReloadStorage: () -> Unit,
    regionsRefreshing: Boolean = false,
    onRefreshRegions: () -> Unit = {},
    backupInProgress: Boolean = false,
    onDownloadBackup: () -> Unit = {},
    localBackupState: LocalBackupState = LocalBackupState.Idle,
    onExportLocalBackup: (Uri) -> Unit = {},
    onImportLocalBackup: (Uri) -> Unit = {},
    regionsMessage: String? = null,
    onRegionsMessageShown: () -> Unit = {},
    onLogout: () -> Unit,
    messages: Flow<String>,
    hasAmapKey: Boolean = false,
    amapKeyState: AmapKeyUiState = AmapKeyUiState(),
    onLoadAmapKey: () -> Unit = {},
    onTestAmapKey: (String) -> Unit = {},
    onSaveAmapKey: (String, () -> Unit) -> Unit = { _, _ -> },
    onClearAmapKey: (() -> Unit) -> Unit = {},
    onResetAmapValidation: () -> Unit = {},
) {
    val onPhoneInShell = LocalShellActionHost.current != null
    val onWideInShell = LocalShellRailActionHost.current != null
    if (onPhoneInShell) {
        HideShellChrome()
    }
    val backDispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher

    val context = LocalContext.current
    val platformActions by PlatformActionsProvider.platformActions.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var editProfileOpen by remember { mutableStateOf(false) }
    var editProfileError by remember { mutableStateOf<String?>(null) }
    var legalPage by remember { mutableStateOf<LegalPage?>(null) }
    var confirmLogout by remember { mutableStateOf(false) }
    var confirmRestore by remember { mutableStateOf(false) }
    var amapSheetOpen by remember { mutableStateOf(false) }
    var amapGuideOpen by remember { mutableStateOf(false) }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip"),
    ) { uri ->
        if (uri != null) {
            onExportLocalBackup(uri)
        }
    }
    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            onImportLocalBackup(uri)
        }
    }

    LaunchedEffect(messages) {
        messages.collect { raw ->
            val localized = localizeSettingsMessage(raw)
            if (localized.isNotBlank()) snackbarHostState.showSnackbar(localized)
        }
    }

    LaunchedEffect(regionsMessage) {
        regionsMessage?.let { raw ->
            val localized = localizeSettingsMessage(raw)
            if (localized.isNotBlank()) snackbarHostState.showSnackbar(localized)
            onRegionsMessageShown()
        }
    }

    val primaryEmail = emails.addresses.firstOrNull { it.primary }?.email
        ?: emails.addresses.firstOrNull()?.email
        ?: user?.email

    ChinaMiuixTheme(
        themeMode = themeMode,
        useDynamicColors = dynamicColors,
        keyColor = if (dynamicColors) null else ChinaMiuixDefaultKeyColor,
    ) {
        val scrollBehavior = MiuixScrollBehavior()
        val showMiuixTopBar = !onWideInShell

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            snackbarHost = {
                FloatingBottomBarSnackbarHost(
                    state = snackbarHostState,
                    bottomBarClearance = 0.dp,
                )
            },
            topBar = {
                if (showMiuixTopBar) {
                    TopAppBar(
                        title = "设置",
                        largeTitle = "设置",
                        subtitle = "管理账号、界面外观与数据同步",
                        scrollBehavior = scrollBehavior,
                        defaultWindowInsetsPadding = false,
                        navigationIcon = {
                            if (onPhoneInShell && backDispatcher != null) {
                                IconButton(onClick = { backDispatcher.onBackPressed() }) {
                                    Icon(
                                        imageVector = ChinaIcons.Back,
                                        contentDescription = "返回",
                                        tint = MiuixTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        },
                    )
                }
            },
        ) { innerPadding ->
            val amapGuide: @Composable () -> Unit = {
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
            val account: @Composable () -> Unit = {
                SettingsAccountCard(
                    user = user,
                    primaryEmail = primaryEmail,
                    serverUrl = serverUrl,
                    onClick = { editProfileOpen = true },
                )
            }
            val preferences: @Composable () -> Unit = {
                PreferencesGroup(state = profile, onChange = onChangeProfile)
            }
            val appearance: @Composable () -> Unit = {
                AppearanceGroup(
                    themeMode = themeMode,
                    onThemeModeChanged = onThemeModeChanged,
                    dynamicColors = dynamicColors,
                    onDynamicColorsChanged = onDynamicColorsChanged,
                )
            }
            val signIn: @Composable () -> Unit = {
                SignInGroup(
                    hasPassword = user?.hasPassword ?: true,
                    isChangingPassword = isChangingPassword,
                    onChangePassword = onChangePassword,
                    emails = emails,
                    onAddEmail = onAddEmail,
                    onVerifyEmail = onVerifyEmail,
                    onSetPrimaryEmail = onSetPrimaryEmail,
                    onRemoveEmail = onRemoveEmail,
                    onRetryEmails = onReloadEmails,
                )
            }
            val localBackup: @Composable () -> Unit = {
                LocalBackupCard(
                    state = localBackupState,
                    onExportClick = {
                        exportBackupLauncher.launch(defaultLocalBackupFileName())
                    },
                    onRestoreClick = {
                        confirmRestore = true
                    },
                )
            }
            val yourData: @Composable () -> Unit = {
                VisitedRegionsCard(
                    isRefreshing = regionsRefreshing,
                    onRefresh = onRefreshRegions,
                    isBackingUp = backupInProgress,
                    onDownloadBackup = onDownloadBackup,
                )
            }
            val storageBlock: @Composable () -> Unit = {
                StorageSection(state = storage, onRetry = onReloadStorage)
            }
            val about: @Composable () -> Unit = {
                AboutSection(
                    user = user,
                    serverUrl = serverUrl,
                    appVersion = platformActions?.getAppVersion() ?: "",
                    onNavigateToServerGuide = {
                        platformActions?.openUrlInBrowser(ADVENTURELOG_GITHUB_URL)
                    },
                    onNavigateToSourceCode = {
                        platformActions?.openUrlInBrowser(ADVENTURELOG_CLIENT_GITHUB_URL)
                    },
                    onSendFeedbackEmail = {
                        if (platformActions?.sendFeedbackEmail() == false) {
                            scope.launch {
                                snackbarHostState.showSnackbar("未找到邮件应用，请发邮件至 $FEEDBACK_ADDRESS")
                            }
                        }
                    },
                    onNavigateToTermsOfUse = { legalPage = LegalPage.TERMS },
                    onNavigateToPrivacyPolicy = { legalPage = LegalPage.PRIVACY },
                )
            }
            val signOut: @Composable () -> Unit = {
                SignOutCard(
                    holdDownState = confirmLogout,
                    onClick = { confirmLogout = true },
                )
            }

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val twoColumns = maxWidth >= 840.dp
                ContentColumn(maxWidth = if (twoColumns) MaxDashboardWidth else MaxContentWidth) {
                    if (twoColumns) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .then(
                                    if (showMiuixTopBar) {
                                        Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
                                    } else {
                                        Modifier
                                    },
                                )
                                .overScrollVertical()
                                .verticalScroll(rememberScrollState())
                                .padding(innerPadding)
                                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 48.dp),
                            verticalArrangement = Arrangement.spacedBy(18.dp),
                        ) {
                            amapGuide()
                            account()
                            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(18.dp),
                                ) {
                                    appearance()
                                    preferences()
                                    signIn()
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(18.dp),
                                ) {
                                    yourData()
                                    localBackup()
                                    storageBlock()
                                    about()
                                    signOut()
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .then(
                                    if (showMiuixTopBar) {
                                        Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
                                    } else {
                                        Modifier
                                    },
                                )
                                .overScrollVertical(),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = innerPadding.calculateTopPadding() + 8.dp,
                                bottom = innerPadding.calculateBottomPadding() + 36.dp,
                            ),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            item(key = "amapGuide") { amapGuide() }
                            item(key = "account") { account() }
                            item(key = "appearance") { appearance() }
                            item(key = "preferences") { preferences() }
                            item(key = "signIn") { signIn() }
                            item(key = "yourData") { yourData() }
                            item(key = "localBackup") { localBackup() }
                            item(key = "storage") { storageBlock() }
                            item(key = "about") { about() }
                            item(key = "signOut") { signOut() }
                            item(key = "footerSpacer") { Spacer(Modifier.height(12.dp)) }
                        }
                    }
                }
            }
        }

        EditProfileDialog(
            show = editProfileOpen,
            initial = profile.form,
            isSaving = profile.isSaving,
            error = editProfileError,
            onDismiss = {
                editProfileOpen = false
                editProfileError = null
            },
            onConfirm = { username, firstName, lastName ->
                editProfileError = null
                onSaveIdentity(username, firstName, lastName) { refusal ->
                    if (refusal == null) {
                        editProfileOpen = false
                    } else {
                        editProfileError = refusal
                    }
                }
            },
        )

        AmapKeyConfigSheet(
            show = amapSheetOpen,
            hasKey = hasAmapKey,
            savedKey = amapKeyState.savedKey,
            isTesting = amapKeyState.isTesting,
            isSaving = amapKeyState.isSaving,
            validationMessage = amapKeyState.validationMessage,
            validationSuccess = amapKeyState.validationSuccess,
            onTestKey = onTestAmapKey,
            onSaveKey = { key ->
                onSaveAmapKey(key) { amapSheetOpen = false }
            },
            onClearKey = {
                onClearAmapKey { amapSheetOpen = false }
            },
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

        TopLevelDialog(
            show = confirmLogout,
            title = "确定退出登录吗？",
            summary = "退出后将清除本机登录会话，重新登录时需要再次验证密码。",
            onDismissRequest = { confirmLogout = false },
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TextButton(
                    text = "取消",
                    onClick = { confirmLogout = false },
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    text = "退出登录",
                    onClick = {
                        confirmLogout = false
                        onLogout()
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColorsPrimary(
                        color = MiuixTheme.colorScheme.error,
                        textColor = MiuixTheme.colorScheme.onError,
                    ),
                )
            }
        }

        legalPage?.let { page ->
            val lightPage = MiuixTheme.colorScheme.surface.luminance() > 0.5f
            Dialog(
                onDismissRequest = { legalPage = null },
                properties = DialogProperties(
                    usePlatformDefaultWidth = false,
                    decorFitsSystemWindows = false,
                ),
            ) {
                val view = LocalView.current
                SideEffect {
                    (view.parent as? DialogWindowProvider)?.window?.let { window ->
                        WindowCompat.getInsetsController(window, view).apply {
                            isAppearanceLightStatusBars = lightPage
                            isAppearanceLightNavigationBars = lightPage
                        }
                    }
                }
                when (page) {
                    LegalPage.TERMS -> TermsOfUseScreen(
                        onBack = { legalPage = null },
                        themeMode = themeMode,
                        useDynamicColors = dynamicColors,
                    )
                    LegalPage.PRIVACY -> PrivacyPolicyScreen(
                        onBack = { legalPage = null },
                        themeMode = themeMode,
                        useDynamicColors = dynamicColors,
                    )
                }
            }
        }
    }
}

/**
 * 底部独立退出登录卡片（基于 Miuix `Card` + `ArrowPreference`）。
 */
@Composable
private fun SignOutCard(
    holdDownState: Boolean,
    onClick: () -> Unit,
) {
    val errorColor = MiuixTheme.colorScheme.error
    Card(modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
        ArrowPreference(
            title = "退出登录",
            titleColor = BasicComponentDefaults.titleColor(color = errorColor),
            summary = "清除当前设备登录凭证",
            startAction = {
                SettingsIconBadge(
                    icon = ChinaIcons.Logout,
                    tint = errorColor,
                    containerColor = errorColor.copy(alpha = 0.14f),
                )
            },
            holdDownState = holdDownState,
            onClick = onClick,
        )
    }
}

private enum class LegalPage { TERMS, PRIVACY }

@org.jetbrains.compose.ui.tooling.preview.Preview
@Composable
private fun SettingsScreenLightPreview() {
    SettingsPreviewContent(ThemeMode.LIGHT, dynamicColors = false)
}

@org.jetbrains.compose.ui.tooling.preview.Preview
@Composable
private fun SettingsScreenDarkPreview() {
    SettingsPreviewContent(ThemeMode.DARK, dynamicColors = false)
}

@Composable
private fun SettingsPreviewContent(mode: ThemeMode, dynamicColors: Boolean) {
    SettingsContent(
        themeMode = mode,
        onThemeModeChanged = {},
        dynamicColors = dynamicColors,
        onDynamicColorsChanged = {},
        serverUrl = "https://example-server.com",
        user = null,
        profile = ProfileSectionState(),
        onChangeProfile = {},
        onSaveIdentity = { _, _, _, _ -> },
        isChangingPassword = false,
        onChangePassword = { _, _, _ -> },
        emails = EmailsSectionState(isLoading = false),
        onAddEmail = {},
        onVerifyEmail = {},
        onSetPrimaryEmail = {},
        onRemoveEmail = {},
        onReloadEmails = {},
        storage = StorageSectionState(isLoading = false),
        onReloadStorage = {},
        onLogout = {},
        messages = emptyFlow(),
    )
}
