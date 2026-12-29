package com.emm.justchill.core.crash

import org.junit.Test
import java.io.IOException
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class MessagelessFailureTest {

    private val root = NumberFormatException("For input string: \"1234.50\"")
    private val failure = IllegalStateException("could not save the debt of Ana", root)

    @Test
    fun `a failure says its type in place of its message`() {
        assertEquals("java.lang.IllegalStateException", failure.withoutMessages().message)
    }

    @Test
    fun `a failure keeps the stack it was thrown with`() {
        assertContentEquals(failure.stackTrace, failure.withoutMessages().stackTrace)
    }

    @Test
    fun `a cause says its type in place of its message`() {
        assertEquals("java.lang.NumberFormatException", failure.withoutMessages().cause?.message)
    }

    @Test
    fun `a cause keeps the stack it was thrown with`() {
        assertContentEquals(root.stackTrace, failure.withoutMessages().cause?.stackTrace)
    }

    @Test
    fun `a suppressed failure is not quoted`() {
        failure.addSuppressed(IOException("Mi copia de Ana.json"))

        assertFalse("Ana" in failure.withoutMessages().stackTraceToString())
    }

    @Test
    fun `causes that form a circle end`() {
        val first = IOException("first")
        val second = IOException("second", first)
        first.initCause(second)

        val chain: List<String?> = generateSequence(first.withoutMessages()) { it.cause }.map { it.message }
            .take(3).toList()

        assertEquals(listOf<String?>("java.io.IOException", "java.io.IOException"), chain)
    }
}
