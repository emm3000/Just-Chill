package com.emm.justchill.feature.home.limitpad

import com.emm.justchill.core.domain.limit.MonthlyLimit
import com.emm.justchill.core.domain.limit.RemoveMonthlyLimitUseCase
import com.emm.justchill.core.domain.limit.SetMonthlyLimitUseCase
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.presentation.amount.KeypadKey
import com.emm.justchill.core.testing.FakeMonthLedgerRepository
import com.emm.justchill.core.testing.FakeMonthlyLimits
import com.emm.justchill.core.testing.FakeTodayFlow
import com.emm.justchill.core.testing.MainDispatcherRule
import com.emm.justchill.feature.home.DECEMBER
import com.emm.justchill.feature.home.NOVEMBER
import com.emm.justchill.feature.home.december
import com.emm.justchill.feature.home.income
import com.emm.justchill.feature.home.november
import com.emm.justchill.feature.home.spend
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZone
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Clock
import kotlin.time.Instant

class LimitPadViewModelTest {

    private val dispatcher: TestDispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule: MainDispatcherRule = MainDispatcherRule(dispatcher)

    private val today: MutableStateFlow<LocalDate> = MutableStateFlow(december(27))
    private val limits = FakeMonthlyLimits()
    private val ledger: FakeMonthLedgerRepository = FakeMonthLedgerRepository(
        spend(november(27), 159_000L),
        income(november(15), 320_000L),
        spend(december(20), 200_000L),
    )
    private val clock: Clock = object : Clock {
        override fun now(): Instant = Instant.parse("2026-12-27T17:00:00Z")
    }

    @Test
    fun `a first limit starts with nothing typed`() = runTest(dispatcher) {
        assertEquals("", openPad().state.value.typed.text)
    }

    @Test
    fun `the limit in force is there to be changed`() = runTest(dispatcher) {
        limits.changes = listOf(MonthlyLimit(NOVEMBER, Money(180_000L)))

        assertEquals("1800", openPad().state.value.typed.text)
    }

    @Test
    fun `the pad tells what was spent in the month before`() = runTest(dispatcher) {
        assertEquals(LimitRead.Answered(DECEMBER, limit = null, spentMonthBefore = Money(159_000L)), readOf(openPad()))
    }

    @Test
    fun `an empty ledger has nothing spent in the month before`() = runTest(dispatcher) {
        ledger.transactions.value = emptyList()

        assertEquals(Money.Zero, readOf(openPad()).spentMonthBefore)
    }

    @Test
    fun `the limit typed is kept from the current month on`() = runTest(dispatcher) {
        val vm: LimitPadViewModel = openPad()

        use(vm, soles = "2500")

        assertEquals(listOf(MonthlyLimit(DECEMBER, Money(250_000L))), limits.changes)
    }

    @Test
    fun `a limit kept leaves the pad`() = runTest(dispatcher) {
        val vm: LimitPadViewModel = openPad()
        val effects: List<LimitPadEffect> = recordEffects(vm)

        use(vm, soles = "2500")

        assertEquals(listOf<LimitPadEffect>(LimitPadEffect.NavigateBack), effects)
    }

    @Test
    fun `a limit under what was already spent is kept`() = runTest(dispatcher) {
        val vm: LimitPadViewModel = openPad()

        use(vm, soles = "500")

        assertEquals(listOf(MonthlyLimit(DECEMBER, Money(50_000L))), limits.changes)
    }

    @Test
    fun `one sol is the smallest limit kept`() = runTest(dispatcher) {
        val vm: LimitPadViewModel = openPad()

        use(vm, soles = "1")

        assertEquals(listOf(MonthlyLimit(DECEMBER, Money(100L))), limits.changes)
    }

    @Test
    fun `seven digits are the largest limit kept`() = runTest(dispatcher) {
        val vm: LimitPadViewModel = openPad()

        use(vm, soles = "9999999")

        assertEquals(listOf(MonthlyLimit(DECEMBER, Money(999_999_900L))), limits.changes)
    }

    @Test
    fun `zero is refused`() = runTest(dispatcher) {
        val vm: LimitPadViewModel = openPad()

        use(vm, soles = "0")

        assertEquals(LimitAttempt.Refused, vm.state.value.attempt)
        assertEquals(emptyList(), limits.changes)
    }

    @Test
    fun `nothing typed is refused`() = runTest(dispatcher) {
        val vm: LimitPadViewModel = openPad()

        use(vm, soles = "")

        assertEquals(LimitAttempt.Refused, vm.state.value.attempt)
    }

    @Test
    fun `zero refused does not leave the pad`() = runTest(dispatcher) {
        val vm: LimitPadViewModel = openPad()
        val effects: List<LimitPadEffect> = recordEffects(vm)

        use(vm, soles = "0")

        assertEquals(emptyList(), effects)
    }

