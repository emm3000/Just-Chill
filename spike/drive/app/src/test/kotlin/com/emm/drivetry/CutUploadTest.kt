package com.emm.drivetry

import java.io.File
import java.time.ZoneOffset
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class CutUploadTest {

    @get:Rule
    val temporary = TemporaryFolder()

    private val folder: File by lazy { temporary.newFolder("tries") }

    private val upload = Try(
        id = "one",
        processId = "first process",
        pid = 7,
        startedAt = 1_000,
        network = NetworkKind.WIFI,
        size = CopySize.YEAR,
        fileName = "copy",
    )

    @Test
    fun `an upload that the process did not live to end reads as cut on the next start`() {
        Journal(folder, "first process").run {
            start(upload)
            update("one") { it.copy(step = Step.WAITING, lastBeatAt = 4_000) }
        }

        val nextStart = Journal(folder, "second process")
        nextStart.closeCutTries { "low memory" }

        val kept: Try = Journal(folder, "second process").tries.value.single()
        assertEquals(Outcome.CUT, kept.outcome("second process"))
        assertEquals(Step.WAITING, kept.step)
        assertEquals("low memory", kept.death)
        assertContains(tryText(kept, "second process", ZoneOffset.UTC), "Resultado: cortada")
    }

    @Test
    fun `an upload of the running process is not cut`() {
        val journal = Journal(folder, "first process")
        journal.start(upload)

        journal.closeCutTries { "low memory" }

        assertEquals(Outcome.RUNNING, journal.tries.value.single().outcome("first process"))
        assertNull(journal.tries.value.single().death)
    }

    @Test
    fun `an upload that lost its connection while frozen is cut`() {
        val thawed: Try = upload.copy(endedAt = 60_000, error = "SocketException", connectionLost = true, frozenMillis = 40_000)

        assertEquals(Outcome.CUT, thawed.outcome("first process"))
        assertEquals(Outcome.FAILED, thawed.copy(frozenMillis = 0).outcome("first process"))
    }

    @Test
    fun `an upload that ended after the person came back does not count as ended outside`() {
        val late: Try = upload.copy(cameBackAt = 5_000, endedAt = 6_000)

        assertEquals(Outcome.ENDED_AFTER_RETURN, late.outcome("first process"))
        assertEquals(Outcome.ENDED, late.copy(cameBackAt = null).outcome("first process"))
    }

    @Test
    fun `an upload whose network Android blocked is cut`() {
        val blocked: Try = upload.copy(endedAt = 6_000, error = "SocketException", connectionLost = true, networkBlockedAt = 6_020)

        assertEquals(Outcome.CUT, blocked.outcome("first process"))
        assertEquals(Outcome.FAILED, blocked.copy(connectionLost = false).outcome("first process"))
        assertEquals(Outcome.ENDED, blocked.copy(error = null, connectionLost = false).outcome("first process"))
    }
}
