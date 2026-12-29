package com.emm.justchill.shell

import app.cash.sqldelight.db.SqlDriver
import com.emm.justchill.core.inMemorySqliteDriver
import com.emm.justchill.core.ledger.LedgerWrites
import com.emm.justchill.core.testing.HandRunDispatcher
import com.emm.justchill.feature.home.HomeRoute
import com.emm.justchill.feature.loan.LoansRoute
import com.emm.justchill.feature.transaction.AddTransactionRoute
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.testTimeSource
import org.junit.After
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource

private val PAD: AddTransactionRoute = AddTransactionRoute()
private val JUST_UNDER_TEN_SECONDS: Duration = 9_999.milliseconds

class UndoNoticeHolderTest {

    private val driver: SqlDriver = inMemorySqliteDriver()
    private val ledgerWrites = LedgerWrites(driver)
    private var undone: Int = 0

    @After
    fun tearDown() {
        driver.close()
    }

    @Test
    fun `a notice is still up just before its 10 seconds`() = runTest {
        val holder: UndoNoticeHolder = holder()
        val saved: UndoNotice = notice()

        holder.showFromHome(saved)
        advanceTimeBy(JUST_UNDER_TEN_SECONDS)
        runCurrent()

        assertSame(saved, holder.state.value?.notice)
    }

    @Test
    fun `a notice ends at its 10 seconds`() = runTest {
        val holder: UndoNoticeHolder = holder()

        holder.showFromHome(notice())
        assertNotNull(holder.state.value)
        advanceTimeBy(10.seconds)
        runCurrent()

        assertNull(holder.state.value)
    }

    @Test
    fun `a notice lasts as long as the accessibility setting asks for`() = runTest {
        val holder: UndoNoticeHolder = holder()
        holder.keepFor(30.seconds)

        holder.showFromHome(notice())
        advanceTimeBy(29_999.milliseconds)
        runCurrent()
        assertNotNull(holder.state.value)
        advanceTimeBy(1.milliseconds)
        runCurrent()

        assertNull(holder.state.value)
    }

    @Test
    fun `hearing the same limit again does not give a notice more time`() = runTest {
        val holder: UndoNoticeHolder = holder()
        holder.showFromHome(notice())
        advanceTimeBy(6.seconds)

        holder.keepFor(NOTICE_TIME)
        assertNotNull(holder.state.value)
        advanceTimeBy(4.seconds)
        runCurrent()

        assertNull(holder.state.value)
    }

    @Test
    fun `a notice without a time limit does not end by itself`() = runTest {
        val holder: UndoNoticeHolder = holder()
        holder.keepFor(Duration.INFINITE)

        holder.showFromHome(notice())
        advanceTimeBy(5.hours)
        runCurrent()

        assertNotNull(holder.state.value)
        holder.end()
    }

    @Test
    fun `losing its time limit stops the clock of a notice that is up`() = runTest {
        val holder: UndoNoticeHolder = holder()
        holder.showFromHome(notice())
        advanceTimeBy(JUST_UNDER_TEN_SECONDS)

        holder.keepFor(Duration.INFINITE)
        advanceTimeBy(5.hours)
        runCurrent()

        assertNotNull(holder.state.value)
        holder.end()
    }

    @Test
    fun `a notice that gets a time limit has the whole of it from then on`() = runTest {
        val holder: UndoNoticeHolder = holder()
        holder.keepFor(Duration.INFINITE)
        holder.showFromHome(notice())
        advanceTimeBy(5.hours)

        holder.keepFor(NOTICE_TIME)
        advanceTimeBy(JUST_UNDER_TEN_SECONDS)
        runCurrent()
        assertNotNull(holder.state.value)
        advanceTimeBy(1.milliseconds)
        runCurrent()

        assertNull(holder.state.value)
    }

    @Test
    fun `the time that passed while the phone slept counts when the app comes back`() = runTest {
        val clock = TestTimeSource()
        val holder = UndoNoticeHolder(backgroundScope, clock, ledgerWrites)
        holder.showFromHome(notice())
        assertNotNull(holder.state.value)
        clock += 10.seconds

        holder.keepFor(NOTICE_TIME)

        assertNull(holder.state.value)
    }

