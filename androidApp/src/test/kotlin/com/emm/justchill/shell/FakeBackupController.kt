package com.emm.justchill.shell

import com.emm.justchill.core.domain.shared.backup.BackupController
import com.emm.justchill.core.domain.shared.backup.BackupEvent
import com.emm.justchill.core.domain.shared.backup.BackupHealth
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emptyFlow

internal class FakeBackupController : BackupController {

    override val isBackingUp: StateFlow<Boolean> = MutableStateFlow(false)

    override val events: Flow<BackupEvent> = emptyFlow()

    override val health: MutableStateFlow<BackupHealth> = MutableStateFlow(
        BackupHealth.None.copy(lastSuccessfulBackupAt = 1_000L, canUploadToDestination = true),
    )

    fun finishABackup() {
        health.value = health.value.copy(lastSuccessfulBackupAt = 2_000L)
    }

    fun forgetTheSession() {
        health.value = BackupHealth.None
    }

    override fun requestBackup(manual: Boolean) = Unit

    override fun acknowledgeDestination(requestCycle: Boolean) = Unit
}
