package com.emm.justchill.core.domain.shared.backup

fun interface DriveCopyReader {

    suspend fun read(copy: DriveCopy): SnapshotFile
}
