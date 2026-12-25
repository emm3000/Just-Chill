package com.emm.justchill.core.di

import com.emm.justchill.core.domain.shared.logging.DiagnosticsLogger
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Test
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import kotlin.test.assertSame
import kotlin.time.Duration.Companion.seconds

class AppScopeModuleTest {

    @Test
    fun `a failure nothing caught in the app scope is logged, never left to crash the app`() = runBlocking {
        val logger = FirstWarning()
        val appScope: CoroutineScope = koinApplication {
            modules(appScopeModule, module { single<DiagnosticsLogger> { logger } })
        }.koin.get(appScopeQualifier)
        val uncaught = IllegalStateException("missed by the orchestrator")

        appScope.launch { throw uncaught }

        assertSame<Throwable?>(uncaught, withTimeout(5.seconds) { logger.cause.await() })
    }
}

private class FirstWarning : DiagnosticsLogger {

    val cause: CompletableDeferred<Throwable?> = CompletableDeferred()

    override fun warn(message: String, throwable: Throwable?) {
        cause.complete(throwable)
    }
}
