package com.emm.justchill.core.backup.auth

import com.emm.justchill.core.domain.shared.backup.BackupFailureReason
import com.emm.justchill.core.domain.shared.backup.BackupFailureState
import com.emm.justchill.core.domain.shared.backup.BackupMetadataStore

internal class FakeBackupMetadataStore : BackupMetadataStore {

    private val lastSuccesses: MutableMap<String, Long> = mutableMapOf()
    private val failures: MutableMap<String, BackupFailureState> = mutableMapOf()
    private val disclosures: MutableMap<String, Long> = mutableMapOf()

    override fun lastSuccessfulBackupAt(userId: String): Long? = lastSuccesses[userId]

    override fun setLastSuccessfulBackupAt(userId: String, epochMillis: Long) {
        lastSuccesses[userId] = epochMillis
    }

    override fun failureState(userId: String): BackupFailureState = failures[userId] ?: BackupFailureState.None

    override fun recordFailure(userId: String, reason: BackupFailureReason): BackupFailureState {
        val next = BackupFailureState(failureState(userId).consecutiveFailures + 1, reason)
        failures[userId] = next
        return next
    }

    override fun clearFailures(userId: String) {
        failures -= userId
    }

    override fun destinationDisclosedAt(userId: String): Long? = disclosures[userId]

    override fun setDestinationDisclosed(userId: String, epochMillis: Long) {
        disclosures[userId] = epochMillis
    }

    override fun clear(userId: String) {
        lastSuccesses -= userId
        failures -= userId
        disclosures -= userId
    }
}
