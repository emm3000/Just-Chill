package com.emm.justchill.feature.transaction.split

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.testing.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LeavingTheSplitTest {

    private val dispatcher: TestDispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule: MainDispatcherRule = MainDispatcherRule(dispatcher)

    private val ledger: SplitLedger = SplitLedger()
    private val effects: MutableList<SplitSpendEffect> = mutableListOf()
    private val left: List<SplitSpendEffect> = listOf(SplitSpendEffect.NavigateBack)

    @Test
    fun `back asks once somebody was added`() = runTest(dispatcher) {
        val vm: SplitSpendViewModel = openedPage()
        vm.type("Ana Torres")

        tell(vm, SplitSpendIntent.BackClicked(typedName = ""))

        assertTrue(vm.splitting.isAskingToLeave)
        assertEquals(emptyList(), effects)
    }

    @Test
    fun `back asks about a name that only the field has`() = runTest(dispatcher) {
        val vm: SplitSpendViewModel = openedPage()

        tell(vm, SplitSpendIntent.BackClicked(typedName = "María"))

        assertTrue(vm.splitting.isAskingToLeave)
        assertEquals(emptyList(), effects)
    }

    @Test
    fun `back with nobody added and a blank field leaves at once`() = runTest(dispatcher) {
        val vm: SplitSpendViewModel = openedPage()

        tell(vm, SplitSpendIntent.BackClicked(typedName = "  "))

        assertEquals(left, effects)
    }

    @Test
    fun `back leaves at once when everybody added was removed`() = runTest(dispatcher) {
        val vm: SplitSpendViewModel = openedPage()
        vm.type("Ana Torres")
        vm.onIntent(SplitSpendIntent.PersonRemoved("Ana Torres"))

        tell(vm, SplitSpendIntent.BackClicked(typedName = ""))

        assertEquals(left, effects)
    }

    @Test
    fun `back leaves a page that is loading`() = runTest(dispatcher) {
        val vm: SplitSpendViewModel = ledger.openPage()
        vm.onIntent(SplitSpendIntent.BackClicked(typedName = ""))
        assertEquals<SplitSpendPage>(SplitSpendPage.Loading, vm.state.value.page)

        collectEffects(vm)

        assertEquals(left, effects)
    }

    @Test
    fun `back leaves a page that could not be read`() = runTest(dispatcher) {
        ledger.arePeopleReadable = false
        val vm: SplitSpendViewModel = openedPage()
        advanceUntilIdle()
        assertEquals<SplitSpendPage>(SplitSpendPage.Unreadable, vm.state.value.page)

        tell(vm, SplitSpendIntent.BackClicked(typedName = ""))

        assertEquals(left, effects)
    }

    @Test
    fun `back leaves a page whose spend is gone`() = runTest(dispatcher) {
        ledger.spend = null
        val vm: SplitSpendViewModel = openedPage()
        effects.clear()

        tell(vm, SplitSpendIntent.BackClicked(typedName = ""))

        assertEquals(left, effects)
    }

    @Test
    fun `back does nothing while the split is being saved`() = runTest(dispatcher) {
        val vm: SplitSpendViewModel = openedPage()
        vm.type("Ana Torres")
        ledger.writes.gate = CompletableDeferred()
        tell(vm, SplitSpendIntent.SaveClicked)
        val saving: SplitSpendPage.Splitting = vm.splitting

        tell(vm, SplitSpendIntent.BackClicked(typedName = ""))

        assertEquals(saving, vm.splitting)
        assertEquals(emptyList(), effects)
    }

    @Test
    fun `leaving without saving goes back once and writes nothing`() = runTest(dispatcher) {
        val vm: SplitSpendViewModel = openedPage()
        vm.type("Ana Torres")
        vm.onIntent(SplitSpendIntent.BackClicked(typedName = ""))

        repeat(2) { tell(vm, SplitSpendIntent.LeaveConfirmed) }

        assertEquals(left, effects)
        assertFalse(vm.splitting.isAskingToLeave)
        assertEquals(emptyList(), ledger.writes.written)
    }

    @Test
    fun `staying keeps the people, the shares and the name`() = runTest(dispatcher) {
        val vm: SplitSpendViewModel = openedPage()
        vm.type("Ana Torres", "Luis")
        vm.changeShare("Luis", cents = 1_000L)
        vm.typeName("María")
        val before: SplitSpendPage.Splitting = vm.splitting
        vm.onIntent(SplitSpendIntent.BackClicked(typedName = "María"))
        assertEquals(before.copy(isAskingToLeave = true), vm.splitting)

        tell(vm, SplitSpendIntent.LeaveDismissed)

        assertEquals(before, vm.splitting)
        assertEquals(emptyList(), effects)
    }

    @Test
    fun `nothing is saved while it asks`() = runTest(dispatcher) {
        val vm: SplitSpendViewModel = openedPage()
        vm.type("Ana Torres")
        vm.onIntent(SplitSpendIntent.BackClicked(typedName = ""))

        tell(vm, SplitSpendIntent.SaveClicked)

        assertEquals(emptyList(), ledger.writes.written)
    }

    @Test
    fun `the question stays when the spend is read again`() = runTest(dispatcher) {
        val vm: SplitSpendViewModel = openedPage()
        vm.type("Ana Torres")
        vm.onIntent(SplitSpendIntent.BackClicked(typedName = ""))

        ledger.spend = dinner.copy(amount = Money(6_000L))
        runCurrent()

        assertEquals(Money(6_000L), vm.splitting.spend.amount)
        assertTrue(vm.splitting.isAskingToLeave)
    }

    private fun TestScope.openedPage(): SplitSpendViewModel {
        val vm: SplitSpendViewModel = ledger.openPage()
        collectEffects(vm)
        return vm
    }

    private fun TestScope.collectEffects(vm: SplitSpendViewModel) {
        backgroundScope.launch { vm.effect.collect(effects::add) }
        runCurrent()
    }

    private fun TestScope.tell(vm: SplitSpendViewModel, intent: SplitSpendIntent) {
        vm.onIntent(intent)
        runCurrent()
    }
}
