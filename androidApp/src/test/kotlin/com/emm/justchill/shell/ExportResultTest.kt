package com.emm.justchill.shell

import com.emm.justchill.core.presentation.file.FileSaveResult
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.util.concurrent.CountDownLatch
import kotlin.test.assertEquals

class ExportResultTest {

    private val results: MutableList<FileSaveResult> = mutableListOf()
    private val pending = PendingExport(json = "{}", onResult = results::add)
    private var lostExports: Int = 0

    private suspend fun TestScope.settle(target: ExportTarget?, pending: PendingExport?) {
        settleExportResult(target, pending, StandardTestDispatcher(testScheduler)) { lostExports++ }
    }

    @Test
    fun `a document that arrives with no pending payload is never written`() = runTest {
        val target = FakeExportTarget { ExportWrite.Saved }

        settle(target, pending = null)

        assertEquals(1, lostExports)
        assertEquals(listOf("deleteIfEmpty"), target.calls)
    }

    @Test
    fun `a cancelled picker with no pending payload stays silent`() = runTest {
        settle(target = null, pending = null)

        assertEquals(0, lostExports)
    }

    @Test
    fun `a cancelled picker says so to who asked`() = runTest {
        settle(target = null, pending = pending)

        assertEquals(listOf(FileSaveResult.Cancelled), results)
    }

    @Test
    fun `each write leaves no file that only looks like a copy`() = runTest {
        val callsByWrite: Map<ExportWrite, List<String>> = mapOf(
            ExportWrite.Saved to listOf("write"),
            ExportWrite.NeverOpened to listOf("write", "deleteIfEmpty"),
            ExportWrite.Incomplete to listOf("write", "delete"),
        )

        for ((outcome: ExportWrite, calls: List<String>) in callsByWrite) {
            val target = FakeExportTarget { outcome }
            settle(target, pending)
            assertEquals(calls, target.calls)
        }

        assertEquals(listOf(FileSaveResult.Saved, FileSaveResult.Failed, FileSaveResult.Incomplete), results)
        assertEquals(0, lostExports)
    }

    @Test
    fun `the write runs on the io dispatcher and the result returns to the caller`() = runTest {
        val writeThreads: MutableList<String> = mutableListOf()
        val resultThreads: MutableList<String> = mutableListOf()
        val callerThread: String = Thread.currentThread().name
        val target = FakeExportTarget {
            writeThreads += Thread.currentThread().name
            ExportWrite.Saved
        }

        ioProbe().use { io ->
            settleExportResult(
                target = target,
                pending = PendingExport(json = "{}", onResult = { resultThreads += Thread.currentThread().name }),
                io = io,
                notifyLostExport = {},
            )
        }

        assertEquals(listOf(IO_PROBE_THREAD), writeThreads)
        assertEquals(listOf(callerThread), resultThreads)
    }

    @Test
    fun `a host torn down mid-write still reports the saved export`() = runTest {
        val writeStarted: CompletableDeferred<Unit> = CompletableDeferred()
        val writeReleased = CountDownLatch(1)
        val target = FakeExportTarget {
            writeStarted.complete(Unit)
            writeReleased.await()
            ExportWrite.Saved
        }

        ioProbe().use { io ->
            val host: Job = launch { settleExportResult(target, pending, io, notifyLostExport = {}) }
            writeStarted.await()
            host.cancel()
            writeReleased.countDown()
            host.join()
        }

        assertEquals(listOf(FileSaveResult.Saved), results)
    }
}
