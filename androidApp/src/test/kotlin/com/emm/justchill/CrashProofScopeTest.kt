package com.emm.justchill

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Test
import kotlin.test.assertSame
import kotlin.time.Duration.Companion.seconds

class CrashProofScopeTest {

    @Test
    fun `a startup task that throws is reported, never left to kill the launch`() = runBlocking {
        val reported: CompletableDeferred<Throwable> = CompletableDeferred()
        val missingBinding = IllegalStateException("no definition found")

        crashProofScope { error -> reported.complete(error) }.launch { throw missingBinding }

        assertSame<Throwable>(missingBinding, withTimeout(5.seconds) { reported.await() })
    }
}
