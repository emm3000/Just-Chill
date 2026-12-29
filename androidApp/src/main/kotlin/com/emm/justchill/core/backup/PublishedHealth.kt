package com.emm.justchill.core.backup

import com.emm.justchill.core.domain.shared.backup.BackupFailureState
import com.emm.justchill.core.domain.shared.backup.BackupHealth
import com.emm.justchill.core.domain.shared.backup.BackupMark
import com.emm.justchill.core.domain.shared.backup.BackupMetadataStore
import com.emm.justchill.core.domain.shared.backup.cloud.CopyDecisionStore
import com.emm.justchill.core.domain.shared.backup.cloud.CopyOwnershipStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

internal class PublishedHealth(
    private val metadata: BackupMetadataStore,
    private val copyDecisions: CopyDecisionStore,
    private val copyOwnership: CopyOwnershipStore,
    private val signedInUserId: () -> String?,
) {
    private val _health: MutableStateFlow<BackupHealth> = MutableStateFlow(BackupHealth.None)
    val health: StateFlow<BackupHealth> = _health.asStateFlow()

    fun publish(userId: String, state: BackupFailureState = metadata.failureState(userId)) {
        if (signedInUserId() != userId) return
        val mark: BackupMark? = metadata.mark(userId)
        val published = BackupHealth(
            mark = mark,
            consecutiveFailures = state.consecutiveFailures,
            lastFailureReason = state.lastReason,
            canUploadToDestination = metadata.destinationDisclosedAt(userId) != null,
            isAwaitingCopyDecision = mark == null &&
                !copyDecisions.hasKeptThisPhone(userId) &&
                copyDecisions.isAwaitingDecision(userId),
            isAnotherPhoneWriting = copyOwnership.isAnotherPhoneWriting(userId),
        )
        _health.value = published
        if (signedInUserId() != userId) _health.compareAndSet(published, BackupHealth.None)
    }

    fun withdraw() {
        _health.value = BackupHealth.None
    }
}
