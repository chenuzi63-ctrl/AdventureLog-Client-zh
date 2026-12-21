package com.desarrollodroide.adventurelog.core.domain

import co.touchlab.kermit.Logger
import co.touchlab.kermit.Severity

/** Keeps release logs at warnings or above without exposing Kermit to the application module. */
fun configureLogging(isDebug: Boolean) {
    Logger.setMinSeverity(if (isDebug) Severity.Debug else Severity.Warn)
}
