package com.desarrollodroide.adventurelog.core.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class MaintenancePhase { Idle, Exporting, Restoring, PendingRestart }

class LocalBackupMaintenanceCoordinator {
    private val current = MutableStateFlow(MaintenancePhase.Idle)
    val phase = current.asStateFlow()

    internal fun <T> run(phase: MaintenancePhase, action: () -> T): T {
        check(current.compareAndSet(MaintenancePhase.Idle, phase)) { "正在维护本地数据" }
        return try {
            action()
        } finally {
            current.compareAndSet(phase, MaintenancePhase.Idle)
        }
    }

    internal fun requireRestart() {
        current.value = MaintenancePhase.PendingRestart
    }

    companion object {
        val global = LocalBackupMaintenanceCoordinator()
    }
}
