package com.emm.justchill.core.presentation.editor

import kotlin.test.Test
import kotlin.test.assertEquals

class EditorWritingTest {

    private val idle: EditorWriting<String> = EditorWriting()

    @Test
    fun `taking the failure away does not end a write that runs`() {
        val running: EditorWriting<String> = idle.started(EditorWrite.Save)

        assertEquals(running, running.withoutFailure())
    }

    @Test
    fun `the same failure twice counts twice, so that TalkBack says it again`() {
        val failedTwice: EditorWriting<String> =
            idle.failedWith("not saved").started(EditorWrite.Save).failedWith("not saved")

        assertEquals(2, failedTwice.failureCount)
    }
}
