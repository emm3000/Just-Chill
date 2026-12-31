package com.emm.justchill.core.domain.shared.backup

interface DriveCopies {

    suspend fun save(name: String, content: ByteArray)

    suspend fun all(): List<DriveCopy>

    suspend fun read(copy: DriveCopy): ByteArray

    suspend fun delete(copy: DriveCopy)
}
