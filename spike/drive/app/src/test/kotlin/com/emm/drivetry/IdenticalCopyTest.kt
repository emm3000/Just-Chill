package com.emm.drivetry

import java.io.ByteArrayOutputStream
import java.util.zip.GZIPOutputStream
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Test

class IdenticalCopyTest {

    private val name = CopyName(phone = "Pixel", installation = "a1b2c3", writtenAt = 9, size = CopySize.YEAR, seed = 42)

    @Test
    fun `the copy read back under its own name is identical`() {
        assertEquals(Comparison.IDENTICAL, compare(CopyName.parse(name.fileName)!!, compressedCopy(name)))
    }

    @Test
    fun `a copy with other movements is different`() {
        assertEquals(Comparison.DIFFERENT, compare(name, compressedCopy(name.copy(seed = 43))))
    }

    @Test
    fun `a copy with one movement less is different`() {
        val shorter = ByteArrayOutputStream()
        GZIPOutputStream(shorter).use { it.write("{\"transactions\":[]}".toByteArray()) }

        assertEquals(Comparison.DIFFERENT, compare(name, shorter.toByteArray()))
    }

    @Test
    fun `a copy cut short or with a changed byte cannot be opened`() {
        val whole: ByteArray = compressedCopy(name)
        val changed: ByteArray = whole.copyOf().also { it[it.size - 6] = (it[it.size - 6] + 1).toByte() }

        assertEquals(Comparison.UNREADABLE, compare(name, whole.copyOf(whole.size / 2)))
        assertEquals(Comparison.UNREADABLE, compare(name, changed))
    }

    @Test
    fun `the two sizes are about 75 KB and 1 MB`() {
        assertTrue(compressedCopy(name).size in 70_000..80_000, "${compressedCopy(name).size}")
        val big: Int = compressedCopy(name.copy(size = CopySize.BIG)).size
        assertTrue(big in 950_000..1_100_000, "$big")
    }
}