    @Test
    fun `zero refused twice is told twice`() = runTest(dispatcher) {
        val vm: LimitPadViewModel = openPad()

        use(vm, soles = "0")
        use(vm, soles = "")

        assertEquals(2, vm.state.value.attemptCount)
    }

    @Test
    fun `an amount typed answers the refusal`() = runTest(dispatcher) {
        val vm: LimitPadViewModel = openPad()
        use(vm, soles = "0")

        type(vm, soles = "5")

        assertEquals(LimitAttempt.None, vm.state.value.attempt)
    }

    @Test
    fun `another zero leaves the refusal`() = runTest(dispatcher) {
        val vm: LimitPadViewModel = openPad()
        use(vm, soles = "")

        type(vm, soles = "0")

        assertEquals(LimitAttempt.Refused, vm.state.value.attempt)
    }

    @Test
    fun `quitting the limit writes it at once`() = runTest(dispatcher) {
        limits.changes = listOf(MonthlyLimit(NOVEMBER, Money(180_000L)))
        val vm: LimitPadViewModel = openPad()

        remove(vm)

        assertEquals(
            listOf(MonthlyLimit(NOVEMBER, Money(180_000L)), MonthlyLimit(DECEMBER, amount = null)),
            limits.changes,
        )
    }

    @Test
    fun `quitting the limit leaves the pad`() = runTest(dispatcher) {
        limits.changes = listOf(MonthlyLimit(NOVEMBER, Money(180_000L)))
        val vm: LimitPadViewModel = openPad()
        val effects: List<LimitPadEffect> = recordEffects(vm)

        remove(vm)

        assertEquals(listOf<LimitPadEffect>(LimitPadEffect.NavigateBack), effects)
    }

    @Test
    fun `a limit that could not be saved keeps what was typed`() = runTest(dispatcher) {
        limits.refusal = brokenDatabase()
        val vm: LimitPadViewModel = openPad()

        use(vm, soles = "2500")

        assertEquals(LimitAttempt.Failed(LimitChange.Set), vm.state.value.attempt)
        assertEquals("2500", vm.state.value.typed.text)
    }

    @Test
    fun `a limit that could not be quitted says which change failed`() = runTest(dispatcher) {
        limits.changes = listOf(MonthlyLimit(NOVEMBER, Money(180_000L)))
        limits.refusal = brokenDatabase()
        val vm: LimitPadViewModel = openPad()

        remove(vm)

        assertEquals(LimitAttempt.Failed(LimitChange.Remove), vm.state.value.attempt)
    }

    @Test
    fun `a limit that could not be saved can be saved again`() = runTest(dispatcher) {
        limits.refusal = brokenDatabase()
        val vm: LimitPadViewModel = openPad()
        use(vm, soles = "2500")

        limits.refusal = null
        use(vm, soles = "")

        assertEquals(listOf(MonthlyLimit(DECEMBER, Money(250_000L))), limits.changes)
    }

    @Test
    fun `two quick taps write once`() = runTest(dispatcher) {
        limits.heldWrite = CompletableDeferred()
        val vm: LimitPadViewModel = openPad()

        use(vm, soles = "2500")
        vm.onIntent(LimitPadIntent.UseLimitClicked)
        remove(vm)

        assertEquals(1, limits.writes)
    }

    @Test
    fun `a key pressed while saving types nothing`() = runTest(dispatcher) {
        limits.heldWrite = CompletableDeferred()
        val vm: LimitPadViewModel = openPad()
        use(vm, soles = "2500")

        type(vm, soles = "9")

        assertEquals("2500", vm.state.value.typed.text)
    }

    @Test
    fun `a first limit saved does not turn the pad into the one that changes it`() = runTest(dispatcher) {
        val vm: LimitPadViewModel = openPad()

        use(vm, soles = "2500")

        assertEquals(1, limits.changes.size)
        assertEquals(null, readOf(vm).limit)
    }

    @Test
    fun `midnight moves the pad to the new month`() = runTest(dispatcher) {
        val vm: LimitPadViewModel = openPad()

        today.value = LocalDate(2027, Month.JANUARY, 1)
        advanceUntilIdle()

        assertEquals(YearMonth(2027, Month.JANUARY), readOf(vm).month)
    }

    @Test
    fun `midnight during a write that fails moves the pad to the new month`() = runTest(dispatcher) {
        val write: CompletableDeferred<Unit> = CompletableDeferred()
        limits.heldWrite = write
        limits.refusal = brokenDatabase()
        val vm: LimitPadViewModel = openPad()
        use(vm, soles = "2500")

        today.value = LocalDate(2027, Month.JANUARY, 1)
        advanceUntilIdle()
        write.complete(Unit)
        advanceUntilIdle()

        assertEquals(LimitAttempt.Failed(LimitChange.Set), vm.state.value.attempt)
        assertEquals(YearMonth(2027, Month.JANUARY), readOf(vm).month)
    }

