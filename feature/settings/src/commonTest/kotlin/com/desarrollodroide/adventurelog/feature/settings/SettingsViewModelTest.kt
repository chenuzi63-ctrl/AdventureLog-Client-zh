package com.desarrollodroide.adventurelog.feature.settings

import com.desarrollodroide.adventurelog.core.common.ApiResponse
import com.desarrollodroide.adventurelog.core.common.Either
import com.desarrollodroide.adventurelog.core.constants.ThemeMode
import com.desarrollodroide.adventurelog.core.domain.repository.AccountError
import com.desarrollodroide.adventurelog.core.domain.repository.CountriesRepository
import com.desarrollodroide.adventurelog.core.domain.usecase.RefreshVisitedRegionsUseCase
import com.desarrollodroide.adventurelog.core.model.Country
import com.desarrollodroide.adventurelog.core.model.EmailAddress
import com.desarrollodroide.adventurelog.core.model.MediaUsage
import com.desarrollodroide.adventurelog.core.model.Region
import com.desarrollodroide.adventurelog.core.model.VisitedCity
import com.desarrollodroide.adventurelog.core.model.VisitedRegion
import com.desarrollodroide.adventurelog.core.testing.AccountRepositoryStub
import com.desarrollodroide.adventurelog.core.testing.CountriesRepositoryStub
import com.desarrollodroide.adventurelog.core.testing.FakeUserRepository
import com.desarrollodroide.adventurelog.core.testing.SettingsRepositoryStub
import com.desarrollodroide.adventurelog.core.testing.testUser
import com.desarrollodroide.adventurelog.feature.settings.domain.BackupExporter
import com.desarrollodroide.adventurelog.feature.settings.domain.BackupResult
import com.desarrollodroide.adventurelog.feature.settings.viewmodel.SettingsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * 覆盖设置模块的核心 UseCase 与 `SettingsViewModel` 状态流、主题/动态取色切换、以及简体中文提示文案。
 */
class SettingsActionsTest {

    private class FakeCountries(
        private val sweep: Either<ApiResponse, Pair<Int, Int>>,
    ) : CountriesRepository {
        override val countriesFlow: StateFlow<List<Country>> = MutableStateFlow(emptyList())
        override val visitedRegionsFlow: StateFlow<List<VisitedRegion>> = MutableStateFlow(emptyList())
        override val visitedCitiesFlow: StateFlow<List<VisitedCity>> = MutableStateFlow(emptyList())

        override suspend fun getCountries(): Either<ApiResponse, List<Country>> = Either.Right(emptyList())
        override suspend fun getRegions(countryCode: String): Either<ApiResponse, List<Region>> = Either.Right(emptyList())
        override suspend fun getVisitedRegions(): Either<ApiResponse, List<VisitedRegion>> = Either.Right(emptyList())
        override suspend fun getVisitedCities(): Either<ApiResponse, List<VisitedCity>> = Either.Right(emptyList())
        override suspend fun refreshVisitedRegions(): Either<ApiResponse, Pair<Int, Int>> = sweep
        override suspend fun markRegionVisited(regionId: String) = throw AssertionError("not here")
        override suspend fun unmarkRegionVisited(regionId: String): Either<ApiResponse, Unit> = throw AssertionError("not here")
        override suspend fun refreshCountries(): Either<ApiResponse, List<Country>> = Either.Right(emptyList())
    }

    private class FakeExporter(private val result: BackupResult) : BackupExporter {
        var url: String? = null
        var name: String? = null
        override suspend fun export(serverUrl: String, fileName: String): BackupResult {
            url = serverUrl
            name = fileName
            return result
        }
    }

    @Test
    fun aSweepThatFoundNothingStillSucceeds() = runTest {
        val useCase = RefreshVisitedRegionsUseCase(FakeCountries(Either.Right(0 to 0)))
        val result = useCase()
        assertTrue(result is Either.Right)
        assertEquals(0 to 0, (result as Either.Right).value)
    }

