package com.emm.justchill.shell

import com.emm.justchill.core.ui.navigation.PickedFile
import kotlinx.coroutines.test.runTest
import org.junit.Test
import kotlin.test.assertEquals

class ImportResultTest {

    @Test
    fun `the read runs on the io dispatcher and the hand-off returns to the caller`() = runTest {
        val readThreads: MutableList<String> = mutableListOf()
        val importThreads: MutableList<String> = mutableListOf()
        val callerThread: String = Thread.currentThread().name

        ioProbe().use { io ->
            settleImportResult(
                document = "backup-document",
                io = io,
                read = { PickedFile.Text("{}").also { readThreads += Thread.currentThread().name } },
                isLatestPick = { true },
                onPicked = { importThreads += Thread.currentThread().name },
            )
        }

        assertEquals(listOf(IO_PROBE_THREAD), readThreads)
        assertEquals(listOf(callerThread), importThreads)
    }
}
