package com.emm.justchill.core.backup.drive

import kotlinx.coroutines.test.runTest
import org.junit.Test
import kotlin.coroutines.cancellation.CancellationException
import kotlin.test.assertFailsWith
import kotlin.test.assertSame

class SafeDriveCallTest {

    @Test
    fun `a cancelled call stays cancelled instead of failing as unknown`() = runTest {
        val cancelled = CancellationException("the person left the page")

        val thrown: CancellationException = assertFailsWith<CancellationException> {
            safeDriveCall<Unit> { throw cancelled }
        }

        assertSame(cancelled, thrown)
    }
}