    @Test
    fun `an undo pressed once the time is over does not run`() = runTest {
        val clock = TestTimeSource()
        val holder = UndoNoticeHolder(backgroundScope, clock, ledgerWrites)
        val saved: UndoNotice = notice()
        holder.showFromHome(saved)
        clock += 10.seconds

        holder.undo(saved)
        runCurrent()

        assertEquals(0, undone)
        assertNull(holder.state.value)
    }

    @Test
    fun `the last thing done takes the place of the notice before it`() = runTest {
        val holder: UndoNoticeHolder = holder()
        val second: UndoNotice = notice()
        holder.showFromHome(notice())

        holder.showFromHome(second)

        assertSame(second, holder.state.value?.notice)
        holder.end()
    }

    @Test
    fun `a notice has its whole time when it takes the place of another`() = runTest {
        val holder: UndoNoticeHolder = holder()
        holder.showFromHome(notice())
        advanceTimeBy(6.seconds)
        val second: UndoNotice = notice()

        holder.showFromHome(second)
        advanceTimeBy(JUST_UNDER_TEN_SECONDS)
        runCurrent()

        assertSame(second, holder.state.value?.notice)
        holder.end()
    }

    @Test
    fun `an undo pressed on a notice that was replaced does not run`() = runTest {
        val holder: UndoNoticeHolder = holder()
        val first: UndoNotice = notice()
        holder.showFromHome(first)
        holder.showFromHome(UndoNotice("Guardaste S/ 9.00 en Ropa") { error("not the one pressed") })

        holder.undo(first)
        runCurrent()

        assertEquals(0, undone)
        holder.end()
    }

    @Test
    fun `another write to the ledger ends the notice`() = runTest {
        val holder: UndoNoticeHolder = holder()
        holder.showFromHome(notice())
        assertNotNull(holder.state.value)

        writeToTheLedger()
        runCurrent()

        assertNull(holder.state.value)
    }

    @Test
    fun `the writes made before a notice do not end it`() = runTest {
        val holder: UndoNoticeHolder = holder()
        writeToTheLedger()

        holder.showFromHome(notice())
        runCurrent()

        assertNotNull(holder.state.value)
        holder.end()
    }

    @Test
    fun `an undo pressed right after another write does not run`() = runTest {
        val holder: UndoNoticeHolder = holder()
        val saved: UndoNotice = notice()
        holder.showFromHome(saved)
        runCurrent()

        writeToTheLedger()
        holder.undo(saved)
        runCurrent()

        assertEquals(0, undone)
    }

    @Test
    fun `a pad that opens ends the notice`() = runTest {
        val holder: UndoNoticeHolder = holder()
        holder.showFromHome(notice())
        assertNotNull(holder.state.value)

        holder.followTopRoute(PAD)

        assertNull(holder.state.value)
    }

    @Test
    fun `any other page leaves the notice up`() = runTest {
        val holder: UndoNoticeHolder = holder()
        holder.showFromHome(notice())

        holder.followTopRoute(LoansRoute)

        assertNotNull(holder.state.value)
        holder.end()
    }

    @Test
    fun `the pad that sent the notice does not end it by still being open`() = runTest {
        val holder: UndoNoticeHolder = holder()
        holder.show(notice(), sentFrom = PAD)

        holder.followTopRoute(PAD)

        assertNotNull(holder.state.value)
        holder.end()
    }

    @Test
    fun `the pad that sent the notice ends it when it opens again`() = runTest {
        val holder: UndoNoticeHolder = holder()
        holder.show(notice(), sentFrom = PAD)
        holder.followTopRoute(HomeRoute)
        assertNotNull(holder.state.value)

        holder.followTopRoute(PAD)

        assertNull(holder.state.value)
    }

    @Test
    fun `two quick presses undo once`() = runTest {
        val holder: UndoNoticeHolder = holder()
        val hold: CompletableDeferred<Unit> = CompletableDeferred()
        val saved: UndoNotice = notice { hold.await() }
        holder.showFromHome(saved)

        holder.undo(saved)
        holder.undo(saved)
        runCurrent()
        hold.complete(Unit)
        runCurrent()

        assertEquals(1, undone)
    }

    @Test
    fun `a notice that was undone is gone`() = runTest {
        val holder: UndoNoticeHolder = holder()
        val saved: UndoNotice = notice()
        holder.showFromHome(saved)
        assertNotNull(holder.state.value)

        holder.undo(saved)
        runCurrent()

        assertNull(holder.state.value)
    }

