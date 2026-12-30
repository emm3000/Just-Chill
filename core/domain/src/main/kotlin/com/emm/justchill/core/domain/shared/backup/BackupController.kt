package com.emm.justchill.core.domain.shared.backup

import kotlinx.coroutines.flow.StateFlow

interface BackupController {

    val isBackingUp: StateFlow<Boolean>

    val health: StateFlow<BackupHealth>

    fun requestBackup(manual: Boolean = false)

    fun keepThisPhone()

    fun acknowledgeDestination(requestCycle: Boolean = true)
}
