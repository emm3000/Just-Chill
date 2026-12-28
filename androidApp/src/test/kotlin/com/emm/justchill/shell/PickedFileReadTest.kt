package com.emm.justchill.shell

import com.emm.justchill.core.ui.navigation.PickedFile
import java.io.IOException
import java.io.InputStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

private const val LIMIT: Int = 20_000

class PickedFileReadTest {

    @Test
    fun `a file is read whole with its accents`() {
        val text: String = "Menú de la niña ".repeat(1_000)

        assertEquals(text, assertIs<PickedFile.Text>(readPickedFile { text.byteInputStream() }).content)
    }

    @Test
    fun `a file up to the limit is read`() {
        assertEquals(LIMIT, assertIs<PickedFile.Text>(readBytes(LIMIT)).content.length)
        assertEquals(PickedFile.TooLarge, readBytes(LIMIT + 1))
    }

    @Test
    fun `a file larger than the memory is too large`() {
        assertEquals(PickedFile.TooLarge, readPickedFile { throw OutOfMemoryError() })
    }

    @Test
    fun `a provider with no file is unreadable`() {
        assertEquals(PickedFile.Unreadable, readPickedFile { null })
        assertEquals(PickedFile.Unreadable, readPickedFile { throw IOException("not downloaded") })
        assertEquals(PickedFile.Unreadable, readPickedFile { throw SecurityException("permission gone") })
    }

    @Test
    fun `a download cut halfway is unreadable`() {
        val cut: InputStream = object : InputStream() {
            override fun read(): Int = throw IOException("offline")
        }

        assertEquals(PickedFile.Unreadable, readPickedFile { cut })
    }

    private fun readBytes(size: Int): PickedFile =
        readPickedFile(largestBytes = LIMIT) { "x".repeat(size).byteInputStream() }
}
