package com.emm.justchill.feature.transaction.capture

import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.testing.PadWarnings
import kotlinx.coroutines.test.runTest
import kotlin.coroutines.cancellation.CancellationException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class LoadOrNullTest {

    private val warnings: PadWarnings = PadWarnings()

    @Test
    fun `a read that fails answers null`() = runTest {
        assertNull(
            loadBreakingWith(DomainException.DatabaseReadError(IllegalStateException("locked"), isDefect = false)),
        )
    }

    @Test
    fun `a read that fails is reported with its cause`() = runTest {
        val failure = DomainException.Unknown(IllegalStateException("a defect"))

        loadBreakingWith(failure)

        assertEquals(listOf<Throwable?>(failure), warnings.causes)
    }

    @Test
    fun `a cancelled read is no failure to report`() = runTest {
        assertFailsWith<CancellationException> { loadBreakingWith(CancellationException("the pad closed")) }

        assertEquals(emptyList(), warnings.causes)
    }

    private suspend fun loadBreakingWith(failure: Exception): String? =
        loadOrNull<String>(warnings, "could not read") { throw failure }
}
