package com.emm.justchill.feature.transaction.split

import com.emm.justchill.core.domain.loan.PersonBalance
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.UniqueIdProvider
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode
import com.emm.justchill.core.domain.split.PersonShare
import com.emm.justchill.core.domain.split.SplitSpendUseCase
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import com.emm.justchill.core.testing.FakeTodayFlow
import com.emm.justchill.core.testing.MainDispatcherRule
import com.emm.justchill.core.testing.failedRead
import com.emm.justchill.feature.transaction.list.FakeCategoryRepository
import com.emm.justchill.feature.transaction.list.FakeTransactionRepository
import com.emm.justchill.feature.transaction.list.categoryFixture
import com.emm.justchill.feature.transaction.list.transactionFixture
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.TransitionHandler
import kotlinx.datetime.toInstant
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

class SplitSpendViewModelTest {

    private val dispatcher: TestDispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule: MainDispatcherRule = MainDispatcherRule(dispatcher)

    private val today: LocalDate = LocalDate(2026, Month.DECEMBER, 27)
    private val lima: TimeZone = TimeZoneContext.System.get("America/Lima")
    private val clock: Clock = object : Clock {
        override fun now(): Instant =
            LocalDateTime(2026, Month.DECEMBER, 27, 9, 0).toInstant(lima, TransitionHandler.USE_OFFSET_BEFORE)
    }
    private val ids: UniqueIdProvider = object : UniqueIdProvider {
        override val id: String = "loan"
    }
    private val lunch: TransactionWithCategory = transactionFixture(
        id = "lunch",
        type = TransactionType.Spend,
        cents = 8_000L,
        month = YearMonth(2026, Month.DECEMBER),
        daysIntoMonth = 26,
        category = categoryFixture("food", "Comida"),
    )
    private val ledger: MutableStateFlow<List<TransactionWithCategory>> = MutableStateFlow(listOf(lunch))
    private val writes: FakeSpendSplitRepository = FakeSpendSplitRepository()
    private val effects: MutableList<SplitSpendEffect> = mutableListOf()

    @Test
    fun `the page opens on the whole spend with nobody else`() = runTest(dispatcher) {
        val vm: SplitSpendViewModel = openedPage()

        assertEquals(Money(8_000L), vm.state.value.split?.ownShare)
        assertEquals("Ayer", vm.state.value.dateLabel)
        assertNull(vm.state.value.error)
        assertFalse(vm.state.value.canConfirm)
    }

    @Test
    fun `without a note the loans are named after the category`() = runTest(dispatcher) {
        ledger.value = listOf(lunch.copy(description = ""))

        val vm: SplitSpendViewModel = openedPage()

        assertEquals("Comida", vm.state.value.split?.loanNote)
    }

    @Test
    fun `people added start with equal shares`() = runTest(dispatcher) {
        val vm: SplitSpendViewModel = openedPage()

        vm.add("Ana", " Beto ", "Caro")

        val expected: List<PersonShare> =
            listOf("Ana", "Beto", "Caro").map { name: String -> PersonShare(name, Money(2_000L)) }
        assertEquals(expected, vm.state.value.split?.shares)
        assertEquals("", vm.state.value.typedName)
        assertTrue(vm.state.value.canConfirm)
    }

    @Test
    fun `a blank name adds nobody`() = runTest(dispatcher) {
        val vm: SplitSpendViewModel = openedPage()

        vm.add("  ")

        assertEquals(emptyList(), vm.state.value.people)
    }

    @Test
    fun `another spelling of someone who takes part is refused on the field`() = runTest(dispatcher) {
        val vm: SplitSpendViewModel = openedPage()

        vm.add("Ana", "ana ")

        assertEquals("Esa persona ya está en el reparto", vm.state.value.nameError)
        assertEquals("ana ", vm.state.value.typedName)
        assertEquals(1, vm.state.value.people.size)
    }

    @Test
    fun `typing again clears the refused name`() = runTest(dispatcher) {
        val vm: SplitSpendViewModel = openedPage()
        vm.add("Ana", "ana")

        vm.onIntent(SplitSpendIntent.OnNameChange("anab"))

        assertNull(vm.state.value.nameError)
    }

