package com.emm.justchill.core.backup

import com.emm.justchill.core.domain.shared.backup.BackupMetadataStore
import com.emm.justchill.core.domain.shared.backup.cloud.CloudSnapshot
import com.emm.justchill.core.domain.shared.backup.cloud.CloudSnapshots

internal class UndecidedCopies(private val metadata: BackupMetadataStore, private val cloudSnapshots: CloudSnapshots) {

    suspend fun isAnyFor(userId: String): Boolean {
        val consentAt: Long? = metadata.destinationDisclosedAt(userId)
        val hasMadeOrBroughtBackOne: Boolean = metadata.mark(userId) != null
        if (consentAt == null || hasMadeOrBroughtBackOne) return false
        return cloudSnapshots.newestFirst().any { copy: CloudSnapshot ->
            copy.takenAt.toEpochMilliseconds() > consentAt
        }
    }
}
