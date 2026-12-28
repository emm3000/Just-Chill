package com.emm.justchill.shell

import android.net.Uri
import java.io.FilterInputStream
import java.io.InputStream
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Semaphore
import java.util.concurrent.TimeUnit

internal class HeldDocument(id: String, private val json: String?) {

    val uri: Uri = Uri.parse("content://cloud/$id")

    private val reader: CompletableFuture<Thread> = CompletableFuture()
    private val released: CountDownLatch = CountDownLatch(1)
    private val endedReads: Semaphore = Semaphore(0)

    fun open(): InputStream {
        reader.complete(Thread.currentThread())
        check(released.await(READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)) { "The test never let the read of $uri end" }
        if (json == null) endRead()
        val content: InputStream = checkNotNull(json) { "The provider lost $uri" }.byteInputStream()
        return object : FilterInputStream(content) {
            override fun close() {
                super.close()
                endRead()
            }
        }
    }

    fun awaitReadStart() {
        reader.get(READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
    }

    private fun endRead() {
        endedReads.release()
    }

    fun release() {
        released.countDown()
    }

    fun releaseAndAwaitItsReads(count: Int) {
        release()
        check(endedReads.tryAcquire(count, READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)) { "A read of $uri never ended" }
    }

    fun releaseAndAwaitItsThread() {
        release()
        val thread: Thread = reader.get(READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        thread.join(TimeUnit.SECONDS.toMillis(READ_TIMEOUT_SECONDS))
        check(!thread.isAlive) { "The read of $uri runs on a pooled thread, or never ended" }
    }

    private companion object {
        const val READ_TIMEOUT_SECONDS: Long = 10L
    }
}
