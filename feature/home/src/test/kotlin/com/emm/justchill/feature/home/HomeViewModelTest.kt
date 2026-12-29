package com.emm.justchill.feature.home

import com.emm.justchill.core.domain.limit.MonthlyLimit
import com.emm.justchill.core.domain.limit.MonthlyLimitRepository
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.testing.FakeMonthLedgerRepository
import com.emm.justchill.core.testing.FakeMonthlyLimits
import com.emm.justchill.core.testing.FakeTodayFlow
import com.emm.justchill.core.testing.MainDispatcherRule
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class HomeViewModelTest {

    private val dispatcher: TestDispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule: MainDispatcherRule = MainDispatcherRule(dispatcher)

    private val today: MutableStateFlow<LocalDate> = MutableStateFlow(december(27))
    private val ledger: FakeMonthLedgerRepository = FakeMonthLedgerRepository(
        spend(november(27), 5_000L),
        spend(december(27), 1_200L),
    )
    private val limits: FakeMonthlyLimits = FakeMonthlyLimits()
    private val limitOffer: HeldLimitOffer = HeldLimitOffer()

    @Test
    fun `the answer is the month of today against the month before`() = runTest(dispatcher) {
        val vm: HomeViewModel = openHome()

        val answer: MonthAnswer = assertNotNull(vm.state.value.answer())
        assertEquals(Money(1_200L), answer.spend)
        assertEquals(Money(-3_800L), assertIs<LineReference.MonthBefore>(answer.reference).difference)
    }

    @Test
    fun `the first movement of the ledger starts the line`() = runTest(dispatcher) {
        ledger.transactions.value = listOf(spend(december(27), 1_200L))

        val vm: HomeViewModel = openHome()

        assertEquals(LineReference.FirstDayOfLedger, vm.state.value.answer()?.reference)
    }

    @Test
    fun `a movement older than the month before keeps the first of this month from starting the line`() =
        runTest(dispatcher) {
            ledger.transactions.value =
                listOf(spend(LocalDate(2026, Month.MARCH, 1), 100L), spend(december(27), 1_200L))

            val vm: HomeViewModel = openHome()

            assertIs<LineReference.MonthBefore>(vm.state.value.answer()?.reference)
        }

    @Test
    fun `a movement dated in a later month does not pass for an older one`() = runTest(dispatcher) {
        ledger.transactions.value =
            listOf(spend(LocalDate(2027, Month.JANUARY, 5), 100L), spend(december(27), 1_200L))

        val vm: HomeViewModel = openHome()

        assertEquals(LineReference.NothingToCompare, vm.state.value.answer()?.reference)
    }

    @Test
    fun `a movement just saved is in the figure`() = runTest(dispatcher) {
        val vm: HomeViewModel = openHome()

        ledger.transactions.value += spend(december(27), 300L)
        advanceUntilIdle()

        assertEquals(Money(1_500L), vm.state.value.answer()?.spend)
    }

    @Test
    fun `a ledger that grows is not compared before its rows arrive`() = runTest(dispatcher) {
        ledger.transactions.value = listOf(spend(december(27), 1_200L))
        val vm: HomeViewModel = openHome()
        val comparisons: List<Boolean> = recordChanges(vm) { state: HomeUiState ->
            state.answer()?.reference is LineReference.MonthBefore
        }

        ledger.isHeld.value = true
        ledger.transactions.value += spend(december(27), 300L)
        advanceUntilIdle()
        ledger.isHeld.value = false
        advanceUntilIdle()

        assertEquals(Money(1_500L), vm.state.value.answer()?.spend)
        assertEquals(listOf(false), comparisons)
    }

    @Test
    fun `the line grows by a day when midnight passes`() = runTest(dispatcher) {
        val vm: HomeViewModel = openHome()
        assertEquals(27, vm.state.value.answer()?.runningSpend?.size)

        today.value = december(28)
        advanceUntilIdle()

        assertEquals(28, vm.state.value.answer()?.runningSpend?.size)
    }

    @Test
    fun `the page moves to the new month when midnight ends this one`() = runTest(dispatcher) {
        today.value = december(31)
        val vm: HomeViewModel = openHome()

        today.value = LocalDate(2027, Month.JANUARY, 1)
        advanceUntilIdle()

        assertEquals(YearMonth(2027, Month.JANUARY), vm.state.value.month)
        assertEquals(Money.Zero, vm.state.value.answer()?.spend)
    }

    @Test
    fun `a month that could not be read has no answer`() = runTest(dispatcher) {
        ledger.isReadable.value = false

        val vm: HomeViewModel = openHome()

        assertNotNull(vm.state.value.failure)
        assertNull(vm.state.value.answer())
    }

    @Test
    fun `a page that could not be read still names its month`() = runTest(dispatcher) {
        ledger.isReadable.value = false

        assertEquals(DECEMBER, openHome().state.value.month)
    }

    @Test
    fun `trying again reads the month`() = runTest(dispatcher) {
        ledger.isReadable.value = false
        val vm: HomeViewModel = openHome()
        assertNotNull(vm.state.value.failure)

        ledger.isReadable.value = true
        vm.onIntent(HomeIntent.RetryClicked)
        advanceUntilIdle()

        assertEquals(Money(1_200L), vm.state.value.answer()?.spend)
        assertNull(vm.state.value.failure)
    }

    @Test
    fun `trying again is busy until the read answers`() = runTest(dispatcher) {
        ledger.isReadable.value = false
        val vm: HomeViewModel = openHome()
        val retries: List<Boolean> = recordChanges(vm) { state: HomeUiState -> state.failure?.isRetrying == true }

        vm.onIntent(HomeIntent.RetryClicked)
        advanceUntilIdle()

        assertEquals(listOf(false, true, false), retries)
    }

    @Test
    fun `trying again keeps the failure on screen while it reads`() = runTest(dispatcher) {
        ledger.isReadable.value = false
        val vm: HomeViewModel = openHome()
        val failures: List<Boolean> = recordChanges(vm) { state: HomeUiState -> state.failure != null }

        ledger.isReadable.value = true
        vm.onIntent(HomeIntent.RetryClicked)
        assertNotNull(vm.state.value.failure)
        advanceUntilIdle()

        assertEquals(listOf(true, false), failures)
    }

    @Test
    fun `trying again twice reads once`() = runTest(dispatcher) {
        ledger.isReadable.value = false
        val vm: HomeViewModel = openHome()
        ledger.isReadable.value = true
        val readsBefore: Int = ledger.reads

        vm.onIntent(HomeIntent.RetryClicked)
        vm.onIntent(HomeIntent.RetryClicked)
        advanceUntilIdle()

        assertEquals(1, ledger.reads - readsBefore)
    }

    @Test
    fun `the first read is not a retry`() = runTest(dispatcher) {
        val vm = HomeViewModel(ledger, limits, limitOffer, FakeTodayFlow(today))
        val retries: List<Boolean> = recordChanges(vm) { state: HomeUiState -> state.failure?.isRetrying == true }

        advanceUntilIdle()

        assertEquals(listOf(false), retries)
    }

    @Test
    fun `a page shown again reads what had failed`() = runTest(dispatcher) {
        ledger.isReadable.value = false
        val vm: HomeViewModel = openHome()
        assertNull(vm.state.value.answer())

        ledger.isReadable.value = true
        vm.onIntent(HomeIntent.ScreenShown)
        advanceUntilIdle()

        assertEquals(Money(1_200L), vm.state.value.answer()?.spend)
    }

    @Test
    fun `a page shown again after midnight names the new month before it can be read`() = runTest(dispatcher) {
        ledger.isReadable.value = false
        val vm: HomeViewModel = openHome()

        today.value = LocalDate(2027, Month.JANUARY, 1)
        vm.onIntent(HomeIntent.ScreenShown)
        advanceUntilIdle()

        assertEquals(YearMonth(2027, Month.JANUARY), vm.state.value.month)
        assertNotNull(vm.state.value.failure)
    }

    @Test
    fun `a read that fails later keeps what is on screen`() = runTest(dispatcher) {
        val vm: HomeViewModel = openHome()

        ledger.isReadable.value = false
        advanceUntilIdle()

        assertNotNull(vm.state.value.failure)
        assertEquals(Money(1_200L), vm.state.value.answer()?.spend)
    }

    @Test
    fun `an empty ledger is not an empty month`() = runTest(dispatcher) {
        ledger.transactions.value = emptyList()

        assertEquals(HomePage.EmptyLedger(december(27)), openHome().state.value.page)
    }

    @Test
    fun `the first movement ends the empty ledger`() = runTest(dispatcher) {
        ledger.transactions.value = emptyList()
        val vm: HomeViewModel = openHome()
        assertIs<HomePage.EmptyLedger>(vm.state.value.page)

        ledger.transactions.value = listOf(spend(december(27), 1_200L))
        advanceUntilIdle()

        assertIs<HomePage.Answered>(vm.state.value.page)
    }

    @Test
    fun `a page still being read passes for neither empty state`() = runTest(dispatcher) {
        ledger.isHeld.value = true
        val vm = HomeViewModel(ledger, limits, limitOffer, FakeTodayFlow(today))
        val pages: MutableList<HomePage?> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.state.map { state: HomeUiState -> state.page }.distinctUntilChanged().collect(pages::add)
        }
        advanceUntilIdle()
        ledger.isHeld.value = false
        advanceUntilIdle()

        assertEquals(2, pages.size)
        assertNull(pages.first())
        assertEquals(1, assertIs<HomePage.Answered>(pages.last()).days.size)
    }

    @Test
    fun `today becomes yesterday when midnight passes`() = runTest(dispatcher) {
        val vm: HomeViewModel = openHome()
        assertEquals(listOf("Hoy"), vm.state.value.dayTitles())

        today.value = december(28)
        advanceUntilIdle()

        assertEquals(listOf("Ayer, domingo 27"), vm.state.value.dayTitles())
    }

    @Test
    fun `the days leave with their month at midnight`() = runTest(dispatcher) {
        today.value = december(31)
        val vm: HomeViewModel = openHome()
        assertEquals(1, vm.state.value.dayTitles().size)

        today.value = LocalDate(2027, Month.JANUARY, 1)
        advanceUntilIdle()

        assertEquals(emptyList(), vm.state.value.dayTitles())
    }

    @Test
    fun `picking a month shows its answer`() = runTest(dispatcher) {
        val vm: HomeViewModel = openHome()

        pick(vm, NOVEMBER)

        assertEquals(NOVEMBER, vm.state.value.month)
        assertEquals(Money(5_000L), vm.state.value.answer()?.spend)
    }

    @Test
    fun `picking a month leaves the sheet open`() = runTest(dispatcher) {
        val vm: HomeViewModel = openSheet()

        pick(vm, NOVEMBER)

        assertTrue(vm.state.value.isMonthSheetOpen)
    }

    @Test
    fun `a month picked is not drawn with the figures of the one before it`() = runTest(dispatcher) {
        val vm: HomeViewModel = openHome()
        ledger.isHeld.value = true

        pick(vm, NOVEMBER)

        assertEquals(NOVEMBER, vm.state.value.month)
        assertNull(vm.state.value.page)
    }

    @Test
    fun `a month picked that cannot be read shows the failure`() = runTest(dispatcher) {
        val vm: HomeViewModel = openHome()
        ledger.isReadable.value = false
        advanceUntilIdle()

        pick(vm, NOVEMBER)

        assertNotNull(vm.state.value.failure)
        assertNull(vm.state.value.page)
    }

    @Test
    fun `a failure leaves the screen while another month is read`() = runTest(dispatcher) {
        val vm: HomeViewModel = openHome()
        ledger.isReadable.value = false
        advanceUntilIdle()
        assertNotNull(vm.state.value.failure)

        vm.onIntent(HomeIntent.MonthPicked(NOVEMBER))

        assertNull(vm.state.value.failure)
    }

    @Test
    fun `picking a month after a failure reads again`() = runTest(dispatcher) {
        val vm: HomeViewModel = openHome()
        ledger.isReadable.value = false
        advanceUntilIdle()
        ledger.isReadable.value = true

        pick(vm, NOVEMBER)

        assertEquals(Money(5_000L), vm.state.value.answer()?.spend)
    }

    @Test
    fun `a picked month that failed is read again as itself`() = runTest(dispatcher) {
        val vm: HomeViewModel = openHome()
        ledger.isReadable.value = false
        pick(vm, NOVEMBER)

        ledger.isReadable.value = true
        vm.onIntent(HomeIntent.RetryClicked)
        advanceUntilIdle()

        assertEquals(NOVEMBER, vm.state.value.page?.month)
    }

    @Test
    fun `picking a day closes the sheet`() = runTest(dispatcher) {
        val vm: HomeViewModel = openSheet()

        vm.onIntent(HomeIntent.DayPicked(december(27)))

        assertFalse(vm.state.value.isMonthSheetOpen)
        assertEquals(DECEMBER, vm.state.value.month)
    }

    @Test
    fun `a day picked as midnight passes keeps its month`() = runTest(dispatcher) {
        today.value = december(31)
        val vm: HomeViewModel = openSheet()

        today.value = LocalDate(2027, Month.JANUARY, 1)
        advanceUntilIdle()
        vm.onIntent(HomeIntent.DayPicked(december(27)))
        advanceUntilIdle()

        assertEquals(DECEMBER, vm.state.value.page?.month)
    }

    @Test
    fun `the open sheet moves to the new month at midnight`() = runTest(dispatcher) {
        today.value = december(31)
        val vm: HomeViewModel = openSheet()

        today.value = LocalDate(2027, Month.JANUARY, 1)
        advanceUntilIdle()

        assertTrue(vm.state.value.isMonthSheetOpen)
        assertEquals(YearMonth(2027, Month.JANUARY), vm.state.value.month)
    }

    @Test
    fun `a closed month stays when midnight ends the current one`() = runTest(dispatcher) {
        today.value = december(31)
        val vm: HomeViewModel = openHome()
        pick(vm, NOVEMBER)

        today.value = LocalDate(2027, Month.JANUARY, 1)
        advanceUntilIdle()

        assertEquals(NOVEMBER, vm.state.value.page?.month)
        assertEquals(YearMonth(2027, Month.JANUARY), vm.state.value.pickableMonths.last())
    }

    @Test
    fun `the current month picked again follows midnight`() = runTest(dispatcher) {
        today.value = december(31)
        val vm: HomeViewModel = openHome()
        pick(vm, NOVEMBER)
        pick(vm, DECEMBER)

        today.value = LocalDate(2027, Month.JANUARY, 1)
        advanceUntilIdle()

        assertEquals(YearMonth(2027, Month.JANUARY), vm.state.value.month)
    }

    @Test
    fun `a closed month stays when its page is shown again`() = runTest(dispatcher) {
        val vm: HomeViewModel = openHome()
        pick(vm, NOVEMBER)

        vm.onIntent(HomeIntent.ScreenShown)
        advanceUntilIdle()

        assertEquals(NOVEMBER, vm.state.value.page?.month)
    }

    @Test
    fun `leaving a closed month goes to the current one`() = runTest(dispatcher) {
        val vm: HomeViewModel = openHome()
        pick(vm, NOVEMBER)

        vm.onIntent(HomeIntent.ClosedMonthLeft)
        advanceUntilIdle()

        assertEquals(DECEMBER, vm.state.value.page?.month)
    }

    @Test
    fun `a write in a closed month is in its figure`() = runTest(dispatcher) {
        val vm: HomeViewModel = openHome()
        pick(vm, NOVEMBER)

        ledger.transactions.value += spend(november(3), 300L)
        advanceUntilIdle()

        assertEquals(Money(5_300L), vm.state.value.answer()?.spend)
    }

    @Test
    fun `a ledger that empties closes the sheet`() = runTest(dispatcher) {
        val vm: HomeViewModel = openSheet()

        ledger.transactions.value = emptyList()
        advanceUntilIdle()

        assertFalse(vm.state.value.isMonthSheetOpen)
    }

    @Test
    fun `a ledger that empties goes back to the current month`() = runTest(dispatcher) {
        val vm: HomeViewModel = openHome()
        pick(vm, NOVEMBER)

        ledger.transactions.value = emptyList()
        advanceUntilIdle()
        ledger.transactions.value = listOf(spend(december(27), 1_200L))
        advanceUntilIdle()

        assertEquals(DECEMBER, assertIs<HomePage.Answered>(vm.state.value.page).month)
    }

    @Test
    fun `a late answer does not land on the month picked after it`() = runTest(dispatcher) {
        ledger.transactions.value += spend(october(5), 700L)
        val vm = HomeViewModel(
            monthLedgerRepository = SlowMonthLedgerRepository(
                ledger = ledger,
                delays = mapOf(NOVEMBER to 1.seconds, OCTOBER to 100.milliseconds),
            ),
            monthlyLimitRepository = limits,
            limitOffer = limitOffer,
            todayFlow = FakeTodayFlow(today),
        )
        advanceUntilIdle()

        vm.onIntent(HomeIntent.MonthPicked(NOVEMBER))
        advanceTimeBy(50.milliseconds)
        pick(vm, OCTOBER)

        assertEquals(OCTOBER, assertIs<HomePage.Answered>(vm.state.value.page).month)
        assertEquals(Money(700L), vm.state.value.answer()?.spend)
    }

    @Test
    fun `the limit of the month leads the answer`() = runTest(dispatcher) {
        limits.changes = listOf(MonthlyLimit(DECEMBER, Money(180_000L)))

        val vm: HomeViewModel = openHome()

        assertEquals(Money(178_800L), vm.state.value.answer()?.limit?.left)
    }

    @Test
    fun `a limit set in the middle of the month counts what was already spent`() = runTest(dispatcher) {
        val vm: HomeViewModel = openHome()
        assertNull(vm.state.value.answer()?.limit)

        limits.replaceFromMonthOn(MonthlyLimit(DECEMBER, Money(1_000L)))
        advanceUntilIdle()

        assertEquals(Money(-200L), vm.state.value.answer()?.limit?.left)
    }

    @Test
    fun `a limit removed brings back the month before`() = runTest(dispatcher) {
        limits.changes = listOf(MonthlyLimit(DECEMBER, Money(180_000L)))
        val vm: HomeViewModel = openHome()
        assertNotNull(vm.state.value.answer()?.limit)

        limits.replaceFromMonthOn(MonthlyLimit(DECEMBER, amount = null))
        advanceUntilIdle()

        assertIs<LineReference.MonthBefore>(vm.state.value.answer()?.reference)
    }

    @Test
    fun `a closed month keeps the limit it had when it changes`() = runTest(dispatcher) {
        limits.changes = listOf(MonthlyLimit(NOVEMBER, Money(180_000L)))
        val vm: HomeViewModel = openHome()
        pick(vm, NOVEMBER)

        limits.replaceFromMonthOn(MonthlyLimit(DECEMBER, Money(90_000L)))
        advanceUntilIdle()

        assertEquals(Money(180_000L), vm.state.value.answer()?.limit?.amount)
    }

    @Test
    fun `a closed month keeps the limit it had when it is removed`() = runTest(dispatcher) {
        limits.changes = listOf(MonthlyLimit(NOVEMBER, Money(180_000L)))
        val vm: HomeViewModel = openHome()
        pick(vm, NOVEMBER)

        limits.replaceFromMonthOn(MonthlyLimit(DECEMBER, amount = null))
        advanceUntilIdle()

        assertEquals(Money(180_000L), vm.state.value.answer()?.limit?.amount)
    }

    @Test
    fun `a month before the first limit has none`() = runTest(dispatcher) {
        limits.changes = listOf(MonthlyLimit(DECEMBER, Money(180_000L)))
        val vm: HomeViewModel = openHome()
        assertNotNull(vm.state.value.answer()?.limit)

        pick(vm, NOVEMBER)

        assertNotNull(vm.state.value.answer())
        assertNull(vm.state.value.answer()?.limit)
    }

    @Test
    fun `midnight ends the month with its limit whole again`() = runTest(dispatcher) {
        today.value = december(31)
        limits.changes = listOf(MonthlyLimit(DECEMBER, Money(180_000L)))
        val vm: HomeViewModel = openHome()
        assertEquals(Money(178_800L), vm.state.value.answer()?.limit?.left)

        today.value = LocalDate(2027, Month.JANUARY, 1)
        advanceUntilIdle()

        assertEquals(Money(180_000L), vm.state.value.answer()?.limit?.left)
    }

    @Test
    fun `a limit that could not be read leaves the movements on the page`() = runTest(dispatcher) {
        limits.isReadable = false

        val vm: HomeViewModel = openHome()

        assertNull(vm.state.value.failure)
        assertEquals(Money(1_200L), vm.state.value.answer()?.spend)
        assertEquals(listOf("Hoy"), vm.state.value.dayTitles())
    }

    @Test
    fun `movements that could not be read are a failed page with the limit read`() = runTest(dispatcher) {
        limits.changes = listOf(MonthlyLimit(DECEMBER, Money(180_000L)))
        ledger.isReadable.value = false

        val vm: HomeViewModel = openHome()

        assertNotNull(vm.state.value.failure)
        assertNull(vm.state.value.page)
    }

    @Test
    fun `trying again reads the limit that failed`() = runTest(dispatcher) {
        limits.changes = listOf(MonthlyLimit(DECEMBER, Money(180_000L)))
        limits.isReadable = false
        val vm: HomeViewModel = openHome()
        assertNull(vm.state.value.answer()?.limit)

        limits.isReadable = true
        vm.onIntent(HomeIntent.RetryClicked)
        advanceUntilIdle()

        assertEquals(Money(178_800L), vm.state.value.answer()?.limit?.left)
    }

    @Test
    fun `a limit that could not be read is not called no limit`() = runTest(dispatcher) {
        limits.isReadable = false

        val vm: HomeViewModel = openHome()

        assertNotNull(vm.state.value.answer()?.unreadableLimit)
        assertFalse(vm.state.value.isLimitOffered())
    }

    @Test
    fun `trying the limit again is busy until it answers`() = runTest(dispatcher) {
        limits.isReadable = false
        val vm: HomeViewModel = openHome()
        val retries: List<Boolean> =
            recordChanges(vm) { state: HomeUiState -> state.answer()?.unreadableLimit?.isRetrying == true }

        vm.onIntent(HomeIntent.RetryClicked)
        advanceUntilIdle()

        assertEquals(listOf(false, true, false), retries)
    }

    @Test
    fun `a page shown again reads the limit that failed`() = runTest(dispatcher) {
        limits.changes = listOf(MonthlyLimit(DECEMBER, Money(180_000L)))
        limits.isReadable = false
        val vm: HomeViewModel = openHome()

        limits.isReadable = true
        vm.onIntent(HomeIntent.ScreenShown)
        advanceUntilIdle()

        assertEquals(Money(178_800L), vm.state.value.answer()?.limit?.left)
    }

    @Test
    fun `picking a month after the limit failed reads its own`() = runTest(dispatcher) {
        limits.changes = listOf(MonthlyLimit(NOVEMBER, Money(90_000L)))
        limits.isReadable = false
        val vm: HomeViewModel = openHome()
        assertNotNull(vm.state.value.answer()?.unreadableLimit)

        limits.isReadable = true
        pick(vm, NOVEMBER)

        assertEquals(Money(90_000L), vm.state.value.answer()?.limit?.amount)
    }

    @Test
    fun `a limit that fails at midnight leaves the new month on the page`() = runTest(dispatcher) {
        today.value = december(31)
        limits.changes = listOf(MonthlyLimit(DECEMBER, Money(180_000L)))
        val vm: HomeViewModel = openHome()
        assertNotNull(vm.state.value.answer()?.limit)

        limits.isReadable = false
        today.value = LocalDate(2027, Month.JANUARY, 1)
        advanceUntilIdle()

        assertEquals(YearMonth(2027, Month.JANUARY), vm.state.value.answer()?.month)
        assertNotNull(vm.state.value.answer()?.unreadableLimit)
    }

    @Test
    fun `midnight after the limit failed moves the page to the new month`() = runTest(dispatcher) {
        today.value = december(31)
        limits.isReadable = false
        val vm: HomeViewModel = openHome()
        assertNotNull(vm.state.value.answer()?.unreadableLimit)

        today.value = LocalDate(2027, Month.JANUARY, 1)
        advanceUntilIdle()

        assertEquals(YearMonth(2027, Month.JANUARY), vm.state.value.answer()?.month)
    }

    @Test
    fun `a limit is never drawn as none before it is read`() = runTest(dispatcher) {
        limits.changes = listOf(MonthlyLimit(DECEMBER, Money(180_000L)))
        val slowLimits: MonthlyLimitRepository = object : MonthlyLimitRepository by limits {
            override fun inForceIn(month: YearMonth): Flow<Money?> = limits.inForceIn(month).onStart { delay(100L) }
        }
        val vm = HomeViewModel(ledger, slowLimits, limitOffer, FakeTodayFlow(today))
        val pagesWithoutLimit: List<Boolean> =
            recordChanges(vm) { state: HomeUiState -> state.answer()?.let { it.limit == null } == true }

        advanceUntilIdle()

        assertNotNull(vm.state.value.answer()?.limit)
        assertEquals(listOf(false), pagesWithoutLimit)
    }

    @Test
    fun `trying again reads the movements with the limit when both failed`() = runTest(dispatcher) {
        limits.changes = listOf(MonthlyLimit(DECEMBER, Money(180_000L)))
        limits.isReadable = false
        val vm: HomeViewModel = openHome()
        ledger.isReadable.value = false
        advanceUntilIdle()
        assertNotNull(vm.state.value.failure)
        assertNotNull(vm.state.value.answer()?.unreadableLimit)

        limits.isReadable = true
        ledger.isReadable.value = true
        vm.onIntent(HomeIntent.RetryClicked)
        advanceUntilIdle()

        assertNull(vm.state.value.failure)
        assertEquals(Money(178_800L), vm.state.value.answer()?.limit?.left)
    }

    @Test
    fun `the limit is offered to whoever never had one`() = runTest(dispatcher) {
        assertTrue(openHome().state.value.isLimitOffered())
    }

    @Test
    fun `the limit is not offered before the first movement`() = runTest(dispatcher) {
        ledger.transactions.value = emptyList()
        val vm: HomeViewModel = openHome()
        assertIs<HomePage.EmptyLedger>(vm.state.value.page)

        ledger.transactions.value = listOf(spend(december(27), 1_200L))
        advanceUntilIdle()

        assertTrue(vm.state.value.isLimitOffered())
    }

    @Test
    fun `the offer declined leaves the page`() = runTest(dispatcher) {
        val vm: HomeViewModel = openHome()
        assertTrue(vm.state.value.isLimitOffered())

        vm.onIntent(HomeIntent.LimitOfferDeclined)
        advanceUntilIdle()

        assertFalse(vm.state.value.isLimitOffered())
    }

    @Test
    fun `the offer declined does not come back when the page is opened again`() = runTest(dispatcher) {
        openHome().onIntent(HomeIntent.LimitOfferDeclined)

        assertFalse(openHome().state.value.isLimitOffered())
    }

    @Test
    fun `the offer does not come back once a limit was set then removed`() = runTest(dispatcher) {
        val vm: HomeViewModel = openHome()
        assertTrue(vm.state.value.isLimitOffered())

        limits.replaceFromMonthOn(MonthlyLimit(DECEMBER, Money(180_000L)))
        limits.replaceFromMonthOn(MonthlyLimit(DECEMBER, amount = null))
        advanceUntilIdle()

        assertNull(vm.state.value.answer()?.limit)
        assertFalse(vm.state.value.isLimitOffered())
    }

    @Test
    fun `a closed month does not offer the limit`() = runTest(dispatcher) {
        val vm: HomeViewModel = openHome()
        assertTrue(vm.state.value.isLimitOffered())

        pick(vm, NOVEMBER)

        assertFalse(vm.state.value.isLimitOffered())
    }

    private fun TestScope.pick(vm: HomeViewModel, month: YearMonth) {
        vm.onIntent(HomeIntent.MonthPicked(month))
        advanceUntilIdle()
    }

    private fun TestScope.openSheet(): HomeViewModel =
        openHome().also { vm: HomeViewModel -> vm.onIntent(HomeIntent.MonthTitleClicked) }

    private fun HomeUiState.answer(): MonthAnswer? = (page as? HomePage.Answered)?.answer

    private fun HomeUiState.isLimitOffered(): Boolean = assertIs<HomePage.Answered>(page).isLimitOffered

    private fun HomeUiState.dayTitles(): List<String> = assertIs<HomePage.Answered>(page).days.map(MonthDayUi::title)

    private fun TestScope.openHome(): HomeViewModel {
        val vm = HomeViewModel(ledger, limits, limitOffer, FakeTodayFlow(today))
        advanceUntilIdle()
        return vm
    }

    private fun TestScope.recordChanges(vm: HomeViewModel, field: (HomeUiState) -> Boolean): List<Boolean> {
        val changes: MutableList<Boolean> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.state.map(field).distinctUntilChanged().collect(changes::add)
        }
        return changes
    }
}
