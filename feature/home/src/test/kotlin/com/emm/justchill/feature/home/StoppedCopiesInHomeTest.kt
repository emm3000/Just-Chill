package com.emm.justchill.feature.home

import com.emm.justchill.core.domain.shared.backup.StoppedCopies
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.testing.FakeMonthLedgerRepository
import com.emm.justchill.core.testing.FakeMonthlyLimits
import com.emm.justchill.core.testing.FakeTodayFlow
import com.emm.justchill.core.testing.MainDispatcherRule
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class StoppedCopiesInHomeTest {

    private val dispatcher: TestDispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule: MainDispatcherRule = MainDispatcherRule(dispatcher)

    private val ledger = FakeMonthLedgerRepository(spend(december(27), 1_200L))
    private val copies = CopiesOfThePhone()

    @Test
    fun `copies that have stopped are told as the page is drawn`() = runTest(dispatcher) {
        copies.leaveAChangeWaiting()

        assertEquals(StoppedCopies.ChangesWaiting, openHome().state.value.stoppedCopies)
    }

    @Test
    fun `an answer that arrives when the reader may be about to tap waits for the next visit`() = runTest(dispatcher) {
        copies.leaveAChangeWaiting()
        copies.readingTakes = 301.milliseconds
        val vm: HomeViewModel = openHome()
        assertIs<HomePage.Answered>(vm.state.value.page)
        assertNull(vm.state.value.stoppedCopies)

        copies.readingTakes = Duration.ZERO
        visit(vm)

        assertEquals(StoppedCopies.ChangesWaiting, vm.state.value.stoppedCopies)
    }

    @Test
    fun `an answer that arrives while the month is still being read is told`() = runTest(dispatcher) {
        ledger.isHeld.value = true
        copies.leaveAChangeWaiting()
        copies.readingTakes = 2.seconds

        assertEquals(StoppedCopies.ChangesWaiting, openHome().state.value.stoppedCopies)
    }

    @Test
    fun `a copy that goes up under the page takes the line away on the next visit`() = runTest(dispatcher) {
        copies.leaveAChangeWaiting()
        val vm: HomeViewModel = openHome()

        copies.copyEverything()
        advanceUntilIdle()
        assertEquals(StoppedCopies.ChangesWaiting, vm.state.value.stoppedCopies)
        visit(vm)

        assertNull(vm.state.value.stoppedCopies)
    }

    @Test
    fun `when the copies cannot be checked nothing is told and the month stays`() = runTest(dispatcher) {
        copies.leaveAChangeWaiting()
        val vm: HomeViewModel = openHome()

        copies.ledger.readFailure = DomainException.DatabaseReadError(IOException(), isDefect = false)
        visit(vm)

        assertNull(vm.state.value.stoppedCopies)
        assertIs<HomePage.Answered>(vm.state.value.page)
    }

    private fun TestScope.openHome(): HomeViewModel {
        val vm = HomeViewModel(
            monthLedgerRepository = ledger,
            monthlyLimitRepository = FakeMonthlyLimits(),
            limitOffer = HeldLimitOffer(),
            todayFlow = FakeTodayFlow(MutableStateFlow(december(27))),
            findStoppedCopies = copies.findStopped,
        )
        visit(vm)
        return vm
    }

    private fun TestScope.visit(vm: HomeViewModel) {
        vm.onIntent(HomeIntent.ScreenShown)
        advanceUntilIdle()
    }
}
