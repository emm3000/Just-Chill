package com.emm.justchill.shell

import app.cash.sqldelight.db.SqlDriver
import com.emm.justchill.core.inMemorySqliteDriver
import com.emm.justchill.core.ledger.LedgerWrites
import com.emm.justchill.core.testing.HandRunDispatcher
import com.emm.justchill.feature.loan.LoansRoute
import com.emm.justchill.feature.transaction.AddTransactionRoute
import com.emm.justchill.feature.transaction.SeeTransactionRoute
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

class UndoNoticeLifeTest {

    private val driver: SqlDriver = inMemorySqliteDriver()
    private val ledgerWrites = LedgerWrites(driver)
    private var undone: Int = 0

    @After
    fun tearDown() {
        driver.close()
    }

    @Test
    fun `a notice is still up just before its 10 seconds`() = runTest {
        val life: UndoNoticeLife = life()
        val saved: UndoNotice = notice()

        life.showFromHome(saved)
        advanceTimeBy(JUST_UNDER_TEN_SECONDS)
        runCurrent()

        assertSame(saved, life.state.value?.notice)
    }

    @Test
    fun `a notice ends at its 10 seconds`() = runTest {
        val life: UndoNoticeLife = life()

        life.showFromHome(notice())
        assertNotNull(life.state.value)
        advanceTimeBy(10.seconds)
        runCurrent()

        assertNull(life.state.value)
    }

    @Test
    fun `a notice lasts as long as the accessibility setting asks for`() = runTest {
        val life: UndoNoticeLife = life()
        life.keepFor(30.seconds)

        life.showFromHome(notice())
        advanceTimeBy(29_999.milliseconds)
        runCurrent()
        assertNotNull(life.state.value)
        advanceTimeBy(1.milliseconds)
        runCurrent()

        assertNull(life.state.value)
    }

    @Test
    fun `hearing the same limit again does not give a notice more time`() = runTest {
        val life: UndoNoticeLife = life()
        life.showFromHome(notice())
        advanceTimeBy(6.seconds)

        life.keepFor(NOTICE_TIME)
        assertNotNull(life.state.value)
        advanceTimeBy(4.seconds)
        runCurrent()

        assertNull(life.state.value)
    }

    @Test
    fun `a notice without a time limit does not end by itself`() = runTest {
        val life: UndoNoticeLife = life()
        life.keepFor(Duration.INFINITE)

        life.showFromHome(notice())
        advanceTimeBy(5.hours)
        runCurrent()

        assertNotNull(life.state.value)
        life.end()
    }

    @Test
    fun `losing its time limit stops the clock of a notice that is up`() = runTest {
        val life: UndoNoticeLife = life()
        life.showFromHome(notice())
        advanceTimeBy(JUST_UNDER_TEN_SECONDS)

        life.keepFor(Duration.INFINITE)
        advanceTimeBy(5.hours)
        runCurrent()

        assertNotNull(life.state.value)
        life.end()
    }

    @Test
    fun `a notice that gets a time limit has the whole of it from then on`() = runTest {
        val life: UndoNoticeLife = life()
        life.keepFor(Duration.INFINITE)
        life.showFromHome(notice())
        advanceTimeBy(5.hours)

        life.keepFor(NOTICE_TIME)
        advanceTimeBy(JUST_UNDER_TEN_SECONDS)
        runCurrent()
        assertNotNull(life.state.value)
        advanceTimeBy(1.milliseconds)
        runCurrent()

        assertNull(life.state.value)
    }

    @Test
    fun `the time that passed while the phone slept counts when the app comes back`() = runTest {
        val clock = TestTimeSource()
        val life = UndoNoticeLife(backgroundScope, clock, ledgerWrites)
        life.showFromHome(notice())
        assertNotNull(life.state.value)
        clock += 10.seconds

        life.keepFor(NOTICE_TIME)

        assertNull(life.state.value)
    }

    @Test
    fun `an undo pressed once the time is over does not run`() = runTest {
        val clock = TestTimeSource()
        val life = UndoNoticeLife(backgroundScope, clock, ledgerWrites)
        val saved: UndoNotice = notice()
        life.showFromHome(saved)
        clock += 10.seconds

        life.undo(saved)
        runCurrent()

        assertEquals(0, undone)
        assertNull(life.state.value)
    }

