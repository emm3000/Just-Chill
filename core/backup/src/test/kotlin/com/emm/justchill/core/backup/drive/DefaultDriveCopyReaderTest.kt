package com.emm.justchill.core.backup.drive

import com.emm.justchill.core.backup.DefaultSnapshotFileReader
import com.emm.justchill.core.backup.DefaultSnapshotReader
import com.emm.justchill.core.domain.shared.backup.DatedSnapshot
import com.emm.justchill.core.domain.shared.backup.DriveCopy
import com.emm.justchill.core.domain.shared.backup.SnapshotFile
import kotlinx.coroutines.test.runTest
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Instant

class DefaultDriveCopyReaderTest {

    private val phone = CopyingPhone("this-phone").apply { memory.turnOn() }
    private val reader = DefaultDriveCopyReader(phone.drive, DefaultSnapshotFileReader(DefaultSnapshotReader()))

    @Test
    fun `a copy that the app sent opens with the ledger it was made from and its hour`() = runTest {
        phone.nameAccount("Yape")
        phone.copier.copyIfPending()

        val file: SnapshotFile = reader.read(onlyCopy())

        val copy: DatedSnapshot = assertIs<SnapshotFile.Copy>(file).snapshot
        assertEquals(phone.snapshots.ledger, copy.content)
        assertEquals(Instant.parse("2026-12-30T15:00:02Z"), copy.exportedAt)
        assertEquals(0, copy.unreadRows)
    }

    @Test
    fun `a copy that was cut is damaged`() = runTest {
        phone.nameAccount("Yape")
        phone.copier.copyIfPending()
        val whole: ByteArray = phone.drive.read(onlyCopy())
        phone.drive.delete(onlyCopy())
        phone.drive.save("cut.json.gz", whole.copyOf(whole.size / 2))

        assertEquals(SnapshotFile.Damaged, reader.read(onlyCopy()))
    }

    private suspend fun onlyCopy(): DriveCopy = phone.drive.all().single()
}
