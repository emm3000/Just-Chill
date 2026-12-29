package com.emm.justchill.core.domain.shared.backup

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlin.time.Instant

interface BackupController {

    val isBackingUp: StateFlow<Boolean>

    val events: Flow<BackupEvent>

    val health: StateFlow<BackupHealth>

    fun requestBackup(manual: Boolean = false)

    fun keepThisPhone(newestCopySeen: Instant)

    fun acknowledgeDestination(requestCycle: Boolean = true)
}