    @Test
    fun `the last thing done takes the place of the notice before it`() = runTest {
        val life: UndoNoticeLife = life()
        val second: UndoNotice = notice()
        life.showFromHome(notice())

        life.showFromHome(second)

        assertSame(second, life.state.value?.notice)
        life.end()
    }

    @Test
    fun `a notice has its whole time when it takes the place of another`() = runTest {
        val life: UndoNoticeLife = life()
        life.showFromHome(notice())
        advanceTimeBy(6.seconds)
        val second: UndoNotice = notice()

        life.showFromHome(second)
        advanceTimeBy(JUST_UNDER_TEN_SECONDS)
        runCurrent()

        assertSame(second, life.state.value?.notice)
        life.end()
    }

    @Test
    fun `an undo pressed on a notice that was replaced does not run`() = runTest {
        val life: UndoNoticeLife = life()
        val first: UndoNotice = notice()
        life.showFromHome(first)
        life.showFromHome(UndoNotice("Guardaste S/ 9.00 en Ropa") { error("not the one pressed") })

        life.undo(first)
        runCurrent()

        assertEquals(0, undone)
        life.end()
    }

    @Test
    fun `another write to the ledger ends the notice`() = runTest {
        val life: UndoNoticeLife = life()
        life.showFromHome(notice())
        assertNotNull(life.state.value)

        writeToTheLedger()
        runCurrent()

        assertNull(life.state.value)
    }

    @Test
    fun `the writes made before a notice do not end it`() = runTest {
        val life: UndoNoticeLife = life()
        writeToTheLedger()

        life.showFromHome(notice())
        runCurrent()

        assertNotNull(life.state.value)
        life.end()
    }

    @Test
    fun `an undo pressed right after another write does not run`() = runTest {
        val life: UndoNoticeLife = life()
        val saved: UndoNotice = notice()
        life.showFromHome(saved)
        runCurrent()

        writeToTheLedger()
        life.undo(saved)
        runCurrent()

        assertEquals(0, undone)
    }

    @Test
    fun `a pad that opens ends the notice`() = runTest {
        val life: UndoNoticeLife = life()
        life.showFromHome(notice())
        assertNotNull(life.state.value)

        life.followTopRoute(PAD)

        assertNull(life.state.value)
    }

    @Test
    fun `any other page leaves the notice up`() = runTest {
        val life: UndoNoticeLife = life()
        life.showFromHome(notice())

        life.followTopRoute(LoansRoute)

        assertNotNull(life.state.value)
        life.end()
    }

    @Test
    fun `the pad that sent the notice does not end it by still being open`() = runTest {
        val life: UndoNoticeLife = life()
        life.show(notice(), sentFrom = PAD)

        life.followTopRoute(PAD)

        assertNotNull(life.state.value)
        life.end()
    }

    @Test
    fun `the pad that sent the notice ends it when it opens again`() = runTest {
        val life: UndoNoticeLife = life()
        life.show(notice(), sentFrom = PAD)
        life.followTopRoute(SeeTransactionRoute)
        assertNotNull(life.state.value)

        life.followTopRoute(PAD)

        assertNull(life.state.value)
    }

    @Test
    fun `two quick presses undo once`() = runTest {
        val life: UndoNoticeLife = life()
        val hold: CompletableDeferred<Unit> = CompletableDeferred()
        val saved: UndoNotice = notice { hold.await() }
        life.showFromHome(saved)

        life.undo(saved)
        life.undo(saved)
        runCurrent()
        hold.complete(Unit)
        runCurrent()

        assertEquals(1, undone)
    }

    @Test
    fun `a notice that was undone is gone`() = runTest {
        val life: UndoNoticeLife = life()
        val saved: UndoNotice = notice()
        life.showFromHome(saved)
        assertNotNull(life.state.value)

        life.undo(saved)
        runCurrent()

        assertNull(life.state.value)
    }

