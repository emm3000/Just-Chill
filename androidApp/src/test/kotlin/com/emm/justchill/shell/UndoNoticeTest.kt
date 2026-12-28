package com.emm.justchill.shell

import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertNull
import kotlin.test.assertTrue

class UndoNoticeTest {

    @Test
    fun `an undo whose caller was cancelled is not told as a failure`() = runTest {
        var answer: Boolean? = null
        val caller: Job = backgroundScope.launch {
            answer = UndoNotice("Guardaste S/ 18.00 en Comida") { awaitCancellation() }.tryToUndo()
        }
        runCurrent()
        assertTrue(caller.isActive)

        caller.cancel()
        runCurrent()

        assertNull(answer)
    }
}