    @Test
    fun `midnight keeps what was typed`() = runTest(dispatcher) {
        limits.changes = listOf(MonthlyLimit(NOVEMBER, Money(180_000L)))
        val vm: LimitPadViewModel = openPad()
        type(vm, soles = "5")

        today.value = LocalDate(2027, Month.JANUARY, 1)
        advanceUntilIdle()

        assertEquals(YearMonth(2027, Month.JANUARY), readOf(vm).month)
        assertEquals("18005", vm.state.value.typed.text)
    }

    @Test
    fun `a limit that could not be read shows the failure`() = runTest(dispatcher) {
        limits.isReadable = false

        assertEquals(LimitRead.Unreadable, openPad().state.value.read)
    }

    @Test
    fun `trying again reads the limit`() = runTest(dispatcher) {
        limits.changes = listOf(MonthlyLimit(NOVEMBER, Money(180_000L)))
        limits.isReadable = false
        val vm: LimitPadViewModel = openPad()

        limits.isReadable = true
        vm.onIntent(LimitPadIntent.RetryClicked)
        advanceUntilIdle()

        assertEquals(Money(180_000L), readOf(vm).limit)
        assertEquals("1800", vm.state.value.typed.text)
    }

    @Test
    fun `trying again goes back to loading until the limit is read`() = runTest(dispatcher) {
        limits.isReadable = false
        val vm: LimitPadViewModel = openPad()
        val reads: List<LimitRead> = recordReads(vm)

        limits.isReadable = true
        vm.onIntent(LimitPadIntent.RetryClicked)
        advanceUntilIdle()

        assertEquals(listOf(LimitRead.Unreadable, LimitRead.Loading, readOf(vm)), reads)
    }

    @Test
    fun `what was typed stays while the limit is read again`() = runTest(dispatcher) {
        limits.changes = listOf(MonthlyLimit(NOVEMBER, Money(180_000L)))
        val vm: LimitPadViewModel = openPad()
        type(vm, soles = "5")
        ledger.isReadable.value = false
        advanceUntilIdle()
        val typed: List<String> = recordTyped(vm)

        ledger.isReadable.value = true
        vm.onIntent(LimitPadIntent.ScreenShown)
        advanceUntilIdle()

        assertEquals(listOf("18005"), typed)
    }

    @Test
    fun `a read that fails later keeps the pad`() = runTest(dispatcher) {
        val vm: LimitPadViewModel = openPad()

        ledger.isReadable.value = false
        advanceUntilIdle()

        assertEquals(Money(159_000L), readOf(vm).spentMonthBefore)
    }

    private fun brokenDatabase(): DomainException = DomainException.DatabaseError(
        IllegalStateException("disk full"),
        isDefect = false,
    )

    private fun readOf(vm: LimitPadViewModel): LimitRead.Answered = assertIs(vm.state.value.read)

    private fun type(vm: LimitPadViewModel, soles: String) {
        soles.forEach { digit: Char ->
            vm.onIntent(LimitPadIntent.KeyPressed(KeypadKey.Digit(digit.digitToInt())))
        }
    }

    private fun TestScope.use(vm: LimitPadViewModel, soles: String) {
        type(vm, soles)
        vm.onIntent(LimitPadIntent.UseLimitClicked)
        advanceUntilIdle()
    }

    private fun TestScope.remove(vm: LimitPadViewModel) {
        vm.onIntent(LimitPadIntent.RemoveLimitClicked)
        advanceUntilIdle()
    }

    private fun TestScope.recordEffects(vm: LimitPadViewModel): List<LimitPadEffect> {
        val effects: MutableList<LimitPadEffect> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.effect.collect(effects::add) }
        return effects
    }

    private fun TestScope.recordReads(vm: LimitPadViewModel): List<LimitRead> = record(vm, LimitPadUiState::read)

    private fun TestScope.recordTyped(vm: LimitPadViewModel): List<String> =
        record(vm) { state: LimitPadUiState -> state.typed.text }

    private fun <T> TestScope.record(vm: LimitPadViewModel, field: (LimitPadUiState) -> T): List<T> {
        val values: MutableList<T> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.state.map(field).distinctUntilChanged().collect(values::add)
        }
        return values
    }

    private fun TestScope.openPad(): LimitPadViewModel {
        val vm = LimitPadViewModel(
            monthlyLimitRepository = limits,
            monthLedgerRepository = ledger,
            todayFlow = FakeTodayFlow(today),
            setMonthlyLimit = SetMonthlyLimitUseCase(limits, clock, TimeZone.UTC),
            removeMonthlyLimit = RemoveMonthlyLimitUseCase(limits, clock, TimeZone.UTC),
        )
        advanceUntilIdle()
        return vm
    }
}
