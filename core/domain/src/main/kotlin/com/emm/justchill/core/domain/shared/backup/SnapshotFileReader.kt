package com.emm.justchill.core.domain.shared.backup

fun interface SnapshotFileReader {

    suspend fun read(text: String): SnapshotFile
}
