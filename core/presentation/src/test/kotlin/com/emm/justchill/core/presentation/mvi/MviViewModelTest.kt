package com.emm.justchill.core.presentation.mvi

import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.testing.MainDispatcherRule
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.Runnable
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import kotlin.coroutines.CoroutineContext
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertSame
import kotlin.test.assertTrue

class MviViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(StandardTestDispatcher())

    @Test
    fun `cancelling a launchSafe job does not emit an error effect`() = runTest {
        val viewModel = FunnelViewModel()
        val effects: List<TestEffect> = collectEffects(viewModel)

        val job: Job = viewModel.runSafe { awaitCancellation() }
        runCurrent()
        job.cancel()
        drainForegroundThenBackground()

        assertTrue(job.isCancelled, "the job must end cancelled")
        assertEquals(emptyList(), effects, "cancellation is not a failure: no effect may be emitted")
    }

    @Test
    fun `a domain exception in the block reaches onError untouched`() = runTest {
        val viewModel = FunnelViewModel()
        val effects: List<TestEffect> = collectEffects(viewModel)
        val failure = DomainException.NotFound("Transaction")

        viewModel.runSafe { throw failure }
        drainForegroundThenBackground()

        assertSame(failure, effects.single().error, "a DomainException must be handed over as-is")
    }

    @Test
    fun `a non-domain exception reaches onError wrapped as Unknown, preserving the cause`() = runTest {
        val viewModel = FunnelViewModel()
        val effects: List<TestEffect> = collectEffects(viewModel)
        val failure = IllegalStateException("boom")

        viewModel.runSafe { throw failure }
        drainForegroundThenBackground()

        val unknown: DomainException.Unknown = assertIs<DomainException.Unknown>(effects.single().error)
        assertSame(failure, unknown.cause, "the original throwable must survive as the cause")
    }

    @Test
    fun `a launchSafe failure whose onError returns null emits no effect`() = runTest {
        val viewModel = FunnelViewModel()
        val effects: List<TestEffect> = collectEffects(viewModel)

        val job: Job = viewModel.runSafeWithoutEffect { throw DomainException.NotFound("Account") }
        drainForegroundThenBackground()

        assertTrue(job.isCompleted, "the job must end once the failure is funnelled")
        assertEquals(emptyList(), effects, "a null from onError means the failure lives in state, not an effect")
    }

    @Test
    fun `cancelling a launchSafeIn collector does not emit an error effect`() = runTest {
        val viewModel = FunnelViewModel()
        val effects: List<TestEffect> = collectEffects(viewModel)

        val job: Job = viewModel.collectSafe(flow { awaitCancellation() })
        runCurrent()
        job.cancel()
        drainForegroundThenBackground()

        assertTrue(job.isCancelled, "the collector must end cancelled")
        assertEquals(emptyList(), effects, "cancellation is not a failure: no effect may be emitted")
    }

    @Test
    fun `a domain exception in the collected flow reaches onError untouched`() = runTest {
        val viewModel = FunnelViewModel()
        val effects: List<TestEffect> = collectEffects(viewModel)
        val failure = DomainException.NotFound("Loan")

        viewModel.collectSafe(flow { throw failure })
        drainForegroundThenBackground()

        assertSame(failure, effects.single().error, "a DomainException must be handed over as-is")
    }

    @Test
    fun `a collector that keeps failing is subscribed four times and reports once`() = runTest {
        val viewModel = FunnelViewModel()
        val effects: List<TestEffect> = collectEffects(viewModel)
        var subscriptions: Int = 0

        viewModel.collectSafe(
            flow {
                subscriptions++
                throw DomainException.DatabaseError(RuntimeException("database is locked"))
            },
        )
        drainForegroundThenBackground()

        assertEquals(4, subscriptions, "the policy is one attempt plus three retries")
        assertEquals(1, effects.size, "a failure episode is one snackbar, however many attempts it took")
    }

    @Test
    fun `a collector that fails once recovers on its retry, silently`() = runTest {
        val viewModel = FunnelViewModel()
        val effects: List<TestEffect> = collectEffects(viewModel)
        var subscriptions: Int = 0

        val job: Job = viewModel.collectSafe(
            flow {
                subscriptions++
                if (subscriptions == 1) throw DomainException.DatabaseError(RuntimeException("database is locked"))
                emit(Unit)
            },
        )
        drainForegroundThenBackground()

        assertEquals(2, subscriptions, "the retry must re-subscribe, and stop once it succeeds")
        assertEquals(emptyList(), effects, "a failure the retry absorbs never reaches the user")
        assertTrue(job.isCompleted, "the collector must end with the flow it recovered on")
    }

    @Test
    fun `a CancellationException raised inside the collected flow is neither retried nor reported`() = runTest {
        val viewModel = FunnelViewModel()
        val effects: List<TestEffect> = collectEffects(viewModel)
        var subscriptions: Int = 0

        val job: Job = viewModel.collectSafe(
            flow {
                subscriptions++
                throw CancellationException("upstream gave up")
            },
        )
        drainForegroundThenBackground()

        assertEquals(1, subscriptions, "cancellation is not a retryable failure")
        assertEquals(emptyList(), effects, "cancellation is not a failure: no effect may be emitted")
        assertTrue(job.isCancelled, "the collector must end cancelled")
    }

    @Test
    fun `a non-domain exception in the collected flow reaches onError wrapped as Unknown`() = runTest {
        val viewModel = FunnelViewModel()
        val effects: List<TestEffect> = collectEffects(viewModel)
        val failure = IllegalStateException("boom")

        viewModel.collectSafe(flow { throw failure })
        drainForegroundThenBackground()

        val unknown: DomainException.Unknown = assertIs<DomainException.Unknown>(effects.single().error)
        assertSame(failure, unknown.cause, "the original throwable must survive as the cause")
    }

    @Test
    fun `an effect whose collector is cancelled before it resumes waits for the next collector`() = runTest {
        val viewModel = FunnelViewModel()
        val failure = DomainException.NotFound("Transaction")
        val screen = HandRunDispatcher()
        val heardByTheFirst: MutableList<TestEffect> = mutableListOf<TestEffect>()
        val firstCollector: Job = launch(screen) {
            viewModel.effect.collect { heardByTheFirst += it }
        }
        screen.runQueued()

        viewModel.runSafe { throw failure }
        runCurrent()
        firstCollector.cancel()
        screen.runQueued()
        val effects: List<TestEffect> = collectEffects(viewModel)
        drainForegroundThenBackground()

        assertEquals(emptyList(), heardByTheFirst, "the first collector must be gone before it hears the effect")
        assertSame(failure, effects.singleOrNull()?.error, "the effect must reach the next collector, once")
    }

    private fun TestScope.collectEffects(viewModel: FunnelViewModel): List<TestEffect> {
        val effects: MutableList<TestEffect> = mutableListOf<TestEffect>()
        backgroundScope.launch { viewModel.effect.collect { effects += it } }
        runCurrent()
        return effects
    }

    private fun TestScope.drainForegroundThenBackground() {
        advanceUntilIdle()
        runCurrent()
    }
}

private object TestState : UiState

private object TestIntent : UiIntent

private class TestEffect(val error: DomainException) : UiEffect

private class HandRunDispatcher : CoroutineDispatcher() {

    private val queued: ArrayDeque<Runnable> = ArrayDeque<Runnable>()

    override fun dispatch(context: CoroutineContext, block: Runnable) {
        queued += block
    }

    fun runQueued() {
        while (queued.isNotEmpty()) queued.removeFirst().run()
    }
}

private class FunnelViewModel : MviViewModel<TestState, TestIntent, TestEffect>(TestState) {

    override fun onIntent(intent: TestIntent) = Unit

    fun runSafe(block: suspend () -> Unit): Job = launchSafe(onError = ::TestEffect, block = block)

    fun runSafeWithoutEffect(block: suspend () -> Unit): Job = launchSafe(onError = { null }, block = block)

    fun collectSafe(source: Flow<Unit>): Job = source.launchSafeIn(onError = ::TestEffect)
}
