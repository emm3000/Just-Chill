package com.emm.justchill.core.testing

import com.emm.justchill.core.domain.shared.backup.DatedSnapshot
import com.emm.justchill.core.domain.shared.backup.LocalSnapshot
import com.emm.justchill.core.domain.shared.backup.cloud.CloudSnapshot
import com.emm.justchill.core.domain.shared.backup.cloud.CloudSnapshots
import com.emm.justchill.core.domain.shared.backup.cloud.VerifiedCloudSnapshot
import com.emm.justchill.core.domain.shared.error.DomainException
import kotlinx.coroutines.CompletableDeferred

class FakeCloudSnapshots(var copies: List<CloudSnapshot> = emptyList()) : CloudSnapshots {

    var content: LocalSnapshot = EMPTY_LEDGER
    var listing: CompletableDeferred<Unit> = CompletableDeferred(Unit)
    var download: CompletableDeferred<Unit> = CompletableDeferred(Unit)
    var listFailure: DomainException? = null
    var verifyFailure: DomainException? = null
    var listings: Int = 0
        private set
    var verified: List<CloudSnapshot> = emptyList()
        private set

    override suspend fun newestFirst(): List<CloudSnapshot> {
        listings++
        listing.await()
        listFailure?.let { failure: DomainException -> throw failure }
        return copies
    }

    override suspend fun verify(snapshot: CloudSnapshot): VerifiedCloudSnapshot {
        verified += snapshot
        download.await()
        verifyFailure?.let { failure: DomainException -> throw failure }
        return VerifiedCloudSnapshot(source = snapshot, datedSnapshot = DatedSnapshot(snapshot.takenAt, content))
    }
}
