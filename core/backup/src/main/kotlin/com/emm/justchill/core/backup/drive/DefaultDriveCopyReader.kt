package com.emm.justchill.core.backup.drive

import com.emm.justchill.core.backup.shared.ioDispatcher
import com.emm.justchill.core.domain.shared.backup.DriveCopies
import com.emm.justchill.core.domain.shared.backup.DriveCopy
import com.emm.justchill.core.domain.shared.backup.DriveCopyReader
import com.emm.justchill.core.domain.shared.backup.SnapshotFile
import com.emm.justchill.core.domain.shared.backup.SnapshotFileReader
import com.emm.justchill.core.domain.shared.error.DomainException
import kotlinx.coroutines.withContext

class DefaultDriveCopyReader(private val drive: DriveCopies, private val fileReader: SnapshotFileReader) :
    DriveCopyReader {

    override suspend fun read(copy: DriveCopy): SnapshotFile = withContext(ioDispatcher) {
        try {
            fileReader.read(drive.read(copy).decompressed())
        } catch (_: DomainException.SerializationError) {
            SnapshotFile.Damaged
        }
    }
}