    @Test
    fun `a name still in the field holds the split`() = runTest(dispatcher) {
        val vm: SplitSpendViewModel = openedPage()
        vm.add("Ana")

        vm.onIntent(SplitSpendIntent.OnNameChange("Beto"))
        vm.onIntent(SplitSpendIntent.OnConfirm)
        runCurrent()

        assertFalse(vm.state.value.canConfirm)
        assertEquals(emptyList(), writes.ownShares)
    }

    @Test
    fun `whoever borrowed before is offered until they take part`() = runTest(dispatcher) {
        val settled: PersonBalance = PersonBalance("ana", "Ana", Money.Zero)
        val owing: PersonBalance = PersonBalance("beto", "Beto", Money(500L))
        val vm: SplitSpendViewModel = openedPage(known = flowOf(listOf(settled, owing)))
        assertEquals(listOf("Ana", "Beto"), vm.state.value.offeredPeople)

        vm.onIntent(SplitSpendIntent.OnKnownPersonAdd("Ana"))

        assertEquals(listOf("Beto"), vm.state.value.offeredPeople)
        assertEquals(listOf("Ana"), vm.state.value.people.map { it.name })
    }

    @Test
    fun `what is typed narrows the people offered`() = runTest(dispatcher) {
        val known: List<PersonBalance> = listOf("Ana", "Beto", "Bérta").map { name: String ->
            PersonBalance(name.lowercase(), name, Money.Zero)
        }
        val vm: SplitSpendViewModel = openedPage(known = flowOf(known))

        vm.onIntent(SplitSpendIntent.OnNameChange("be"))

        assertEquals(listOf("Beto", "Bérta"), vm.state.value.offeredPeople)
    }

    @Test
    fun `a changed share stays while the others are divided again`() = runTest(dispatcher) {
        val vm: SplitSpendViewModel = openedPage()
        vm.add("Ana", "Beto")

        vm.changeShare("Ana", digits = "1000")

        assertEquals(listOf(1_000L, 3_500L), vm.shareCents())
        assertEquals(Money(3_500L), vm.state.value.split?.ownShare)
        assertNull(vm.state.value.openShare)
    }

    @Test
    fun `closing a share as it was keeps it equal`() = runTest(dispatcher) {
        val vm: SplitSpendViewModel = openedPage()
        vm.add("Ana")

        vm.changeShare("Ana", digits = "4000")
        vm.add("Beto", "Caro")

        assertEquals(listOf(2_000L, 2_000L, 2_000L), vm.shareCents())
    }

    @Test
    fun `equal shares come back on request`() = runTest(dispatcher) {
        val vm: SplitSpendViewModel = openedPage()
        vm.add("Ana", "Beto", "Caro")
        vm.changeShare("Ana", digits = "1000")

        vm.onIntent(SplitSpendIntent.OnEqualShares)

        assertEquals(listOf(2_000L, 2_000L, 2_000L), vm.shareCents())
        assertFalse(vm.state.value.hasCustomShares)
    }

    @Test
    fun `whoever is removed gives their share back`() = runTest(dispatcher) {
        val vm: SplitSpendViewModel = openedPage()
        vm.add("Ana", "Beto", "Caro")

        vm.onIntent(SplitSpendIntent.OnPersonRemove("Beto"))
        vm.onIntent(SplitSpendIntent.OnPersonRemove("Caro"))

        assertEquals(listOf(4_000L), vm.shareCents())
    }

    @Test
    fun `shares above the spend say so and hold the split`() = runTest(dispatcher) {
        val vm: SplitSpendViewModel = openedPage()
        vm.add("Ana")

        vm.changeShare("Ana", digits = "8001")
        vm.onIntent(SplitSpendIntent.OnConfirm)
        runCurrent()

        assertEquals("Las partes suman más que el gasto", vm.state.value.error)
        assertEquals(emptyList(), writes.ownShares)
    }

    @Test
    fun `the split leaves with what it wrote`() = runTest(dispatcher) {
        val vm: SplitSpendViewModel = openedPage()
        vm.add("Ana", "Beto", "Caro")

        vm.onIntent(SplitSpendIntent.OnConfirm)
        runCurrent()

        assertEquals(listOf(Money(2_000L)), writes.ownShares)
        val done: SplitSpendEffect = SplitSpendEffect.SplitDone(ownShare = Money(2_000L), loanCount = 3)
        assertEquals(listOf(done), effects)
    }