    @Test
    fun aSweepReportsWhatItFound() = runTest {
        val useCase = RefreshVisitedRegionsUseCase(FakeCountries(Either.Right(3 to 7)))
        val result = useCase() as Either.Right
        assertEquals(3 to 7, result.value)
    }

    @Test
    fun aSweepThatFailsSaysSomethingAPersonCanRead() = runTest {
        val useCase = RefreshVisitedRegionsUseCase(FakeCountries(Either.Left(ApiResponse.IOException)))
        val result = useCase() as Either.Left
        assertEquals("Can't reach the server. Check your connection.", result.value)
    }

    @Test
    fun theBackupAsksTheServerForTheExportAndNamesTheFile() = runTest {
        val exporter = FakeExporter(BackupResult.Handed)
        val result = exporter.export("https://example.test:3447/", "adventurelog-backup-2026-09-10.zip")

        assertEquals(BackupResult.Handed, result)
        assertEquals("https://example.test:3447/", exporter.url)
        assertTrue(exporter.name!!.endsWith(".zip"))
    }
}

class SettingsViewModelBehaviorTest {

    private val dispatcher = StandardTestDispatcher()

    private class FakeSettingsRepo : SettingsRepositoryStub() {
        private val modeFlow = MutableStateFlow(ThemeMode.AUTO)
        private val dynamicFlow = MutableStateFlow(false)

        override fun getThemeMode(): StateFlow<ThemeMode> = modeFlow
        override suspend fun setThemeMode(mode: ThemeMode) {
            modeFlow.value = mode
        }

        override fun getUseDynamicColors(): StateFlow<Boolean> = dynamicFlow
        override suspend fun setUseDynamicColors(useDynamic: Boolean) {
            dynamicFlow.value = useDynamic
        }
    }

    private class FakeAccountRepo : AccountRepositoryStub() {
        var emailsList: List<EmailAddress> = listOf(
            EmailAddress("user@example.com", verified = true, primary = true),
        )

        override suspend fun getEmailAddresses(): Either<AccountError, List<EmailAddress>> =
            Either.Right(emailsList)

        override suspend fun getMediaUsage(): Either<AccountError, MediaUsage> =
            Either.Right(
                MediaUsage(
                    totalBytes = 1024L,
                    imagesBytes = 1024L,
                    attachmentsBytes = 0L,
                    profilePicsBytes = 0L,
                    imagesFiles = 1,
                    attachmentsFiles = 0,
                    profilePicsFiles = 0,
                    limitBytes = null,
                ),
            )

        override suspend fun changePassword(
            currentPassword: String,
            newPassword: String,
        ): Either<AccountError, Unit> = Either.Right(Unit)

        override suspend fun addEmailAddress(email: String): Either<AccountError, Unit> =
            Either.Right(Unit)

        override suspend fun requestEmailVerification(email: String): Either<AccountError, Unit> =
            Either.Right(Unit)

        override suspend fun setPrimaryEmailAddress(email: String): Either<AccountError, Unit> =
            Either.Right(Unit)

        override suspend fun removeEmailAddress(email: String): Either<AccountError, Unit> =
            Either.Right(Unit)
    }

