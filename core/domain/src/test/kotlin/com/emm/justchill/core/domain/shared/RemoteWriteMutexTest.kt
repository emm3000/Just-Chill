package com.emm.justchill.core.domain.shared

import com.emm.justchill.core.domain.shared.error.DomainException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class RemoteWriteMutexTest {

    private val remoteWriteMutex = RemoteWriteMutex()

    @Test
    fun `a holder that never returns fails the next caller instead of parking it forever`() = runTest {
        val stuck = CompletableDeferred<Unit>()
        val holder = launch { remoteWriteMutex.withLock { stuck.await() } }
        testScheduler.runCurrent()
        var blockRan = false

        assertFailsWith<DomainException.Busy> { remoteWriteMutex.withLock { blockRan = true } }

        assertFalse(blockRan, "the block must not run for a caller that never got the lock")
        stuck.complete(Unit)
        holder.join()
    }

    @Test
    fun `the timeout bounds the wait for the lock, never the work done while holding it`() = runTest {
        val heldFor = 10.minutes

        val elapsed: Long = remoteWriteMutex.withLock {
            val startedAt: Long = testScheduler.currentTime
            delay(heldFor)
            testScheduler.currentTime - startedAt
        }

        assertEquals(heldFor.inWholeMilliseconds, elapsed, "work under the lock must not be cut short")
    }

    @Test
    fun `a caller that timed out took nothing, so the lock frees when the holder returns`() = runTest {
        val stuck = CompletableDeferred<Unit>()
        val holder = launch { remoteWriteMutex.withLock { stuck.await() } }
        testScheduler.runCurrent()

        assertFailsWith<DomainException.Busy> { remoteWriteMutex.withLock { } }

        stuck.complete(Unit)
        holder.join()
        assertTrue(remoteWriteMutex.withLock { true }, "the lock must be free once the holder returns")
    }

    @Test
    fun `a block that throws still releases the lock`() = runTest {
        assertFailsWith<IllegalStateException> { remoteWriteMutex.withLock { error("boom") } }

        assertTrue(remoteWriteMutex.withLock { true }, "the lock must be free after a failed block")
    }

    @Suppress("InjectDispatcher")
    @Test
    fun `a release racing the deadline never leaves the lock held by the caller that gave up`() =
        runBlocking(Dispatchers.Default) {
            assertTrue(
                Runtime.getRuntime().availableProcessors() >= MIN_RACE_CORES,
                "this test needs $MIN_RACE_CORES cores to interleave a release with a deadline; " +
                    "on fewer it passes without ever sampling the race it exists to catch",
            )
            val waiterBusyCount = AtomicInteger(0)
            val waiterAcquiredCount = AtomicInteger(0)
            repeat(ROUNDS_THAT_SAMPLE_THE_LEAK) {
                val raced: List<RemoteWriteMutex> = List(RACE_WIDTH) { RemoteWriteMutex(RACE_TIMEOUT) }
                raced.flatMap { remoteWriteMutex ->
                    listOf(
                        launch {
                            try {
                                remoteWriteMutex.withLock { delay(RACE_TIMEOUT) }
                            } catch (ignored: DomainException.Busy) {
                            }
                        },
                        launch {
                            try {
                                remoteWriteMutex.withLock { }
                                waiterAcquiredCount.incrementAndGet()
                            } catch (ignored: DomainException.Busy) {
                                waiterBusyCount.incrementAndGet()
                            }
                        },
                    )
                }.joinAll()
                raced.forEach { remoteWriteMutex ->
                    assertTrue(remoteWriteMutex.isFree(), "a caller that gave up walked off holding the lock")
                }
            }
            assertTrue(
                waiterBusyCount.get() > 0,
                "no Busy was ever observed for the waiter across $ROUNDS_THAT_SAMPLE_THE_LEAK rounds — the deadline " +
                    "never landed before a release, so this test could not have caught a leaked lock",
            )
            assertTrue(
                waiterAcquiredCount.get() > 0,
                "no clean acquire was ever observed for the waiter across $ROUNDS_THAT_SAMPLE_THE_LEAK rounds — the " +
                    "release never landed before the deadline, so this test could not have caught a leaked lock",
            )
        }

    @Test
    fun `cancelling a waiting caller surfaces as cancellation and leaks no lock`() = runTest {
        val stuck = CompletableDeferred<Unit>()
        val holder = launch { remoteWriteMutex.withLock { stuck.await() } }
        testScheduler.runCurrent()
        var failure: DomainException? = null

        val waiter = launch {
            try {
                remoteWriteMutex.withLock { }
            } catch (e: DomainException) {
                failure = e
            }
        }
        testScheduler.runCurrent()
        waiter.cancelAndJoin()

        assertNull(failure, "cancellation must propagate as cancellation, got $failure")
        stuck.complete(Unit)
        holder.join()
        assertTrue(remoteWriteMutex.withLock { true }, "a cancelled waiter must not hold the lock")
    }

    @Suppress("InjectDispatcher")
    @Test
    fun `a cancellation racing the acquisition never leaves the lock held by the cancelled caller`() =
        runBlocking(Dispatchers.Default) {
            val cancelledCount = AtomicInteger(0)
            val acquiredCount = AtomicInteger(0)
            repeat(ROUNDS_THAT_SAMPLE_THE_LEAK) {
                val raced: List<RemoteWriteMutex> = List(RACE_WIDTH) { RemoteWriteMutex(UNREACHED_TIMEOUT) }
                raced.map { remoteWriteMutex ->
                    val caller: Job = launch { remoteWriteMutex.withLock { acquiredCount.incrementAndGet() } }
                    caller.invokeOnCompletion { cause -> if (cause != null) cancelledCount.incrementAndGet() }
                    launch { caller.cancelAndJoin() }
                }.joinAll()
                raced.forEach { remoteWriteMutex ->
                    assertTrue(remoteWriteMutex.isFree(), "a cancelled caller walked off holding the lock")
                }
            }
            assertTrue(cancelledCount.get() > 0, "no cancellation ever landed, so this test sampled no race")
            assertTrue(acquiredCount.get() > 0, "no caller ever got the lock, so this test sampled no race")
        }

    private companion object {
        val RACE_TIMEOUT = 2.milliseconds
        val UNREACHED_TIMEOUT: Duration = 1.seconds

        const val ROUNDS_THAT_SAMPLE_THE_LEAK: Int = 200
        const val RACE_WIDTH = 200
        const val MIN_RACE_CORES = 2
    }
}

private const val PROBES_OUTLASTING_ONE_PAUSE: Int = 50

private suspend fun RemoteWriteMutex.isFree(): Boolean {
    repeat(PROBES_OUTLASTING_ONE_PAUSE) { if (acquires()) return true }
    return false
}

private suspend fun RemoteWriteMutex.acquires(): Boolean = try {
    withLock { true }
} catch (ignored: DomainException.Busy) {
    false
}