    @Test
    fun `the page that asks again opens once the undo is done`() = runTest {
        val holder: UndoNoticeHolder = holder()
        val effects: List<UndoNoticeEffect> = record(holder)
        val hold: CompletableDeferred<Unit> = CompletableDeferred()
        val saved: UndoNotice = notice(pageAfterUndo = PAD) { hold.await() }
        holder.showFromHome(saved)

        holder.undo(saved)
        runCurrent()
        assertTrue(effects.isEmpty())
        hold.complete(Unit)
        runCurrent()

        assertEquals(listOf<UndoNoticeEffect>(UndoNoticeEffect.OpenPage(PAD)), effects)
    }

    @Test
    fun `no page opens when there is none to ask again`() = runTest {
        val holder: UndoNoticeHolder = holder()
        val effects: List<UndoNoticeEffect> = record(holder)
        val deleted: UndoNotice = notice(pageAfterUndo = null)
        holder.showFromHome(deleted)

        holder.undo(deleted)
        runCurrent()

        assertEquals(1, undone)
        assertTrue(effects.isEmpty())
    }

    @Test
    fun `an undo that is running is not cut by the time of its notice`() = runTest {
        val holder: UndoNoticeHolder = holder()
        val hold: CompletableDeferred<Unit> = CompletableDeferred()
        val effects: List<UndoNoticeEffect> = record(holder)
        val saved: UndoNotice = notice(pageAfterUndo = PAD) { hold.await() }
        holder.showFromHome(saved)
        advanceTimeBy(JUST_UNDER_TEN_SECONDS)

        holder.undo(saved)
        advanceTimeBy(10.seconds)
        holder.keepFor(NOTICE_TIME)
        assertSame(saved, holder.state.value?.notice)
        hold.complete(Unit)
        runCurrent()

        assertEquals(listOf<UndoNoticeEffect>(UndoNoticeEffect.OpenPage(PAD)), effects)
    }

    @Test
    fun `a pad opened while the undo runs is not replaced by the page that asks again`() = runTest {
        val holder: UndoNoticeHolder = holder()
        val effects: List<UndoNoticeEffect> = record(holder)
        val hold: CompletableDeferred<Unit> = CompletableDeferred()
        val saved: UndoNotice = notice(pageAfterUndo = AddTransactionRoute()) { hold.await() }
        holder.showFromHome(saved)
        holder.undo(saved)

        holder.followTopRoute(PAD)
        assertNull(holder.state.value)
        hold.complete(Unit)
        runCurrent()

        assertEquals(1, undone)
        assertTrue(effects.isEmpty())
    }

    @Test
    fun `an undo that finishes late leaves the notice that took its place`() = runTest {
        val holder: UndoNoticeHolder = holder()
        val hold: CompletableDeferred<Unit> = CompletableDeferred()
        val first: UndoNotice = notice {
            hold.await()
            writeToTheLedger()
        }
        val second: UndoNotice = notice()
        holder.showFromHome(first)
        holder.undo(first)
        holder.showFromHome(second)

        hold.complete(Unit)
        runCurrent()

        assertEquals(1, undone)
        assertSame(second, holder.state.value?.notice)
        holder.end()
    }

    @Test
    fun `a failed undo is said in the notice that offered it`() = runTest {
        val holder: UndoNoticeHolder = holder()
        val saved: UndoNotice = notice { error("the ledger is locked") }
        holder.showFromHome(saved)

        holder.undo(saved)
        runCurrent()

        assertEquals(UndoNoticeState(saved, UndoProgress.Failed), holder.state.value)
        holder.end()
    }

    @Test
    fun `a failed undo can be pressed again`() = runTest {
        val holder: UndoNoticeHolder = holder()
        var isLocked: Boolean = true
        val saved: UndoNotice = notice { check(!isLocked) }
        holder.showFromHome(saved)
        holder.undo(saved)
        runCurrent()
        assertEquals(UndoProgress.Failed, holder.state.value?.progress)

        isLocked = false
        holder.undo(saved)
        runCurrent()

        assertEquals(2, undone)
        assertNull(holder.state.value)
    }

    @Test
    fun `a failed undo has the whole time again`() = runTest {
        val holder: UndoNoticeHolder = holder()
        val saved: UndoNotice = notice { error("the ledger is locked") }
        holder.showFromHome(saved)
        advanceTimeBy(JUST_UNDER_TEN_SECONDS)
        holder.undo(saved)

        advanceTimeBy(JUST_UNDER_TEN_SECONDS)
        runCurrent()
        assertNotNull(holder.state.value)
        advanceTimeBy(1.milliseconds)
        runCurrent()

        assertNull(holder.state.value)
    }