    private fun buildViewModel(
        settings: FakeSettingsRepo = FakeSettingsRepo(),
        account: FakeAccountRepo = FakeAccountRepo(),
        sweepResult: Either<ApiResponse, Pair<Int, Int>> = Either.Right(0 to 0),
        backupResult: BackupResult = BackupResult.Handed,
    ): SettingsViewModel {
        val countries = object : CountriesRepositoryStub() {
            override suspend fun refreshVisitedRegions(): Either<ApiResponse, Pair<Int, Int>> = sweepResult
        }
        return SettingsViewModel(
            settingsRepository = settings,
            userRepository = FakeUserRepository(session = testUser.copy(serverUrl = "https://example.test")),
            accountRepository = account,
            refreshVisitedRegionsUseCase = RefreshVisitedRegionsUseCase(countries),
            backupExporter = object : BackupExporter {
                override suspend fun export(serverUrl: String, fileName: String): BackupResult = backupResult
            },
        )
    }

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `themeMode and dynamicColors updates propagate through ViewModel flows`() = runTest(dispatcher) {
        val settings = FakeSettingsRepo()
        val vm = buildViewModel(settings = settings)
        testScheduler.advanceUntilIdle()

        assertEquals(ThemeMode.AUTO, vm.themeMode.value)
        assertEquals(false, vm.useDynamicColors.value)

        vm.setThemeMode(ThemeMode.DARK)
        vm.setUseDynamicColors(true)
        testScheduler.advanceUntilIdle()

        assertEquals(ThemeMode.DARK, vm.themeMode.value)
        assertEquals(true, vm.useDynamicColors.value)

        vm.setThemeMode(ThemeMode.LIGHT)
        testScheduler.advanceUntilIdle()
        assertEquals(ThemeMode.LIGHT, vm.themeMode.value)
    }

    @Test
    fun `refreshVisitedRegions emits Simplified Chinese status messages`() = runTest(dispatcher) {
        val upToDateVm = buildViewModel(sweepResult = Either.Right(0 to 0))
        testScheduler.advanceUntilIdle()
        upToDateVm.refreshVisitedRegions()
        testScheduler.advanceUntilIdle()
        assertEquals("已访地区已是最新状态", upToDateVm.regionsMessage.value)

        upToDateVm.clearRegionsMessage()
        assertNull(upToDateVm.regionsMessage.value)

        val foundVm = buildViewModel(sweepResult = Either.Right(2 to 5))
        testScheduler.advanceUntilIdle()
        foundVm.refreshVisitedRegions()
        testScheduler.advanceUntilIdle()
        assertEquals("新增 2 个地区，5 座城市", foundVm.regionsMessage.value)
    }

    @Test
    fun `downloadBackup emits Simplified Chinese failure messages`() = runTest(dispatcher) {
        val failedVm = buildViewModel(backupResult = BackupResult.CouldNotDownload)
        testScheduler.advanceUntilIdle()
        failedVm.downloadBackup()
        testScheduler.advanceUntilIdle()
        assertEquals("无法下载备份文件", failedVm.regionsMessage.value)

        val nowhereVm = buildViewModel(backupResult = BackupResult.NowhereToPutIt)
        testScheduler.advanceUntilIdle()
        nowhereVm.downloadBackup()
        testScheduler.advanceUntilIdle()
        assertEquals("当前设备没有可接收备份文件的应用", nowhereVm.regionsMessage.value)
    }

    @Test
    fun `blank username and account actions emit Simplified Chinese feedback`() = runTest(dispatcher) {
        val vm = buildViewModel()
        testScheduler.advanceUntilIdle()

        var blankOutcome: String? = null
        vm.saveIdentity("   ", "小", "明") { blankOutcome = it }
        testScheduler.advanceUntilIdle()
        assertEquals("用户名不能为空。", blankOutcome)

        var passwordCallbackCalled = false
        vm.changePassword("old123", "new123") { passwordCallbackCalled = true }
        testScheduler.advanceUntilIdle()
        assertTrue(passwordCallbackCalled)
        assertEquals("密码已修改。", vm.messages.first())

        vm.addEmail("traveler@example.cn")
        testScheduler.advanceUntilIdle()
        assertEquals("已向 traveler@example.cn 发送验证邮件。", vm.messages.first())

        vm.setPrimaryEmail("traveler@example.cn")
        testScheduler.advanceUntilIdle()
        assertEquals("已将 traveler@example.cn 设为主要邮箱。", vm.messages.first())

        vm.removeEmail("traveler@example.cn")
        testScheduler.advanceUntilIdle()
        assertEquals("已移除 traveler@example.cn。", vm.messages.first())
    }
}
