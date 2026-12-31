package com.emm.justchill.core.backup.drive

import com.emm.justchill.core.domain.shared.error.DomainException
import org.junit.Test
import kotlin.experimental.xor
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

private const val GZIP_HEADER_BYTES: Int = 10
private const val GZIP_CHECK_BYTES: Int = 8

class CompressedTextTest {

    private val text: String = """{"schemaVersion":6,"accounts":[{"name":"Efectivo ñ"}]}""".repeat(20)
    private val compressed: ByteArray = text.compressed()

    @Test
    fun `what was compressed opens as it was, and takes less room`() {
        assertEquals(text, compressed.decompressed())
        assertTrue(compressed.size < text.length)
    }

    @Test
    fun `a copy that is cut at any byte does not open`() {
        compressed.indices.forEach { size: Int ->
            assertFailsWith<DomainException.SerializationError>("cut at $size") {
                compressed.copyOf(size).decompressed()
            }
        }
    }

    @Test
    fun `a copy with one bit of its content changed does not open`() {
        val byteWithThePadding: Int = compressed.size - GZIP_CHECK_BYTES - 1
        val bytesOfTheContent: List<Int> = (GZIP_HEADER_BYTES until compressed.size) - byteWithThePadding

        bytesOfTheContent.flatMap(::bitsOf).forEach { bit: Int ->
            assertFailsWith<DomainException.SerializationError>("bit $bit") { withBitChanged(bit).decompressed() }
        }
    }

    @Test
    fun `no changed bit makes a copy open with another content`() {
        val everyBit: List<Int> = compressed.indices.flatMap(::bitsOf)

        val opened: Set<String> = everyBit.mapNotNull { bit: Int -> openedOrNull(withBitChanged(bit)) }.toSet()

        assertEquals(setOf(text), opened)
    }

    private fun bitsOf(index: Int): List<Int> = List(Byte.SIZE_BITS) { bit: Int -> index * Byte.SIZE_BITS + bit }

    private fun openedOrNull(copy: ByteArray): String? = try {
        copy.decompressed()
    } catch (_: DomainException.SerializationError) {
        null
    }

    private fun withBitChanged(bit: Int): ByteArray = compressed.copyOf().also { copy: ByteArray ->
        val index: Int = bit / Byte.SIZE_BITS
        copy[index] = copy[index] xor (1 shl bit % Byte.SIZE_BITS).toByte()
    }
}