    @Test
    fun `the failure of an undo whose notice has ended is said without it`() = runTest {
        val holder: UndoNoticeHolder = holder()
        val effects: List<UndoNoticeEffect> = record(holder)
        val hold: CompletableDeferred<Unit> = CompletableDeferred()
        val saved: UndoNotice = notice { hold.await() }
        holder.showFromHome(saved)
        holder.undo(saved)
        holder.followTopRoute(PAD)

        hold.completeExceptionally(IllegalStateException("the ledger is locked"))
        runCurrent()

        assertEquals(listOf<UndoNoticeEffect>(UndoNoticeEffect.SayUndoFailed), effects)
        assertNull(holder.state.value)
    }

    @Test
    fun `an effect whose screen is recreated before it hears it waits for the next one`() = runTest {
        val holder: UndoNoticeHolder = holder()
        val screen = HandRunDispatcher()
        val heardByTheFirst: MutableList<UndoNoticeEffect> = mutableListOf()
        val firstCollector: Job = launch(screen) { holder.effect.collect(heardByTheFirst::add) }
        screen.runQueued()
        val saved: UndoNotice = notice(pageAfterUndo = PAD)
        holder.showFromHome(saved)

        holder.undo(saved)
        runCurrent()
        firstCollector.cancel()
        screen.runQueued()
        val effects: List<UndoNoticeEffect> = record(holder)
        runCurrent()

        assertEquals(emptyList(), heardByTheFirst)
        assertEquals(listOf<UndoNoticeEffect>(UndoNoticeEffect.OpenPage(PAD)), effects)
    }

    @Test
    fun `a failed undo is not offered again once something else was written`() = runTest {
        val holder: UndoNoticeHolder = holder()
        val effects: List<UndoNoticeEffect> = record(holder)
        val hold: CompletableDeferred<Unit> = CompletableDeferred()
        val saved: UndoNotice = notice { hold.await() }
        holder.showFromHome(saved)
        holder.undo(saved)

        writeToTheLedger()
        hold.completeExceptionally(IllegalStateException("the ledger is locked"))
        runCurrent()

        assertNull(holder.state.value)
        assertEquals(listOf<UndoNoticeEffect>(UndoNoticeEffect.SayUndoFailed), effects)
    }

    @Test
    fun `another write still ends a notice while the undo before it runs`() = runTest {
        val holder: UndoNoticeHolder = holder()
        val hold: CompletableDeferred<Unit> = CompletableDeferred()
        val first: UndoNotice = notice { hold.await() }
        holder.showFromHome(first)
        holder.undo(first)
        holder.showFromHome(notice())
        runCurrent()
        assertNotNull(holder.state.value)

        writeToTheLedger()
        runCurrent()

        assertNull(holder.state.value)
        hold.complete(Unit)
    }

    @Test
    fun `an undo that was cancelled with the screen it waited on has failed`() = runTest {
        val holder: UndoNoticeHolder = holder()
        val workOfTheScreen: CompletableDeferred<Unit> = CompletableDeferred()
        val saved: UndoNotice = notice { workOfTheScreen.await() }
        holder.showFromHome(saved)
        holder.undo(saved)
        runCurrent()

        workOfTheScreen.cancel()
        runCurrent()

        assertEquals(UndoNoticeState(saved, UndoProgress.Failed), holder.state.value)
        holder.end()
    }

    private fun writeToTheLedger() {
        driver.notifyListeners("transactions")
    }

    private fun TestScope.holder(): UndoNoticeHolder = UndoNoticeHolder(backgroundScope, testTimeSource, ledgerWrites)

    private fun UndoNoticeHolder.showFromHome(notice: UndoNotice) {
        show(notice, sentFrom = HomeRoute)
    }

    private fun notice(pageAfterUndo: AddTransactionRoute? = null, work: suspend () -> Unit = {}): UndoNotice =
        UndoNotice(text = "Guardaste S/ 18.00 en Comida", pageAfterUndo = pageAfterUndo) {
            undone++
            work()
        }

    private fun TestScope.record(holder: UndoNoticeHolder): List<UndoNoticeEffect> {
        val effects: MutableList<UndoNoticeEffect> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { holder.effect.collect(effects::add) }
        return effects
    }
}
