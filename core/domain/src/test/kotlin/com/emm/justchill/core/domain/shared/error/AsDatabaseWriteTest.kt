package com.emm.justchill.core.domain.shared.error

import kotlinx.coroutines.test.runTest
import org.junit.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AsDatabaseWriteTest {

    @Test
    fun `a defect read on the way to a write is still a defect`() = runTest {
        assertTrue(writeOver(DomainException.DatabaseReadError(RuntimeException("no such column"), isDefect = true)))
    }

    @Test
    fun `a lock met on the way to a write is still no defect`() = runTest {
        assertFalse(
            writeOver(DomainException.DatabaseReadError(RuntimeException("database is locked"), isDefect = false)),
        )
    }

    private suspend fun writeOver(failedRead: DomainException.DatabaseReadError): Boolean =
        assertFailsWith<DomainException.DatabaseError> { asDatabaseWrite<Unit> { throw failedRead } }.isDefect
}
