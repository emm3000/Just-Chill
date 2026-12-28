package com.emm.justchill.shell

import android.system.ErrnoException
import android.system.OsConstants
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

private const val COPY: String = """{"from":"phone"}"""

@RunWith(RobolectricTestRunner::class)
class ExportWriteTest {

    @get:Rule
    val folder: TemporaryFolder = TemporaryFolder()

    @Test
    fun `a disk that turns out full once the copy is written is not a saved copy`() {
        assertEquals(ExportWrite.Incomplete, writeWithSyncEndingIn(OsConstants.ENOSPC))
        assertEquals(ExportWrite.Incomplete, writeWithSyncEndingIn(OsConstants.EIO))
    }

    @Test
    fun `a provider that has no way to sync still saves the copy`() {
        assertEquals(ExportWrite.Saved, writeWithSyncEndingIn(OsConstants.EINVAL))
        assertEquals(ExportWrite.Saved, writeWithSyncEndingIn(OsConstants.ENOSYS))
        assertEquals(ExportWrite.Saved, writeWithSyncEndingIn(OsConstants.EOPNOTSUPP))
    }

    @Test
    fun `the disk is asked once the whole copy is in the file`() {
        val document: File = folder.newFile()
        val textsAtSync: MutableList<String> = mutableListOf()

        val outcome: ExportWrite = writeWhole(COPY, sync = { textsAtSync += document.readText() }) {
            document.outputStream()
        }

        assertEquals(ExportWrite.Saved, outcome)
        assertEquals(listOf(COPY), textsAtSync)
    }

    @Test
    fun `a stream with no file behind it is saved without asking the disk`() {
        val target = ByteArrayOutputStream()

        val outcome: ExportWrite = writeWhole(COPY, sync = { error("there is no file to sync") }) { target }

        assertEquals(ExportWrite.Saved, outcome)
        assertEquals(COPY, target.toString(Charsets.UTF_8.name()))
    }

    private fun writeWithSyncEndingIn(errno: Int): ExportWrite {
        val document: File = folder.newFile()
        return writeWhole(COPY, sync = { throw ErrnoException("fsync", errno) }) { document.outputStream() }
    }
}
