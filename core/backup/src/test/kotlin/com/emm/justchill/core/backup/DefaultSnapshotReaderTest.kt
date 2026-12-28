package com.emm.justchill.core.backup

import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode
import kotlinx.coroutines.test.runTest
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Instant

class DefaultSnapshotReaderTest {

    private val reader = DefaultSnapshotReader()

    @Test
    fun `the moment of the copy is the one its file says`() = runTest {
        val saved: Instant = Instant.parse("2026-12-27T15:00:00Z")

        assertEquals(saved, reader.read(emptyFile(version = "6", exportedAt = saved)).exportedAt)
    }

    @Test
    fun `an empty file is damaged`() = runTest {
        assertEquals(ValidationCode.BackupFileInvalid, refusalOf(""))
    }

    @Test
    fun `a file that is no JSON is damaged`() = runTest {
        assertEquals(ValidationCode.BackupFileInvalid, refusalOf("%PDF-1.7"))
    }

    @Test
    fun `a file cut half way is damaged`() = runTest {
        val whole: String = emptyFile(version = "6")

        assertEquals(ValidationCode.BackupFileInvalid, refusalOf(whole.take(whole.length / 2)))
    }

    @Test
    fun `a file without its date is damaged`() = runTest {
        val file: String = emptyFile(version = "6").replace("exportedAt", "savedAt")

        assertEquals(ValidationCode.BackupFileInvalid, refusalOf(file))
    }

    @Test
    fun `a file one version newer comes from a newer app`() = runTest {
        assertEquals(ValidationCode.BackupVersionUnsupported, refusalOf(emptyFile(version = "7")))
    }

    @Test
    fun `a newer file is told apart though its shape is unknown`() = runTest {
        assertEquals(ValidationCode.BackupVersionUnsupported, refusalOf("""{"schemaVersion":7,"ledger":{}}"""))
    }

    @Test
    fun `a file one version older than the first is damaged`() = runTest {
        assertEquals(ValidationCode.BackupFileInvalid, refusalOf(emptyFile(version = "0")))
    }

    private suspend fun refusalOf(file: String): ValidationCode =
        assertFailsWith<DomainException.ValidationError> { reader.read(file) }.code

    private fun emptyFile(version: String, exportedAt: Instant = Instant.fromEpochMilliseconds(0L)): String =
        """{"schemaVersion":$version,"exportedAt":${exportedAt.toEpochMilliseconds()},"appVersion":"2.7.0",""" +
            """"accounts":[],"categories":[],"transactions":[],"recurringMovements":[],"loans":[],""" +
            """"loanPayments":[],"monthlyLimits":[]}"""
}
