package com.emm.justchill.core.testing

import com.emm.justchill.core.domain.shared.backup.DatedSnapshot
import com.emm.justchill.core.domain.shared.backup.cloud.CloudSnapshot
import com.emm.justchill.core.domain.shared.backup.cloud.CloudSnapshots
import com.emm.justchill.core.domain.shared.backup.cloud.VerifiedCloudSnapshot
import com.emm.justchill.core.domain.shared.error.DomainException

class FakeCloudSnapshots : CloudSnapshots {

    var copies: List<CloudSnapshot> = emptyList()
    var listFailure: DomainException? = null

    override suspend fun newestFirst(): List<CloudSnapshot> {
        listFailure?.let { failure: DomainException -> throw failure }
        return copies
    }

    override suspend fun verify(snapshot: CloudSnapshot): VerifiedCloudSnapshot =
        VerifiedCloudSnapshot(snapshot, DatedSnapshot(snapshot.takenAt, EMPTY_LEDGER, unreadRows = 0))
}
