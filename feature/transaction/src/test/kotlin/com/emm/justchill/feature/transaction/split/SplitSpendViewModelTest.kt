package com.emm.justchill.feature.transaction.split

import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode
import com.emm.justchill.core.domain.split.SplitPerson
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.testing.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SplitSpendViewModelTest {

    private val dispatcher: TestDispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule: MainDispatcherRule = MainDispatcherRule(dispatcher)

    private val ledger: SplitLedger = SplitLedger()
    private val effects: MutableList<SplitSpendEffect> = mutableListOf()

    @Test
    fun `the page opens on the whole spend with nobody else`() = runTest(dispatcher) {
        val vm: SplitSpendViewModel = openedPage()

        assertEquals(Money(4_500L), vm.splitting.ownShare)
        assertEquals(listOf("Yape", "Comida"), listOf(vm.splitting.accountName, vm.splitting.categoryName))
        assertFalse(vm.splitting.canSave)
    }

    @Test
    fun `people added start with equal shares`() = runTest(dispatcher) {
        val vm: SplitSpendViewModel = openedPage()

        vm.type("Ana Torres", " María ")

        assertEquals(listOf("Ana Torres", "María"), vm.names())
        assertEquals(listOf(1_500L, 1_500L), vm.shareCents)
        assertEquals("", vm.splitting.typed.name)
        assertTrue(vm.splitting.canSave)
    }

    @Test
    fun `what is written is what the page showed`() = runTest(dispatcher) {
        ledger.spend = dinner.copy(amount = Money(1_000L))
        val vm: SplitSpendViewModel = openedPage()
        vm.type("Ana Torres", "Luis")
        val shownOwnShare: Money = vm.splitting.ownShare
        val shownShares: List<Long> = vm.shareCents

        save(vm)

        val written: FakeSpendSplitRepository.WrittenSplit = ledger.writes.written.single()
        val lentCents: List<Long> = written.loans.map { loan: Loan -> loan.principal.cents }
        assertEquals(listOf(333L, 333L), lentCents)
        assertEquals(Money(334L), written.ownShare)
        assertEquals(shownShares to shownOwnShare, lentCents to written.ownShare)
    }

    @Test
    fun `a blank name adds nobody`() = runTest(dispatcher) {
        val vm: SplitSpendViewModel = openedPage()

        vm.type("  ")

        assertEquals(emptyList(), vm.names())
    }

    @Test
    fun `a known person typed another way takes part as already written`() = runTest(dispatcher) {
        val vm: SplitSpendViewModel = openedPage()

        vm.type("ANÁ  torres")

        assertEquals(listOf("Ana Torres"), vm.names())
    }

    @Test
    fun `another spelling of someone who takes part is refused on the field`() = runTest(dispatcher) {
        val vm: SplitSpendViewModel = openedPage()

        vm.type("María", "maria ", "maria ")

        assertEquals(
            TypedPerson("maria ", NameRefusal.AlreadyIn, refusalCount = 2, rewriteCount = 1, "María"),
            vm.splitting.typed,
        )
        assertEquals(listOf("María"), vm.names())
    }

    @Test
    fun `the reader is not another person, however it is spelled`() = runTest(dispatcher) {
        val vm: SplitSpendViewModel = openedPage()

        vm.type("Tú", "tu", " TÚ ")

        assertEquals(emptyList(), vm.names())
        assertEquals(TypedPerson(" TÚ ", NameRefusal.IsTheReader, refusalCount = 3), vm.splitting.typed)
    }

    @Test
    fun `whoever goes in is the one that came with the press`() = runTest(dispatcher) {
        val vm: SplitSpendViewModel = openedPage()
        vm.typeName("Mar")

        vm.addTyped("María")

        assertEquals(listOf("María"), vm.names())
    }

    @Test
    fun `a refused name is the one that came with the press`() = runTest(dispatcher) {
        val vm: SplitSpendViewModel = openedPage()
        vm.type("Luis")
        vm.typeName("lui")

        vm.addTyped("luis")

        assertEquals("luis" to NameRefusal.AlreadyIn, vm.splitting.typed.run { name to refusal })
    }

    @Test
    fun `a name told again keeps its refusal`() = runTest(dispatcher) {
        val vm: SplitSpendViewModel = openedPage()
        vm.addTyped("Tú")

        vm.typeName("Tú")

        assertEquals(NameRefusal.IsTheReader, vm.splitting.typed.refusal)
    }

    @Test
    fun `a second press on the same name is not a refusal`() = runTest(dispatcher) {
        val vm: SplitSpendViewModel = openedPage()
        val press = SplitSpendIntent.TypedPersonAdded("María", vm.splitting.typed.rewriteCount)

        repeat(2) { vm.onIntent(press) }

        assertEquals(listOf("María") to null, vm.names() to vm.splitting.typed.refusal)
    }

    @Test
    fun `a name told late does not come back after it went in`() = runTest(dispatcher) {
        val vm: SplitSpendViewModel = openedPage()
        val rewriteCount: Int = vm.splitting.typed.rewriteCount
        vm.addTyped("María")

        vm.onIntent(SplitSpendIntent.NameTyped("María", rewriteCount))

        assertEquals("", vm.splitting.typed.name)
    }

    @Test
    fun `what was typed after the name that went in stays`() = runTest(dispatcher) {
        val vm: SplitSpendViewModel = openedPage()
        val rewriteCount: Int = vm.splitting.typed.rewriteCount
        vm.addTyped("María")

        vm.onIntent(SplitSpendIntent.NameTyped("MaríaLu", rewriteCount))

        assertEquals("Lu", vm.splitting.typed.name)
    }

    @Test
    fun `a search told late does not come back after a known person went in`() = runTest(dispatcher) {
        val vm: SplitSpendViewModel = openedPage()
        val rewriteCount: Int = vm.splitting.typed.rewriteCount
        vm.onIntent(SplitSpendIntent.KnownPersonClicked("Luis"))

        vm.onIntent(SplitSpendIntent.NameTyped("lu", rewriteCount))

        assertEquals("", vm.splitting.typed.name)
    }

    @Test
    fun `typing again clears the refused name`() = runTest(dispatcher) {
        val vm: SplitSpendViewModel = openedPage()
        vm.type("Luis", "luis")

        vm.typeName("luisa")

        assertNull(vm.splitting.typed.refusal)
    }

    @Test
    fun `a name not added yet holds the split`() = runTest(dispatcher) {
        val vm: SplitSpendViewModel = openedPage()
        vm.type("Luis")

        vm.typeName("María")
        save(vm)

        assertEquals(emptyList(), ledger.writes.written)
    }

    @Test
    fun `a known person goes in with one press`() = runTest(dispatcher) {
        val vm: SplitSpendViewModel = openedPage()
        vm.typeName("lu")

        vm.onIntent(SplitSpendIntent.KnownPersonClicked("Luis"))

        assertEquals(listOf("Luis"), vm.names())
        assertEquals("", vm.splitting.typed.name)
    }

    @Test
    fun `a known person goes out with another press`() = runTest(dispatcher) {
        val vm: SplitSpendViewModel = openedPage()
        vm.type("Luis", "Juan")

        vm.onIntent(SplitSpendIntent.KnownPersonClicked("Luis"))

        assertEquals(listOf("Juan"), vm.names())
    }

    @Test
    fun `whoever takes part keeps their place among the known people`() = runTest(dispatcher) {
        val vm: SplitSpendViewModel = openedPage()

        vm.onIntent(SplitSpendIntent.KnownPersonClicked("Luis"))

        assertEquals(listOf("Ana Torres", "Luis", "Juan", "Rosa"), vm.splitting.offeredPeople)
    }

    @Test
    fun `whoever borrowed comes before whom the reader owes`() = runTest(dispatcher) {
        ledger.people.value = listOf(
            lentTo("Rosa", LoanDirection.Borrowed),
            lentTo("Ana Torres", LoanDirection.Borrowed),
            lentTo("Ana Torres"),
        )

        assertEquals(listOf("Ana Torres", "Rosa"), openedPage().splitting.offeredPeople)
    }

    @Test
    fun `what is typed narrows the known people`() = runTest(dispatcher) {
        ledger.people.value = listOf("María Fernanda", "Mario", "Luis").map { name: String -> lentTo(name) }
        val vm: SplitSpendViewModel = openedPage()

        vm.typeName("maria")

        assertEquals(listOf("María Fernanda"), vm.splitting.offeredPeople)
    }

    @Test
    fun `a changed share stays while the others are divided again`() = runTest(dispatcher) {
        val vm: SplitSpendViewModel = openedPage()
        vm.type("Ana Torres", "Luis")

        vm.changeShare("Ana Torres", cents = 2_000L)

        assertEquals(listOf(2_000L, 1_250L), vm.shareCents)
        assertEquals(Money(1_250L), vm.splitting.ownShare)
        assertNull(vm.splitting.openShare)
    }

    @Test
    fun `closing a share as it was keeps it equal`() = runTest(dispatcher) {
        val vm: SplitSpendViewModel = openedPage()
        vm.type("Ana Torres")

        vm.changeShare("Ana Torres", cents = 2_250L)
        vm.type("Luis")

        assertEquals(listOf(1_500L, 1_500L), vm.shareCents)
    }

    @Test
    fun `equal shares come back on request`() = runTest(dispatcher) {
        val vm: SplitSpendViewModel = openedPage()
        vm.type("Ana Torres", "Luis")
        vm.changeShare("Ana Torres", cents = 2_000L)

        vm.onIntent(SplitSpendIntent.EqualSharesClicked)

        assertEquals(listOf(1_500L, 1_500L), vm.shareCents)
        assertFalse(vm.splitting.hasChangedShares)
    }

    @Test
    fun `whoever is removed gives their share back`() = runTest(dispatcher) {
        val vm: SplitSpendViewModel = openedPage()
        vm.type("Ana Torres", "Luis")

        vm.onIntent(SplitSpendIntent.PersonRemoved("Luis"))

        assertEquals(listOf(2_250L), vm.shareCents)
    }

    @Test
    fun `one cent is what the reader has to keep`() = runTest(dispatcher) {
        val vm: SplitSpendViewModel = openedPage()
        vm.type("Ana Torres")

        val refusals: List<ValidationCode?> = listOf(4_499L, 4_500L, 4_501L).map { cents: Long ->
            vm.changeShare("Ana Torres", cents)
            vm.splitting.refusal
        }

        assertEquals(listOf(null, ValidationCode.SplitWithoutOwnShare, ValidationCode.SplitAboveSpend), refusals)
    }

    @Test
    fun `a refused split writes nothing`() = runTest(dispatcher) {
        val vm: SplitSpendViewModel = openedPage()
        vm.type("Ana Torres")
        vm.changeShare("Ana Torres", cents = 5_000L)

        save(vm)

        assertEquals(Money.Zero, vm.splitting.ownShare)
        assertEquals(emptyList(), ledger.writes.written)
    }

    @Test
    fun `the split leaves with what it wrote`() = runTest(dispatcher) {
        val vm: SplitSpendViewModel = openedPage()
        vm.type("Ana Torres", "Luis")

        save(vm)

        val saved: SplitSpendEffect = SplitSpendEffect.SplitSaved(original = Money(4_500L), lent = Money(3_000L))
        assertEquals(listOf(saved), effects)
    }

    @Test
    fun `the page keeps its numbers while it leaves`() = runTest(dispatcher) {
        val vm: SplitSpendViewModel = openedPage()
        vm.type("Ana Torres", "Luis")

        save(vm)

        assertEquals(Money(1_500L), ledger.spend?.amount)
        assertEquals(Money(4_500L), vm.splitting.spend.amount)
    }

    @Test
    fun `two taps on save write one split`() = runTest(dispatcher) {
        val vm: SplitSpendViewModel = openedPage()
        vm.type("Ana Torres")

        vm.onIntent(SplitSpendIntent.SaveClicked)
        save(vm)
        save(vm)

        assertEquals(1, ledger.writes.written.size)
        assertEquals(1, effects.size)
        assertEquals(SplitSavingStep.Saved, vm.splitting.saving.step)
    }

    @Test
    fun `nothing changes while a save runs`() = runTest(dispatcher) {
        val vm: SplitSpendViewModel = openedPage()
        vm.type("Ana Torres")
        ledger.writes.gate = CompletableDeferred()
        save(vm)
        val saving: SplitSpendPage.Splitting = vm.splitting

        vm.addTyped("Luis")
        vm.onIntent(SplitSpendIntent.PersonRemoved("Ana Torres"))

        assertEquals(saving, vm.splitting)
    }

    @Test
    fun `the name follows its field while a save runs`() = runTest(dispatcher) {
        val vm: SplitSpendViewModel = openedPage()
        vm.type("Ana Torres")
        ledger.writes.gate = CompletableDeferred()
        save(vm)

        vm.typeName("Luis")

        assertEquals("Luis", vm.splitting.typed.name)
    }

    @Test
    fun `a page opened again after the split starts from what is left`() = runTest(dispatcher) {
        val before: SplitSpendViewModel = openedPage()
        before.type("Ana Torres", "Luis")
        save(before)

        val again: SplitSpendViewModel = openedPage()
        save(again)

        assertEquals(Money(1_500L), again.splitting.ownShare)
        assertEquals(1, ledger.writes.written.size)
    }

    @Test
    fun `a failed save can be tried again as it was`() = runTest(dispatcher) {
        ledger.writes.refusal = DomainException.DatabaseError(IllegalStateException("disk full"), isDefect = false)
        val vm: SplitSpendViewModel = openedPage()
        vm.type("Ana Torres")

        save(vm)

        assertEquals(SplitSaving(SplitSavingStep.Failed, failureCount = 1), vm.splitting.saving)
        assertTrue(vm.splitting.canSave)
        ledger.writes.refusal = null
        save(vm)
        assertEquals(1, ledger.writes.written.size)
    }

    @Test
    fun `a spend changed under the shares asks to review them`() = runTest(dispatcher) {
        val vm: SplitSpendViewModel = openedPage()
        vm.type("Ana Torres")

        ledger.spend = dinner.copy(amount = Money(9_000L))
        runCurrent()
        save(vm)

        assertEquals(ValidationCode.SpendChangedMeanwhile, vm.splitting.refusal)
        assertEquals(listOf(4_500L), vm.shareCents)
        assertEquals(emptyList(), ledger.writes.written)
    }

    @Test
    fun `a spend changed before anyone was added is shown as it is`() = runTest(dispatcher) {
        val vm: SplitSpendViewModel = openedPage()

        ledger.spend = dinner.copy(amount = Money(9_000L))
        runCurrent()

        assertEquals(Money(9_000L), vm.splitting.ownShare)
        assertNull(vm.splitting.refusal)
    }

    @Test
    fun `a spend changed while the save ran is read again`() = runTest(dispatcher) {
        val vm: SplitSpendViewModel = openedPage()
        vm.type("Ana Torres")
        ledger.writes.gate = CompletableDeferred()
        save(vm)

        ledger.spend = dinner.copy(amount = Money(9_000L))
        runCurrent()
        ledger.writes.gate.complete(Unit)
        runCurrent()

        assertEquals(ValidationCode.SpendChangedMeanwhile, vm.splitting.refusal)
        assertEquals(Money(9_000L), vm.splitting.spend.amount)
        assertEquals(1, vm.splitting.saving.failureCount)
        assertEquals(emptyList(), ledger.writes.written)
    }

    @Test
    fun `looking at a share answers that the spend changed`() = runTest(dispatcher) {
        val vm: SplitSpendViewModel = openedPage()
        vm.type("Ana Torres")
        ledger.spend = dinner.copy(amount = Money(9_000L))
        runCurrent()

        vm.changeShare("Ana Torres", cents = 4_500L)
        save(vm)

        assertEquals(Money(4_500L), ledger.writes.written.single().ownShare)
    }

    @Test
    fun `a spend that became an income is not split`() = runTest(dispatcher) {
        val vm: SplitSpendViewModel = openedPage()

        ledger.spend = dinner.copy(type = TransactionType.Income)
        runCurrent()

        assertEquals(ValidationCode.OnlySpendsAreSplit, vm.splitting.refusal)
    }

    @Test
    fun `a spend dated after today is refused`() = runTest(dispatcher) {
        ledger.spend = dinner.copy(occurredAt = LocalDateTime(2026, Month.DECEMBER, 28, 0, 0))
        val vm: SplitSpendViewModel = openedPage()
        vm.type("Ana Torres")

        save(vm)

        assertEquals(ValidationCode.DateInTheFuture, vm.splitting.refusal)
        assertEquals(emptyList(), ledger.writes.written)
    }

    @Test
    fun `a spend deleted while the page is open closes it once`() = runTest(dispatcher) {
        val vm: SplitSpendViewModel = openedPage()
        vm.type("Ana Torres")

        ledger.spend = null
        runCurrent()
        save(vm)
        ledger.movements.stored.value = listOf(dinner.copy(transactionId = TransactionId("another")))
        runCurrent()

        assertEquals(listOf<SplitSpendEffect>(SplitSpendEffect.SpendGone), effects)
    }

    @Test
    fun `a spend deleted elsewhere closes the page that nobody touches`() = runTest(dispatcher) {
        val vm: SplitSpendViewModel = openedPage()

        ledger.spend = null
        runCurrent()

        assertEquals(SplitSpendPage.Gone, vm.state.value.page)
    }

    @Test
    fun `a spend deleted while the save ran closes the page once`() = runTest(dispatcher) {
        val vm: SplitSpendViewModel = openedPage()
        vm.type("Ana Torres")
        ledger.writes.gate = CompletableDeferred()
        save(vm)

        ledger.spend = null
        runCurrent()
        ledger.writes.gate.complete(Unit)
        runCurrent()

        assertEquals(listOf<SplitSpendEffect>(SplitSpendEffect.SpendGone), effects)
    }

    @Test
    fun `a spend already gone closes the page on opening`() = runTest(dispatcher) {
        ledger.spend = null

        openedPage()

        assertEquals(listOf<SplitSpendEffect>(SplitSpendEffect.SpendGone), effects)
    }

    @Test
    fun `a retry goes from the failure to loading and to the spend`() = runTest(dispatcher) {
        ledger.movements.isReadable = false
        val vm: SplitSpendViewModel = ledger.openPage()
        advanceUntilIdle()
        assertEquals<SplitSpendPage>(SplitSpendPage.Unreadable, vm.state.value.page)

        ledger.movements.isReadable = true
        vm.onIntent(SplitSpendIntent.RetryClicked)
        assertEquals<SplitSpendPage>(SplitSpendPage.Loading, vm.state.value.page)
        runCurrent()

        assertEquals(dinner, vm.splitting.spend)
    }

    @Test
    fun `a spend found gone by a retry closes the page`() = runTest(dispatcher) {
        ledger.movements.isReadable = false
        val vm: SplitSpendViewModel = openedPage()
        advanceUntilIdle()
        ledger.movements.isReadable = true
        ledger.spend = null

        vm.onIntent(SplitSpendIntent.RetryClicked)
        runCurrent()

        assertEquals(listOf<SplitSpendEffect>(SplitSpendEffect.SpendGone), effects)
    }

    @Test
    fun `people who cannot be read are asked for again`() = runTest(dispatcher) {
        ledger.arePeopleReadable = false
        val vm: SplitSpendViewModel = ledger.openPage()

        advanceUntilIdle()

        assertEquals<SplitSpendPage>(SplitSpendPage.Unreadable, vm.state.value.page)
    }

    private fun TestScope.openedPage(): SplitSpendViewModel {
        val vm: SplitSpendViewModel = ledger.openPage()
        backgroundScope.launch { vm.effect.collect(effects::add) }
        runCurrent()
        return vm
    }

    private fun TestScope.save(vm: SplitSpendViewModel) {
        vm.onIntent(SplitSpendIntent.SaveClicked)
        runCurrent()
    }

    private fun SplitSpendViewModel.names(): List<String> = splitting.people.map(SplitPerson::name)
}
