package com.emm.justchill.core.crash

import org.junit.Test
import kotlin.concurrent.thread
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class MessagelessCrashHandlerTest {

    private val crashes: MutableList<Throwable> = mutableListOf()
    private val handler = MessagelessCrashHandler { _: Thread, error: Throwable -> crashes += error }

    @Test
    fun `a crash goes on without its message`() {
        handler.uncaughtException(Thread.currentThread(), IllegalStateException("S/ 1,234.50 for Ana"))

        assertEquals("java.lang.IllegalStateException", crashes.single().message)
    }

    @Test
    fun `a crash nobody can read still ends the app`() {
        handler.uncaughtException(Thread.currentThread(), UnreadableCrash())

        assertFalse("Ana" in crashes.single().stackTraceToString())
    }

    @Test
    fun `the handler that was there hears the crashes of the app`() {
        val installed: Thread.UncaughtExceptionHandler? = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { _: Thread, error: Throwable -> crashes += error }
        try {
            sendCrashesWithoutMessages()

            thread { error("S/ 1,234.50 for Ana") }.join()
        } finally {
            Thread.setDefaultUncaughtExceptionHandler(installed)
        }

        assertEquals("java.lang.IllegalStateException", crashes.single().message)
    }

    private class UnreadableCrash : RuntimeException("S/ 1,234.50 for Ana") {
        override val cause: Throwable get() = error("no cause can be read")
    }
}
