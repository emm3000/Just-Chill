package com.emm.justchill.core.backup.auth

import com.emm.justchill.core.domain.shared.backup.BackupFailureReason
import com.emm.justchill.core.domain.shared.backup.BackupFailureState
import com.emm.justchill.core.domain.shared.backup.BackupMark
import com.emm.justchill.core.domain.shared.backup.BackupMetadataStore

internal class FakeBackupMetadataStore : BackupMetadataStore {

    private val marks: MutableMap<String, BackupMark> = mutableMapOf()
    private val failures: MutableMap<String, BackupFailureState> = mutableMapOf()
    private val disclosures: MutableMap<String, Long> = mutableMapOf()

    override fun mark(userId: String): BackupMark? = marks[userId]

    override fun setMark(userId: String, mark: BackupMark) {
        marks[userId] = mark
    }

    override fun clearMark(userId: String) {
        marks -= userId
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

    override fun clearFailuresOfEveryAccount() {
        failures.clear()
    }

    override fun destinationDisclosedAt(userId: String): Long? = disclosures[userId]

    override fun setDestinationDisclosed(userId: String, epochMillis: Long) {
        disclosures[userId] = epochMillis
    }

    override fun clear(userId: String) {
        marks -= userId
        failures -= userId
        disclosures -= userId
    }
}
