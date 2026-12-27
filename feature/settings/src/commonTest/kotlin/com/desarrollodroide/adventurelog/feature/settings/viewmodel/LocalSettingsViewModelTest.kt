package com.desarrollodroide.adventurelog.feature.settings.viewmodel

import com.desarrollodroide.adventurelog.core.constants.ThemeMode
import com.desarrollodroide.adventurelog.core.data.local.AmapKeyValidationResult
import com.desarrollodroide.adventurelog.core.domain.repository.SettingsRepository
import com.desarrollodroide.adventurelog.feature.settings.domain.LocalBackupGateway
import com.desarrollodroide.adventurelog.feature.settings.domain.LocalBackupState
import com.desarrollodroide.adventurelog.feature.settings.domain.LocalBackupSummary
import com.desarrollodroide.adventurelog.feature.settings.domain.LocalRestoreSummary
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class LocalSettingsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun appearanceSettingsPersistToRepository() = runTest(testDispatcher) {
        val repo = FakeSettingsRepository()
        val viewModel = LocalSettingsViewModel(
            settingsRepository = repo,
            amapKeyGateway = null,
            localBackupGateway = null,
        )

        assertEquals(ThemeMode.AUTO, viewModel.themeMode.value)
        assertTrue(viewModel.useDynamicColors.value)

        viewModel.setThemeMode(ThemeMode.DARK)
        viewModel.setUseDynamicColors(false)
        advanceUntilIdle()

        assertEquals(ThemeMode.DARK, viewModel.themeMode.value)
        assertFalse(viewModel.useDynamicColors.value)
    }

    @Test
    fun amapKeyLifecycleTestSaveLoadAndClear() = runTest(testDispatcher) {
        val repo = FakeSettingsRepository()
        val amapGateway = FakeAmapKeyGateway(
            validationHandler = { key ->
                if (key == "valid-amap-key") {
                    AmapKeyValidationResult(isValid = true)
                } else {
                    AmapKeyValidationResult(isValid = false, errorCode = "10001", errorMessage = "无效 Key")
                }
            },
        )
        val viewModel = LocalSettingsViewModel(
            settingsRepository = repo,
            amapKeyGateway = amapGateway,
            localBackupGateway = null,
        )
        advanceUntilIdle()
        assertFalse(viewModel.hasAmapKey.value)

        viewModel.testAmapKey("bad-key")
        advanceUntilIdle()
        assertEquals(false, viewModel.amapKeyState.value.validationSuccess)
        assertEquals("无效 Key", viewModel.amapKeyState.value.validationMessage)

        viewModel.testAmapKey("valid-amap-key")
        advanceUntilIdle()
        assertEquals(true, viewModel.amapKeyState.value.validationSuccess)

        var savedCalled = false
        viewModel.saveAmapKey("  valid-amap-key  ") { savedCalled = true }
        advanceUntilIdle()
        assertTrue(savedCalled)
        assertTrue(viewModel.hasAmapKey.value)
        assertEquals("valid-amap-key", viewModel.amapKeyState.value.savedKey)

        viewModel.resetAmapValidation()
        assertNull(viewModel.amapKeyState.value.validationMessage)

        var clearedCalled = false
        viewModel.clearAmapKey { clearedCalled = true }
        advanceUntilIdle()
        assertTrue(clearedCalled)
        assertFalse(viewModel.hasAmapKey.value)
        assertEquals("", viewModel.amapKeyState.value.savedKey)
    }

    @Test
    fun backupExportAndRestoreStateMachineTransitionsCleanly() = runTest(testDispatcher) {
        val repo = FakeSettingsRepository()
        val gateway = FakeLocalBackupGateway(
            exportResult = Result.success(LocalBackupSummary(mediaFileCount = 3, totalMediaBytes = 4096L)),
            importResult = Result.success(
                LocalRestoreSummary(requiresRestart = true, mediaFileCount = 3, totalMediaBytes = 4096L),
            ),
        )
        val viewModel = LocalSettingsViewModel(
            settingsRepository = repo,
            amapKeyGateway = null,
            localBackupGateway = gateway,
        )

        viewModel.exportBackup("content://backup/export.zip")
        advanceUntilIdle()
        assertEquals(LocalBackupState.Idle, viewModel.localBackupState.value)
        assertTrue(viewModel.messages.first().contains("3 个媒体文件"))

        viewModel.importBackup("content://backup/restore.zip")
        advanceUntilIdle()
        val pending = assertIs<LocalBackupState.RestoreSuccessPendingRestart>(viewModel.localBackupState.value)
        assertEquals(3, pending.mediaFileCount)
    }

    @Test
    fun backupErrorsSurfaceFailureState() = runTest(testDispatcher) {
        val repo = FakeSettingsRepository()
        val gateway = FakeLocalBackupGateway(
            exportResult = Result.failure(IllegalStateException("磁盘空间不足")),
            importResult = Result.failure(IllegalArgumentException("校验失败")),
        )
        val viewModel = LocalSettingsViewModel(
            settingsRepository = repo,
            amapKeyGateway = null,
            localBackupGateway = gateway,
        )

        viewModel.exportBackup("content://backup/fail.zip")
        advanceUntilIdle()
        val exportErr = assertIs<LocalBackupState.Error>(viewModel.localBackupState.value)
        assertTrue(exportErr.message.contains("磁盘空间不足"))

        viewModel.importBackup("content://backup/broken.zip")
        advanceUntilIdle()
        val importErr = assertIs<LocalBackupState.Error>(viewModel.localBackupState.value)
        assertTrue(importErr.message.contains("校验失败"))
    }
}

private class FakeSettingsRepository : SettingsRepository {
    private val themeMode = MutableStateFlow(ThemeMode.AUTO)
    private val dynamicColors = MutableStateFlow(true)

    override suspend fun clearAll() {
        themeMode.value = ThemeMode.AUTO
        dynamicColors.value = true
    }

    override fun getThemeMode(): StateFlow<ThemeMode> = themeMode

    override suspend fun setThemeMode(themeMode: ThemeMode) {
        this.themeMode.value = themeMode
    }

    override fun getUseDynamicColors(): StateFlow<Boolean> = dynamicColors

    override suspend fun setUseDynamicColors(useDynamicColors: Boolean) {
        this.dynamicColors.value = useDynamicColors
    }
}

private class FakeAmapKeyGateway(
    private val validationHandler: (String) -> AmapKeyValidationResult,
) : LocalAmapKeyGateway {
    private val stored = MutableStateFlow<String?>(null)

    override fun observeHasKey(): Flow<Boolean> = stored.map { !it.isNullOrBlank() }
    override suspend fun getKey(): String? = stored.value
    override suspend fun saveKey(key: String) {
        stored.value = key.trim().takeIf { it.isNotEmpty() }
    }

    override suspend fun clearKey() {
        stored.value = null
    }

    override suspend fun testKeyValidity(key: String): AmapKeyValidationResult =
        validationHandler(key)
}

private class FakeLocalBackupGateway(
    private val exportResult: Result<LocalBackupSummary>,
    private val importResult: Result<LocalRestoreSummary>,
) : LocalBackupGateway {
    override suspend fun exportToUri(uriString: String): Result<LocalBackupSummary> = exportResult
    override suspend fun importFromUri(uriString: String): Result<LocalRestoreSummary> = importResult
}
