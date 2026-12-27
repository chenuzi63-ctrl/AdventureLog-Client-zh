package com.desarrollodroide.adventurelog.feature.settings.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.desarrollodroide.adventurelog.core.constants.ThemeMode
import com.desarrollodroide.adventurelog.core.data.local.AmapKeyValidationResult
import com.desarrollodroide.adventurelog.core.data.local.LocalAmapConfigRepository
import com.desarrollodroide.adventurelog.core.domain.repository.SettingsRepository
import com.desarrollodroide.adventurelog.feature.settings.domain.LocalBackupGateway
import com.desarrollodroide.adventurelog.feature.settings.domain.LocalBackupState
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal interface LocalAmapKeyGateway {
    fun observeHasKey(): Flow<Boolean>
    suspend fun getKey(): String?
    suspend fun saveKey(key: String)
    suspend fun clearKey()
    suspend fun testKeyValidity(key: String): AmapKeyValidationResult
}

private class RepositoryAmapKeyGateway(
    private val repository: LocalAmapConfigRepository,
) : LocalAmapKeyGateway {
    override fun observeHasKey(): Flow<Boolean> = repository.observeHasKey()
    override suspend fun getKey(): String? = repository.getKey()
    override suspend fun saveKey(key: String) { repository.saveKey(key) }
    override suspend fun clearKey() { repository.clearKey() }
    override suspend fun testKeyValidity(key: String): AmapKeyValidationResult =
        repository.testKeyValidity(key)
}

/**
 * 纯净本地单机设置页 ViewModel。
 *
 * 仅注入 [SettingsRepository]、[LocalAmapConfigRepository] 与 [LocalBackupGateway]。
 */
