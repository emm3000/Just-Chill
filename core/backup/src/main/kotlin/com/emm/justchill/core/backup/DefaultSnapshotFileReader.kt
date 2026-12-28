package com.emm.justchill.core.backup

import com.emm.justchill.core.domain.shared.backup.SnapshotFile
import com.emm.justchill.core.domain.shared.backup.SnapshotFileReader
import com.emm.justchill.core.domain.shared.backup.SnapshotReader
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode

private val KEYS_ONLY_A_COPY_HAS: List<String> = listOf("\"$SCHEMA_VERSION_KEY\"", "\"exportedAt\"")

class DefaultSnapshotFileReader(private val snapshotReader: SnapshotReader) : SnapshotFileReader {

    override suspend fun read(text: String): SnapshotFile = try {
        SnapshotFile.Copy(snapshotReader.read(text))
    } catch (e: DomainException.ValidationError) {
        if (e.code == ValidationCode.BackupVersionUnsupported) SnapshotFile.FromANewerApp else unreadable(text)
    } catch (_: OutOfMemoryError) {
        SnapshotFile.TooLarge
    }
}

private fun unreadable(text: String): SnapshotFile = when {
    text.isBlank() -> SnapshotFile.Empty
    KEYS_ONLY_A_COPY_HAS.any { key -> key in text } -> SnapshotFile.Damaged
    else -> SnapshotFile.NotACopy
}
