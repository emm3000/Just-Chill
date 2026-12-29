package com.emm.justchill.feature.profile.cloud

import com.emm.justchill.core.domain.shared.backup.BackupController
import com.emm.justchill.core.domain.shared.backup.BackupEvent
import com.emm.justchill.core.domain.shared.backup.BackupHealth
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.time.Instant

internal class FakeBackupController(health: BackupHealth = BackupHealth.None) : BackupController {

    override val isBackingUp: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val events: MutableSharedFlow<BackupEvent> = MutableSharedFlow(extraBufferCapacity = 4)
    override val health: MutableStateFlow<BackupHealth> = MutableStateFlow(health)

    var asked: List<String> = emptyList()
        private set

    override fun requestBackup(manual: Boolean) {
        asked += if (manual) "manual copy" else "automatic copy"
    }

    override fun keepThisPhone(newestCopySeen: Instant) {
        asked += "keep this phone, copies seen until $newestCopySeen"
        health.value = health.value.copy(isAwaitingCopyDecision = false)
    }

    override fun acknowledgeDestination(requestCycle: Boolean) {
        asked += if (requestCycle) "consent and copy" else "consent"
        health.value = health.value.copy(canUploadToDestination = true)
    }
}