class LocalSettingsViewModel internal constructor(
    private val settingsRepository: SettingsRepository,
    private val amapKeyGateway: LocalAmapKeyGateway?,
    private val localBackupGateway: LocalBackupGateway?,
) : ViewModel() {

    constructor(
        settingsRepository: SettingsRepository,
        amapConfigRepository: LocalAmapConfigRepository? = null,
        localBackupGateway: LocalBackupGateway? = null,
    ) : this(
        settingsRepository = settingsRepository,
        amapKeyGateway = amapConfigRepository?.let(::RepositoryAmapKeyGateway),
        localBackupGateway = localBackupGateway,
    )

    val themeMode: StateFlow<ThemeMode> = settingsRepository.getThemeMode()
        .stateIn(viewModelScope, SharingStarted.Eagerly, ThemeMode.AUTO)

    val useDynamicColors: StateFlow<Boolean> = settingsRepository.getUseDynamicColors()
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val hasAmapKey: StateFlow<Boolean> = (amapKeyGateway?.observeHasKey() ?: flowOf(false))
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val _amapKeyState = MutableStateFlow(AmapKeyUiState())
    val amapKeyState: StateFlow<AmapKeyUiState> = _amapKeyState.asStateFlow()

    private val _localBackupState = MutableStateFlow<LocalBackupState>(LocalBackupState.Idle)
    val localBackupState: StateFlow<LocalBackupState> = _localBackupState.asStateFlow()

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages: Flow<String> = _messages.receiveAsFlow()

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            settingsRepository.setThemeMode(mode)
        }
    }

    fun setUseDynamicColors(useDynamic: Boolean) {
        viewModelScope.launch {
            settingsRepository.setUseDynamicColors(useDynamic)
        }
    }

    fun loadAmapKey() {
        val gateway = amapKeyGateway ?: return
        viewModelScope.launch {
            val current = gateway.getKey().orEmpty()
            _amapKeyState.update { it.copy(savedKey = current) }
        }
    }

    fun resetAmapValidation() {
        _amapKeyState.update { it.copy(validationMessage = null, validationSuccess = null) }
    }

    fun testAmapKey(key: String) {
        val gateway = amapKeyGateway
        if (gateway == null) {
            _amapKeyState.update {
                it.copy(
                    isTesting = false,
                    validationSuccess = false,
                    validationMessage = "当前环境未初始化高德配置服务，请稍后再试。",
                )
            }
            return
        }
        if (_amapKeyState.value.isTesting) return
        _amapKeyState.update {
            it.copy(isTesting = true, validationMessage = null, validationSuccess = null)
        }
        viewModelScope.launch {
            val result = gateway.testKeyValidity(key)
            _amapKeyState.update {
                it.copy(
                    isTesting = false,
                    validationSuccess = result.isValid,
                    validationMessage = if (result.isValid) {
                        "校验通过，该高德 WebService Key 可正常使用。"
                    } else {
                        result.errorMessage ?: "高德 Key 校验失败，请确认使用的是「Web服务」Key。"
                    },
                )
            }
        }
    }

    fun saveAmapKey(key: String, onSaved: () -> Unit = {}) {
        val gateway = amapKeyGateway
        if (gateway == null) {
            _amapKeyState.update {
                it.copy(
                    isSaving = false,
                    validationSuccess = false,
                    validationMessage = "当前环境未初始化高德配置服务，无法保存。",
                )
            }
            return
        }
        val trimmed = key.trim()
        if (trimmed.isEmpty()) {
            _amapKeyState.update {
                it.copy(validationSuccess = false, validationMessage = "高德 WebService Key 不能为空。")
            }
            return
        }
        if (_amapKeyState.value.isSaving) return
        _amapKeyState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            gateway.saveKey(trimmed)
            _amapKeyState.update {
                it.copy(
                    savedKey = trimmed,
                    isSaving = false,
                    validationSuccess = true,
                    validationMessage = "已保存高德 Key，已切换至高德增强模式。",
                )
            }
            _messages.send("高德 Key 已保存。")
            onSaved()
        }
    }

    fun clearAmapKey(onCleared: () -> Unit = {}) {
        val gateway = amapKeyGateway
        if (gateway == null) {
            _amapKeyState.update {
                it.copy(
                    validationSuccess = false,
                    validationMessage = "当前环境未初始化高德配置服务。",
                )
            }
            return
        }
        viewModelScope.launch {
            gateway.clearKey()
            _amapKeyState.update {
                it.copy(
                    savedKey = "",
                    validationMessage = null,
                    validationSuccess = null,
                )
            }
            _messages.send("已清除高德 Key，已恢复免配置默认模式。")
            onCleared()
        }
    }

    fun exportBackup(uri: String) {
        val current = _localBackupState.value
        if (current is LocalBackupState.Exporting || current is LocalBackupState.Restoring) return
        val gateway = localBackupGateway
        if (gateway == null) {
            val message = "当前环境未初始化本地备份服务。"
            _localBackupState.value = LocalBackupState.Error(message)
            viewModelScope.launch { _messages.send(message) }
            return
        }
        _localBackupState.value = LocalBackupState.Exporting
        viewModelScope.launch {
            gateway.exportToUri(uri).fold(
                onSuccess = { summary ->
                    _localBackupState.value = LocalBackupState.Idle
                    _messages.send("已导出整库备份（含 ${summary.mediaFileCount} 个媒体文件）。")
                },
                onFailure = { error ->
                    val reason = error.message?.takeIf { it.isNotBlank() } ?: "无法写入目标文件"
                    _localBackupState.value = LocalBackupState.Error("备份导出失败：$reason")
                    _messages.send("备份导出失败：$reason")
                },
            )
        }
    }

    fun importBackup(uri: String) {
        val current = _localBackupState.value
        if (current is LocalBackupState.Exporting || current is LocalBackupState.Restoring) return
        val gateway = localBackupGateway
        if (gateway == null) {
            val message = "当前环境未初始化本地备份服务。"
            _localBackupState.value = LocalBackupState.Error(message)
            viewModelScope.launch { _messages.send(message) }
            return
        }
        _localBackupState.value = LocalBackupState.Restoring
        viewModelScope.launch {
            gateway.importFromUri(uri).fold(
                onSuccess = { summary ->
                    if (summary.requiresRestart) {
                        _localBackupState.value = LocalBackupState.RestoreSuccessPendingRestart(
                            mediaFileCount = summary.mediaFileCount,
                            totalMediaBytes = summary.totalMediaBytes,
                        )
                    } else {
                        _localBackupState.value = LocalBackupState.Idle
                        _messages.send("已恢复备份（含 ${summary.mediaFileCount} 个媒体文件）。")
                    }
                },
                onFailure = { error ->
                    val reason = error.message?.takeIf { it.isNotBlank() } ?: "备份文件无效或已损坏"
                    _localBackupState.value = LocalBackupState.Error("备份恢复失败：$reason")
                    _messages.send("备份恢复失败：$reason")
                },
            )
        }
    }
}
