package com.emm.justchill.core.domain.shared.backup

fun interface SnapshotReader {

    suspend fun read(json: String): DatedSnapshot
}
