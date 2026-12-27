package com.emm.justchill.shell

import java.io.IOException
import java.io.OutputStream
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

internal class HeldWrite(private val target: OutputStream) : OutputStream() {

    private val halfWritten: CountDownLatch = CountDownLatch(1)
    private val broken: CountDownLatch = CountDownLatch(1)

    override fun write(byte: Int) {
        write(byteArrayOf(byte.toByte()), 0, 1)
    }

    override fun write(bytes: ByteArray, offset: Int, length: Int) {
        target.write(bytes, offset, length / 2)
        halfWritten.countDown()
        check(broken.await(WRITE_TIMEOUT_SECONDS, TimeUnit.SECONDS)) { "The test never broke the write" }
        throw IOException("The storage ran out of room")
    }

    override fun close() {
        target.close()
    }

    fun awaitHalf() {
        check(halfWritten.await(WRITE_TIMEOUT_SECONDS, TimeUnit.SECONDS)) { "The write never started" }
    }

    fun breakIt() {
        broken.countDown()
    }

    private companion object {
        const val WRITE_TIMEOUT_SECONDS: Long = 10L
    }
}
