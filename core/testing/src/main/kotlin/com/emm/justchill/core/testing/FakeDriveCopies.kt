package com.emm.justchill.core.testing

import com.emm.justchill.core.domain.shared.backup.DriveCopies
import com.emm.justchill.core.domain.shared.backup.DriveCopy
import com.emm.justchill.core.domain.shared.error.DomainException

class FakeDriveCopies : DriveCopies {

    var beforeSaving: suspend () -> Unit = {}
    var afterSaving: suspend () -> Unit = {}
    var beforeDeleting: suspend () -> Unit = {}
    var listFailure: DomainException? = null
    var deleteFailure: DomainException? = null
    var requestCount: Int = 0
        private set

    private val contents: MutableMap<DriveCopy, ByteArray> = linkedMapOf()
    private var lastId: Int = 0

    val names: List<String>
        get() = contents.keys.map { copy: DriveCopy -> copy.name }

    override suspend fun save(name: String, content: ByteArray) {
        requestCount++
        beforeSaving()
        lastId++
        contents[DriveCopy(id = "drive-$lastId", name = name)] = content
        afterSaving()
    }

    override suspend fun all(): List<DriveCopy> {
        requestCount++
        listFailure?.let { failure: DomainException -> throw failure }
        return contents.keys.toList()
    }

    override suspend fun read(copy: DriveCopy): ByteArray {
        requestCount++
        return contents.getValue(copy)
    }

    override suspend fun delete(copy: DriveCopy) {
        requestCount++
        beforeDeleting()
        deleteFailure?.let { failure: DomainException -> throw failure }
        contents -= copy
    }
}
