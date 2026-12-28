package com.emm.justchill.core.presentation.mvi

import kotlinx.coroutines.CompletableJob
import kotlinx.coroutines.Job
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RestartableReadTest {

    private val started: MutableList<CompletableJob> = mutableListOf()
    private val read = RestartableRead { Job().also { job: CompletableJob -> started += job } }

    @Test
    fun `a read that stopped starts again`() {
        started.single().complete()

        read.restartIfStopped()

        assertEquals(2, started.size)
    }

    @Test
    fun `a read that is running is left alone`() {
        read.restartIfStopped()

        assertEquals(1, started.size)
    }

    @Test
    fun `a restarted read that is running is left alone`() {
        started.single().complete()
        read.restartIfStopped()

        read.restartIfStopped()

        assertEquals(2, started.size)
    }

    @Test
    fun `stopping cancels the read that is running`() {
        read.stop()

        assertTrue(started.single().isCancelled)
    }

    @Test
    fun `a read that was told to stop starts again when asked`() {
        read.stop()

        read.restartIfStopped()

        assertEquals(2, started.size)
        assertTrue(started.last().isActive)
    }
}