    @Test
    fun `the page that asks again opens once the undo is done`() = runTest {
        val life: UndoNoticeLife = life()
        val effects: List<UndoNoticeEffect> = record(life)
        val hold: CompletableDeferred<Unit> = CompletableDeferred()
        val saved: UndoNotice = notice(pageAfterUndo = PAD) { hold.await() }
        life.showFromHome(saved)

        life.undo(saved)
        runCurrent()
        assertTrue(effects.isEmpty())
        hold.complete(Unit)
        runCurrent()

        assertEquals(listOf<UndoNoticeEffect>(UndoNoticeEffect.OpenPage(PAD)), effects)
    }

    @Test
    fun `no page opens when there is none to ask again`() = runTest {
        val life: UndoNoticeLife = life()
        val effects: List<UndoNoticeEffect> = record(life)
        val deleted: UndoNotice = notice(pageAfterUndo = null)
        life.showFromHome(deleted)

        life.undo(deleted)
        runCurrent()

        assertEquals(1, undone)
        assertTrue(effects.isEmpty())
    }

    @Test
    fun `an undo that is running is not cut by the time of its notice`() = runTest {
        val life: UndoNoticeLife = life()
        val hold: CompletableDeferred<Unit> = CompletableDeferred()
        val effects: List<UndoNoticeEffect> = record(life)
        val saved: UndoNotice = notice(pageAfterUndo = PAD) { hold.await() }
        life.showFromHome(saved)
        advanceTimeBy(JUST_UNDER_TEN_SECONDS)

        life.undo(saved)
        advanceTimeBy(10.seconds)
        life.keepFor(NOTICE_TIME)
        assertSame(saved, life.state.value?.notice)
        hold.complete(Unit)
        runCurrent()

        assertEquals(listOf<UndoNoticeEffect>(UndoNoticeEffect.OpenPage(PAD)), effects)
    }

    @Test
    fun `a pad opened while the undo runs is not replaced by the page that asks again`() = runTest {
        val life: UndoNoticeLife = life()
        val effects: List<UndoNoticeEffect> = record(life)
        val hold: CompletableDeferred<Unit> = CompletableDeferred()
        val saved: UndoNotice = notice(pageAfterUndo = AddTransactionRoute()) { hold.await() }
        life.showFromHome(saved)
        life.undo(saved)

        life.followTopRoute(PAD)
        assertNull(life.state.value)
        hold.complete(Unit)
        runCurrent()

        assertEquals(1, undone)
        assertTrue(effects.isEmpty())
    }

    @Test
    fun `an undo that finishes late leaves the notice that took its place`() = runTest {
        val life: UndoNoticeLife = life()
        val hold: CompletableDeferred<Unit> = CompletableDeferred()
        val first: UndoNotice = notice {
            hold.await()
            writeToTheLedger()
        }
        val second: UndoNotice = notice()
        life.showFromHome(first)
        life.undo(first)
        life.showFromHome(second)

        hold.complete(Unit)
        runCurrent()

        assertEquals(1, undone)
        assertSame(second, life.state.value?.notice)
        life.end()
    }

    @Test
    fun `a failed undo is said in the notice that offered it`() = runTest {
        val life: UndoNoticeLife = life()
        val saved: UndoNotice = notice { error("the ledger is locked") }
        life.showFromHome(saved)

        life.undo(saved)
        runCurrent()

        assertEquals(UndoNoticeState(saved, UndoProgress.Failed), life.state.value)
        life.end()
    }

    @Test
    fun `a failed undo can be pressed again`() = runTest {
        val life: UndoNoticeLife = life()
        var isLocked: Boolean = true
        val saved: UndoNotice = notice { check(!isLocked) }
        life.showFromHome(saved)
        life.undo(saved)
        runCurrent()
        assertEquals(UndoProgress.Failed, life.state.value?.progress)

        isLocked = false
        life.undo(saved)
        runCurrent()

        assertEquals(2, undone)
        assertNull(life.state.value)
    }

    @Test
    fun `a failed undo has the whole time again`() = runTest {
        val life: UndoNoticeLife = life()
        val saved: UndoNotice = notice { error("the ledger is locked") }
        life.showFromHome(saved)
        advanceTimeBy(JUST_UNDER_TEN_SECONDS)
        life.undo(saved)

        advanceTimeBy(JUST_UNDER_TEN_SECONDS)
        runCurrent()
        assertNotNull(life.state.value)
        advanceTimeBy(1.milliseconds)
        runCurrent()

        assertNull(life.state.value)
    }

