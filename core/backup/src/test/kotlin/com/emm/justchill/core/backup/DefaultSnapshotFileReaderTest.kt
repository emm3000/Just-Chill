package com.emm.justchill.core.backup

import com.emm.justchill.core.domain.shared.backup.SnapshotFile
import com.emm.justchill.core.domain.shared.backup.SnapshotReader
import com.emm.justchill.core.domain.shared.error.DomainException
import kotlinx.coroutines.test.runTest
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.time.Instant

class DefaultSnapshotFileReaderTest {

    private val reader = DefaultSnapshotFileReader(DefaultSnapshotReader())
    private val copy: String =
        """{"schemaVersion":6,"exportedAt":0,"appVersion":"2.7.0","accounts":[],"categories":[],""" +
            """"transactions":[],"recurringMovements":[],"loans":[],"loanPayments":[],"monthlyLimits":[]}"""

    @Test
    fun `a whole copy is read`() = runTest {
        val file: SnapshotFile = reader.read(copy)

        assertEquals(Instant.fromEpochMilliseconds(0L), assertIs<SnapshotFile.Copy>(file).snapshot.exportedAt)
    }

    @Test
    fun `a file with nothing inside is empty`() = runTest {
        assertEquals(SnapshotFile.Empty, reader.read(""))
    }

    @Test
    fun `a file of only blanks is empty`() = runTest {
        assertEquals(SnapshotFile.Empty, reader.read(" \n"))
    }

    @Test
    fun `a file that is no JSON is not a copy`() = runTest {
        assertEquals(SnapshotFile.NotACopy, reader.read("%PDF-1.7"))
    }

    @Test
    fun `a JSON of another app is not a copy`() = runTest {
        assertEquals(SnapshotFile.NotACopy, reader.read("""{"contacts":[]}"""))
    }

    @Test
    fun `a JSON that is a list is not a copy`() = runTest {
        assertEquals(SnapshotFile.NotACopy, reader.read("[]"))
    }

    @Test
    fun `a copy cut half way is damaged`() = runTest {
        assertEquals(SnapshotFile.Damaged, reader.read(copy.take(copy.length / 2)))
    }

    @Test
    fun `a copy without its last brace is damaged`() = runTest {
        assertEquals(SnapshotFile.Damaged, reader.read(copy.dropLast(1)))
    }

    @Test
    fun `a copy without its version whose section is broken is damaged`() = runTest {
        assertEquals(SnapshotFile.Damaged, reader.read("""{"exportedAt":0,"accounts":7}"""))
    }

    @Test
    fun `a copy of a later version comes from a newer app`() = runTest {
        assertEquals(SnapshotFile.FromANewerApp, reader.read("""{"schemaVersion":7,"ledger":{}}"""))
    }

    @Test
    fun `a file that does not fit in memory is too large`() = runTest {
        val full = SnapshotReader { throw OutOfMemoryError() }

        assertEquals(SnapshotFile.TooLarge, DefaultSnapshotFileReader(full).read(copy))
    }

    @Test
    fun `a failure that is not about the file is not blamed on it`() = runTest {
        val broken = SnapshotReader { throw DomainException.Unknown(IllegalStateException("no thread")) }

        assertFailsWith<DomainException.Unknown> { DefaultSnapshotFileReader(broken).read(copy) }
    }
}