    @Test
    fun `a second tap before the page leaves writes nothing`() = runTest(dispatcher) {
        val vm: SplitSpendViewModel = openedPage()
        vm.add("Ana")

        vm.onIntent(SplitSpendIntent.OnConfirm)
        vm.onIntent(SplitSpendIntent.OnConfirm)
        runCurrent()
        vm.onIntent(SplitSpendIntent.OnConfirm)
        runCurrent()

        assertEquals(listOf(Money(4_000L)), writes.ownShares)
    }

    @Test
    fun `a failed write keeps the page as it was`() = runTest(dispatcher) {
        writes.failure = DomainException.DatabaseError(IllegalStateException("disk full"))
        val vm: SplitSpendViewModel = openedPage()
        vm.add("Ana")

        vm.onIntent(SplitSpendIntent.OnConfirm)
        runCurrent()

        assertEquals("Hubo un problema guardando tu data", vm.state.value.error)
        assertTrue(vm.state.value.canConfirm)
        assertEquals(emptyList(), effects)
    }

    @Test
    fun `a spend edited meanwhile is shown again with its new amount`() = runTest(dispatcher) {
        writes.failure = DomainException.ValidationError("stale", ValidationCode.SpendChangedMeanwhile)
        val vm: SplitSpendViewModel = openedPage()
        vm.add("Ana")
        ledger.value = listOf(lunch.copy(amount = Money(9_000L)))

        vm.onIntent(SplitSpendIntent.OnConfirm)
        runCurrent()

        assertEquals("El gasto cambió mientras lo repartías. Revisa las partes", vm.state.value.error)
        assertEquals(Money(9_000L), vm.state.value.spend?.amount)
        assertEquals(listOf(4_500L), vm.shareCents())
    }

    @Test
    fun `a spend deleted meanwhile closes the page`() = runTest(dispatcher) {
        writes.failure = DomainException.NotFound("Spend")
        val vm: SplitSpendViewModel = openedPage()
        vm.add("Ana")

        vm.onIntent(SplitSpendIntent.OnConfirm)
        runCurrent()

        assertEquals(listOf<SplitSpendEffect>(SplitSpendEffect.SpendGone), effects)
    }

    @Test
    fun `a spend already deleted closes the page on opening`() = runTest(dispatcher) {
        ledger.value = emptyList()

        openedPage()

        assertEquals(listOf<SplitSpendEffect>(SplitSpendEffect.SpendGone), effects)
    }

    @Test
    fun `people who cannot be read leave the page usable`() = runTest(dispatcher) {
        val vm: SplitSpendViewModel = openedPage(known = failedRead())
        assertEquals("No pudimos leer tu data", vm.state.value.error)

        vm.add("Ana")

        assertNull(vm.state.value.error)
        assertTrue(vm.state.value.canConfirm)
    }

    private fun TestScope.openedPage(known: Flow<List<PersonBalance>> = flowOf(emptyList())): SplitSpendViewModel {
        val vm: SplitSpendViewModel = SplitSpendViewModel(
            transactionId = "lunch",
            transactionRepository = FakeTransactionRepository(ledger),
            categoryRepository = FakeCategoryRepository(categoryFixture("food", "Comida")),
            loanRepository = FakeLoanRepository(known),
            splitSpend = SplitSpendUseCase(writes, ids, clock, lima),
            todayFlow = FakeTodayFlow(MutableStateFlow(today)),
        )
        backgroundScope.launch { vm.effect.collect(effects::add) }
        runCurrent()
        return vm
    }

    private fun SplitSpendViewModel.add(vararg names: String) {
        names.forEach { name: String ->
            onIntent(SplitSpendIntent.OnNameChange(name))
            onIntent(SplitSpendIntent.OnPersonAdd)
        }
    }

    private fun SplitSpendViewModel.changeShare(name: String, digits: String) {
        onIntent(SplitSpendIntent.OnShareClick(name))
        onIntent(SplitSpendIntent.OnShareChange(digits))
        onIntent(SplitSpendIntent.OnShareDismiss)
    }

    private fun SplitSpendViewModel.shareCents(): List<Long>? =
        state.value.split?.shares?.map { share: PersonShare -> share.amount.cents }
}