    @Test
    fun `the failure of an undo whose notice has ended is said without it`() = runTest {
        val life: UndoNoticeLife = life()
        val effects: List<UndoNoticeEffect> = record(life)
        val hold: CompletableDeferred<Unit> = CompletableDeferred()
        val saved: UndoNotice = notice { hold.await() }
        life.showFromHome(saved)
        life.undo(saved)
        life.followTopRoute(PAD)

        hold.completeExceptionally(IllegalStateException("the ledger is locked"))
        runCurrent()

        assertEquals(listOf<UndoNoticeEffect>(UndoNoticeEffect.SayUndoFailed), effects)
        assertNull(life.state.value)
    }

    @Test
    fun `an effect whose screen is recreated before it hears it waits for the next one`() = runTest {
        val life: UndoNoticeLife = life()
        val screen = HandRunDispatcher()
        val heardByTheFirst: MutableList<UndoNoticeEffect> = mutableListOf()
        val firstCollector: Job = launch(screen) { life.effect.collect(heardByTheFirst::add) }
        screen.runQueued()
        val saved: UndoNotice = notice(pageAfterUndo = PAD)
        life.showFromHome(saved)

        life.undo(saved)
        runCurrent()
        firstCollector.cancel()
        screen.runQueued()
        val effects: List<UndoNoticeEffect> = record(life)
        runCurrent()

        assertEquals(emptyList(), heardByTheFirst)
        assertEquals(listOf<UndoNoticeEffect>(UndoNoticeEffect.OpenPage(PAD)), effects)
    }

    @Test
    fun `a failed undo is not offered again once something else was written`() = runTest {
        val life: UndoNoticeLife = life()
        val effects: List<UndoNoticeEffect> = record(life)
        val hold: CompletableDeferred<Unit> = CompletableDeferred()
        val saved: UndoNotice = notice { hold.await() }
        life.showFromHome(saved)
        life.undo(saved)

        writeToTheLedger()
        hold.completeExceptionally(IllegalStateException("the ledger is locked"))
        runCurrent()

        assertNull(life.state.value)
        assertEquals(listOf<UndoNoticeEffect>(UndoNoticeEffect.SayUndoFailed), effects)
    }

    @Test
    fun `another write still ends a notice while the undo before it runs`() = runTest {
        val life: UndoNoticeLife = life()
        val hold: CompletableDeferred<Unit> = CompletableDeferred()
        val first: UndoNotice = notice { hold.await() }
        life.showFromHome(first)
        life.undo(first)
        life.showFromHome(notice())
        runCurrent()
        assertNotNull(life.state.value)

        writeToTheLedger()
        runCurrent()

        assertNull(life.state.value)
        hold.complete(Unit)
    }

    @Test
    fun `an undo that was cancelled with the screen it waited on has failed`() = runTest {
        val life: UndoNoticeLife = life()
        val workOfTheScreen: CompletableDeferred<Unit> = CompletableDeferred()
        val saved: UndoNotice = notice { workOfTheScreen.await() }
        life.showFromHome(saved)
        life.undo(saved)
        runCurrent()

        workOfTheScreen.cancel()
        runCurrent()

        assertEquals(UndoNoticeState(saved, UndoProgress.Failed), life.state.value)
        life.end()
    }

    private fun writeToTheLedger() {
        driver.notifyListeners("transactions")
    }

    private fun TestScope.life(): UndoNoticeLife = UndoNoticeLife(backgroundScope, testTimeSource, ledgerWrites)

    private fun UndoNoticeLife.showFromHome(notice: UndoNotice) {
        show(notice, sentFrom = SeeTransactionRoute)
    }

    private fun notice(pageAfterUndo: AddTransactionRoute? = null, work: suspend () -> Unit = {}): UndoNotice =
        UndoNotice(text = "Guardaste S/ 18.00 en Comida", pageAfterUndo = pageAfterUndo) {
            undone++
            work()
        }

    private fun TestScope.record(life: UndoNoticeLife): List<UndoNoticeEffect> {
        val effects: MutableList<UndoNoticeEffect> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { life.effect.collect(effects::add) }
        return effects
    }
}
