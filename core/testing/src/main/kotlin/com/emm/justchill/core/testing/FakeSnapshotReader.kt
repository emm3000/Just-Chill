package com.emm.justchill.core.testing

import com.emm.justchill.core.domain.shared.backup.DatedSnapshot
import com.emm.justchill.core.domain.shared.backup.SnapshotReader
import com.emm.justchill.core.domain.shared.error.DomainException

class FakeSnapshotReader(private val snapshot: DatedSnapshot) : SnapshotReader {

    var failure: DomainException? = null

    override suspend fun read(json: String): DatedSnapshot {
        failure?.let { refusal: DomainException -> throw refusal }
        return snapshot
    }
}
