package com.emm.justchill.feature.transaction.edit

import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.transaction.Transaction
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.domain.transaction.TransactionUpdate
import com.emm.justchill.core.presentation.category.SelectableCategory
import com.emm.justchill.core.presentation.category.toSelectable
import com.emm.justchill.core.testing.MainDispatcherRule
import com.emm.justchill.feature.transaction.NewCategoryRequest
import com.emm.justchill.feature.transaction.capture.bcp
import com.emm.justchill.feature.transaction.capture.food
import com.emm.justchill.feature.transaction.capture.salary
import com.emm.justchill.feature.transaction.capture.transport
import com.emm.justchill.feature.transaction.capture.yape
import com.emm.justchill.feature.transaction.split.SplitOffer
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull

class EditTransactionViewModelTest {

    @get:Rule
    val mainDispatcherRule: MainDispatcherRule = MainDispatcherRule(UnconfinedTestDispatcher())

    private val ledger: EditorLedger = EditorLedger()
    private val effects: MutableList<EditTransactionEffect> = mutableListOf()
    private val locked: DomainException = DomainException.DatabaseError(
        IllegalStateException("locked"),
        isDefect = false,
    )
    private val pets: Category = Category(CategoryId("pets"), "Mascotas", "pets", "teal", CategoryType.Spend)
    private val refund: Category = Category(CategoryId("refund"), "Reembolso", "refund", "teal", CategoryType.Income)

    private val petsPickedOnAnotherPage =
        EditTransactionIntent.PickedOnAnotherPage(EditTransactionIntent.CategoryPicked(pets.toSelectable()))

    @Test
    fun `the page opens on the movement as it was saved`() = runTest {
        val page: EditTransactionPage.Editing = open().editing

        assertEquals(lunch, page.stored)
        assertEquals(lunch.amount to "Almuerzo", page.amount to page.note)
        assertEquals(yape, page.account)
        assertEquals(food.toSelectable(), page.category)
        assertEquals(LocalDate(2026, Month.DECEMBER, 5), page.date)
        assertFalse(page.hasChanges)
    }

    @Test
    fun `a change writes that field alone`() = runTest {
        val asStored: TransactionUpdate = TransactionUpdate(
            type = lunch.type,
            amount = lunch.amount,
            description = lunch.description,
            accountId = lunch.accountId,
            categoryId = lunch.categoryId,
            occurredAt = lunch.occurredAt,
        )
        val christmas = LocalDate(2026, Month.DECEMBER, 25)
        val changes: Map<TransactionUpdate, EditTransactionViewModel.() -> Unit> = mapOf(
            asStored.copy(amount = Money(2_500L)) to { onIntent(EditTransactionIntent.AmountTyped(Money(2_500L))) },
            asStored.copy(description = "Menú") to { note("Menú") },
            asStored.copy(accountId = bcp.accountId) to
                { onIntent(EditTransactionIntent.AccountPicked(bcp.accountId)) },
            asStored.copy(categoryId = transport.categoryId) to { pick(transport) },
            asStored.copy(occurredAt = LocalDateTime(2026, Month.DECEMBER, 25, 13, 45, 12)) to
                { onIntent(EditTransactionIntent.DayPicked(christmas)) },
        )

        changes.forEach { [expected: TransactionUpdate, change: EditTransactionViewModel.() -> Unit] ->
            val fresh = EditorLedger()
            val vm: EditTransactionViewModel = fresh.openEditor()
            vm.change()
            vm.onIntent(EditTransactionIntent.SaveClicked)

            assertEquals(listOf(expected), fresh.movements.updates)
        }
    }

    @Test
    fun `a category of the other type changes the type`() = runTest {
        val vm: EditTransactionViewModel = open()

        vm.pick(salary)
        val shown: TransactionType = vm.editing.type
        vm.onIntent(EditTransactionIntent.SaveClicked)

        assertEquals(TransactionType.Income, shown)
        assertEquals(
            lunch.copy(type = TransactionType.Income, categoryId = salary.categoryId),
            ledger.movements.stored.value.single(),
        )
    }

    @Test
    fun `an income takes the type of a spend category`() = runTest {
        val paid: Transaction = lunch.copy(type = TransactionType.Income, categoryId = salary.categoryId)
        val income = EditorLedger(paid)
        val vm: EditTransactionViewModel = income.openEditor()

        vm.pick(food)
        vm.onIntent(EditTransactionIntent.SaveClicked)

        assertEquals(lunch, income.movements.stored.value.single())
    }

    @Test
    fun `picking what the movement already had is no change`() = runTest {
        val vm: EditTransactionViewModel = open()

        vm.pick(salary)
        vm.pick(food)
        vm.onIntent(EditTransactionIntent.AmountTyped(Money(1_800L)))
        vm.onIntent(EditTransactionIntent.DayPicked(lunch.occurredAt.date))
        vm.onIntent(EditTransactionIntent.AccountPicked(yape.accountId))

        assertFalse(vm.editing.hasChanges)
    }

    @Test
    fun `a save with no change writes nothing`() = runTest {
        val vm: EditTransactionViewModel = open()

        vm.onIntent(EditTransactionIntent.SaveClicked)

        assertEquals(emptyList(), ledger.movements.updates)
        assertEquals(emptyList(), effects)
    }

    @Test
    fun `the category can be taken off`() = runTest {
        val vm: EditTransactionViewModel = open()

        vm.onIntent(EditTransactionIntent.CategoryRemoved)
        val shown: SelectableCategory? = vm.editing.category
        vm.onIntent(EditTransactionIntent.SaveClicked)

        assertNull(shown)
        assertEquals(lunch.copy(categoryId = null), ledger.movements.stored.value.single())
    }

    @Test
    fun `taking the category off keeps the type on the page`() = runTest {
        val vm: EditTransactionViewModel = open()
        vm.pick(salary)

        vm.onIntent(EditTransactionIntent.CategoryRemoved)

        assertEquals(TransactionType.Income, vm.editing.type)
    }

    @Test
    fun `a pick closes its sheet`() = runTest {
        val picks: Map<EditTransactionSheet, EditTransactionIntent> = mapOf(
            EditTransactionSheet.Category to EditTransactionIntent.CategoryPicked(salary.toSelectable()),
            EditTransactionSheet.Account to EditTransactionIntent.AccountPicked(bcp.accountId),
            EditTransactionSheet.Amount to EditTransactionIntent.AmountTyped(Money(2_500L)),
        )
        val vm: EditTransactionViewModel = open()

        picks.forEach { [sheet: EditTransactionSheet, pick: EditTransactionIntent] ->
            vm.onIntent(EditTransactionIntent.SheetRequested(sheet))
            val opened: EditTransactionSheet? = vm.editing.sheet
            vm.onIntent(pick)

            assertEquals(listOf(sheet, null), listOf(opened, vm.editing.sheet))
        }
    }

    @Test
    fun `two taps on save write once`() = runTest {
        ledger.movements.gate = CompletableDeferred()
        val vm: EditTransactionViewModel = open()
        vm.onIntent(EditTransactionIntent.AmountTyped(Money(2_500L)))

        vm.onIntent(EditTransactionIntent.SaveClicked)
        vm.onIntent(EditTransactionIntent.SaveClicked)
        ledger.movements.gate.complete(Unit)
        vm.onIntent(EditTransactionIntent.SaveClicked)

        assertEquals(1, ledger.movements.updates.size)
        assertEquals(listOf<EditTransactionEffect>(EditTransactionEffect.MovementSaved), effects)
    }

    @Test
    fun `nothing changes while a save runs`() = runTest {
        ledger.movements.gate = CompletableDeferred()
        val vm: EditTransactionViewModel = open()
        vm.onIntent(EditTransactionIntent.AmountTyped(Money(2_500L)))
        vm.onIntent(EditTransactionIntent.SaveClicked)
        val saving: EditTransactionPage.Editing = vm.editing

        vm.onIntent(EditTransactionIntent.AmountTyped(Money(9_900L)))
        vm.onIntent(EditTransactionIntent.EditsDiscarded)
        vm.onIntent(EditTransactionIntent.SheetRequested(EditTransactionSheet.Note))
        vm.onIntent(EditTransactionIntent.DeleteClicked)
        vm.onIntent(EditTransactionIntent.BackClicked)

        assertEquals(saving, vm.editing)
        assertEquals(emptyList(), effects)
    }

    @Test
    fun `a failed save keeps what was typed`() = runTest {
        ledger.movements.refusal = locked
        val vm: EditTransactionViewModel = open()
        vm.onIntent(EditTransactionIntent.AmountTyped(Money(2_500L)))

        vm.onIntent(EditTransactionIntent.SaveClicked)
        val failed: EditTransactionPage.Editing = vm.editing
        ledger.movements.refusal = null
        vm.onIntent(EditTransactionIntent.SaveClicked)

        assertEquals(MovementWriteFailure.NotSaved, failed.writing.failure)
        assertEquals(Money(2_500L), failed.amount)
        assertEquals(Money(2_500L), ledger.movements.stored.value.single().amount)
    }

    @Test
    fun `a second failure is counted`() = runTest {
        ledger.movements.refusal = locked
        val vm: EditTransactionViewModel = open()
        vm.onIntent(EditTransactionIntent.AmountTyped(Money(2_500L)))

        repeat(2) { vm.onIntent(EditTransactionIntent.SaveClicked) }

        assertEquals(2, vm.editing.writing.failureCount)
    }

    @Test
    fun `a change takes the failure away`() = runTest {
        ledger.movements.refusal = locked
        val vm: EditTransactionViewModel = open()
        vm.onIntent(EditTransactionIntent.AmountTyped(Money(2_500L)))
        vm.onIntent(EditTransactionIntent.SaveClicked)

        vm.note("Menú")

        assertNull(vm.editing.writing.failure)
    }

    @Test
    fun `a day that has not come is told apart`() = runTest {
        val vm: EditTransactionViewModel = open()
        vm.onIntent(EditTransactionIntent.DayPicked(LocalDate(2026, Month.DECEMBER, 28)))

        vm.onIntent(EditTransactionIntent.SaveClicked)

        assertEquals(MovementWriteFailure.DayAhead, vm.editing.writing.failure)
    }

    @Test
    fun `the changes can be put back as they were`() = runTest {
        val vm: EditTransactionViewModel = open()
        val opened: EditTransactionPage.Editing = vm.editing
        vm.onIntent(EditTransactionIntent.AmountTyped(Money(2_500L)))
        vm.pick(salary)

        vm.onIntent(EditTransactionIntent.EditsDiscarded)

        assertEquals(opened, vm.editing)
        assertEquals(emptyList(), effects)
    }

    @Test
    fun `deleting asks nothing`() = runTest {
        val vm: EditTransactionViewModel = open()

        vm.onIntent(EditTransactionIntent.DeleteClicked)

        assertEquals(emptyList(), ledger.movements.stored.value)
        val deleted: DeletedMovement = assertIs<EditTransactionEffect.MovementDeleted>(effects.single()).movement
        assertEquals(listOf("Almuerzo", "Comida"), listOf(deleted.note, deleted.categoryName))
        assertEquals(lunch.amount, deleted.amount)
    }

    @Test
    fun `the undo of a delete brings the movement back`() = runTest {
        val vm: EditTransactionViewModel = open()
        vm.onIntent(EditTransactionIntent.DeleteClicked)

        assertIs<EditTransactionEffect.MovementDeleted>(effects.single()).movement.undo()

        assertEquals(listOf(lunch), ledger.movements.stored.value)
    }

    @Test
    fun `two taps on delete delete once`() = runTest {
        ledger.movements.gate = CompletableDeferred()
        val vm: EditTransactionViewModel = open()

        repeat(2) { vm.onIntent(EditTransactionIntent.DeleteClicked) }
        ledger.movements.gate.complete(Unit)
        vm.onIntent(EditTransactionIntent.DeleteClicked)

        assertEquals(1, ledger.movements.askedDeletions)
        assertEquals(1, effects.size)
    }

    @Test
    fun `the page stays drawn while its own delete leaves`() = runTest {
        val vm: EditTransactionViewModel = open()

        vm.onIntent(EditTransactionIntent.DeleteClicked)

        assertEquals(lunch, vm.editing.stored)
    }

    @Test
    fun `a failed delete says so`() = runTest {
        ledger.movements.refusal = locked
        val vm: EditTransactionViewModel = open()

        vm.onIntent(EditTransactionIntent.DeleteClicked)

        assertEquals(MovementWriteFailure.NotDeleted, vm.editing.writing.failure)
        assertEquals(emptyList(), effects)
    }

    @Test
    fun `a movement deleted elsewhere is gone`() = runTest {
        val vm: EditTransactionViewModel = open()
        vm.onIntent(EditTransactionIntent.AmountTyped(Money(2_500L)))

        ledger.movements.stored.value = emptyList()

        assertEquals(EditTransactionPage.Gone, vm.state.value.page)
    }

    @Test
    fun `a movement that comes back can be edited again`() = runTest {
        val vm: EditTransactionViewModel = open()
        ledger.movements.stored.value = emptyList()

        ledger.movements.stored.value = listOf(lunch)

        assertEquals(lunch, vm.editing.stored)
    }

    @Test
    fun `a write that finds no movement says it is gone`() = runTest {
        val writes: List<EditTransactionIntent> =
            listOf(EditTransactionIntent.SaveClicked, EditTransactionIntent.DeleteClicked)

        writes.forEach { write: EditTransactionIntent ->
            val fresh = EditorLedger()
            fresh.movements.refusal = DomainException.NotFound("Transaction")
            val vm: EditTransactionViewModel = fresh.openEditor()
            vm.onIntent(EditTransactionIntent.AmountTyped(Money(2_500L)))

            vm.onIntent(write)

            assertEquals(EditTransactionPage.Gone, vm.state.value.page, "$write")
        }
    }

    @Test
    fun `a movement changed elsewhere keeps the edits over the new values`() = runTest {
        val vm: EditTransactionViewModel = open()
        vm.note("Menú")

        ledger.movements.stored.value = listOf(lunch.copy(amount = Money(900L)))
        vm.onIntent(EditTransactionIntent.SaveClicked)

        assertEquals(
            lunch.copy(amount = Money(900L), description = "Menú"),
            ledger.movements.stored.value.single(),
        )
    }

    @Test
    fun `a save before the page reads again keeps what was changed elsewhere`() = runTest {
        val vm: EditTransactionViewModel = open()
        vm.note("Menú")
        val changedElsewhere: Transaction = lunch.copy(
            amount = Money(900L),
            accountId = bcp.accountId,
            categoryId = transport.categoryId,
            occurredAt = LocalDateTime(2026, Month.DECEMBER, 6, 20, 15),
        )
        ledger.movements.readGate = CompletableDeferred()
        ledger.movements.stored.value = listOf(changedElsewhere)
        val shown: Transaction = vm.editing.stored

        vm.onIntent(EditTransactionIntent.SaveClicked)

        assertEquals(lunch, shown)
        assertEquals(changedElsewhere.copy(description = "Menú"), ledger.movements.stored.value.single())
    }

    @Test
    fun `a save before the page reads that the movement was deleted says it is gone`() = runTest {
        val vm: EditTransactionViewModel = open()
        vm.note("Menú")
        ledger.movements.readGate = CompletableDeferred()
        ledger.movements.stored.value = emptyList()

        vm.onIntent(EditTransactionIntent.SaveClicked)

        assertEquals(EditTransactionPage.Gone, vm.state.value.page)
        assertEquals(emptyList(), effects)
    }

    @Test
    fun `an amount left as it was follows a change made elsewhere`() = runTest {
        val vm: EditTransactionViewModel = open()
        vm.onIntent(EditTransactionIntent.AmountTyped(lunch.amount))

        ledger.movements.stored.value = listOf(lunch.copy(amount = Money(900L)))

        assertEquals(Money(900L), vm.editing.amount)
    }

    @Test
    fun `a picked category deleted elsewhere is no longer picked`() = runTest {
        val vm: EditTransactionViewModel = open()
        vm.pick(salary)

        ledger.categories.value -= salary

        assertEquals(food.toSelectable(), vm.editing.category)
        assertFalse(vm.editing.hasChanges)
    }

    @Test
    fun `a picked account deleted elsewhere is no longer picked`() = runTest {
        val vm: EditTransactionViewModel = open()
        vm.onIntent(EditTransactionIntent.AccountPicked(bcp.accountId))

        ledger.accounts.value -= bcp

        assertEquals(yape, vm.editing.account)
        assertFalse(vm.editing.hasChanges)
    }

    @Test
    fun `a movement whose category was deleted keeps its link on another change`() = runTest {
        ledger.categories.value -= food
        val vm: EditTransactionViewModel = open()
        val shown: EditTransactionPage.Editing = vm.editing

        vm.onIntent(EditTransactionIntent.AmountTyped(Money(2_500L)))
        vm.onIntent(EditTransactionIntent.SaveClicked)

        assertNull(shown.category)
        assertFalse(shown.hasChanges)
        assertEquals(food.categoryId, ledger.movements.stored.value.single().categoryId)
    }

    @Test
    fun `a movement without a category stays without one`() = runTest {
        val bare = EditorLedger(lunch.copy(categoryId = null))
        val vm: EditTransactionViewModel = bare.openEditor()

        vm.onIntent(EditTransactionIntent.AmountTyped(Money(2_500L)))
        vm.onIntent(EditTransactionIntent.SaveClicked)

        assertNull(bare.movements.updates.single().categoryId)
    }

    @Test
    fun `a created category is picked without saving`() = runTest {
        val vm: EditTransactionViewModel = open()

        vm.onIntent(petsPickedOnAnotherPage)

        assertEquals(pets.toSelectable(), vm.editing.category)
        assertEquals(emptyList(), ledger.movements.updates)
    }

    @Test
    fun `a category created before the page was read is picked once it is`() = runTest {
        ledger.movements.isReadable = false
        val vm: EditTransactionViewModel = open()
        advanceUntilIdle()
        vm.onIntent(petsPickedOnAnotherPage)
        ledger.movements.isReadable = true

        vm.onIntent(EditTransactionIntent.RetryClicked)

        assertEquals(pets.toSelectable(), vm.editing.category)
    }

    @Test
    fun `an account created before the page was read is picked once it is`() = runTest {
        ledger.movements.isReadable = false
        val vm: EditTransactionViewModel = open()
        advanceUntilIdle()
        vm.onIntent(EditTransactionIntent.PickedOnAnotherPage(EditTransactionIntent.AccountPicked(bcp.accountId)))
        ledger.movements.isReadable = true

        vm.onIntent(EditTransactionIntent.RetryClicked)

        assertEquals(bcp, vm.editing.account)
    }

    @Test
    fun `an account that is not in the catalog keeps the save disabled`() = runTest {
        val vm: EditTransactionViewModel = open()
        vm.note("Menú")
        val canSaveWithIt: Boolean = vm.editing.canSave

        ledger.accounts.value = listOf(bcp)
        vm.onIntent(EditTransactionIntent.SaveClicked)

        assertEquals(listOf(true, false), listOf(canSaveWithIt, vm.editing.canSave))
        assertEquals(emptyList(), ledger.movements.updates)
    }

    @Test
    fun `the row of the catalog replaces the category created here`() = runTest {
        val vm: EditTransactionViewModel = open()
        vm.onIntent(petsPickedOnAnotherPage)
        val asCreated: String? = vm.editing.category?.name

        ledger.categories.value += pets.copy(name = "Perros")

        assertEquals(listOf("Mascotas", "Perros"), listOf(asCreated, vm.editing.category?.name))
    }

    @Test
    fun `the categories of both types come in the pad's order`() = runTest {
        ledger.categories.value = listOf(food, salary, transport, refund)
        ledger.usages.timesUsed += mapOf(food to 1, transport to 3, refund to 2)

        val page: EditTransactionPage.Editing = open().editing

        fun namesOf(type: TransactionType): List<String> =
            page.categoriesMatching("o", type).map(SelectableCategory::name)
        assertEquals(listOf("Transporte", "Comida"), namesOf(TransactionType.Spend))
        assertEquals(listOf("Reembolso", "Sueldo"), namesOf(TransactionType.Income))
    }

    @Test
    fun `a save over a dead read keeps what was changed elsewhere`() = runTest {
        val vm: EditTransactionViewModel = open()
        vm.note("Menú")
        ledger.movements.isReadable = false
        ledger.movements.stored.value = listOf(lunch.copy(amount = Money(900L)))
        advanceUntilIdle()
        ledger.movements.isReadable = true
        ledger.movements.readGate = CompletableDeferred()
        val shown: Transaction = vm.editing.stored

        vm.onIntent(EditTransactionIntent.SaveClicked)

        assertEquals(lunch, shown)
        assertEquals(
            lunch.copy(amount = Money(900L), description = "Menú"),
            ledger.movements.stored.value.single(),
        )
    }

    @Test
    fun `a save that cannot read the movement is refused`() = runTest {
        val vm: EditTransactionViewModel = open()
        vm.note("Menú")
        ledger.movements.isReadable = false
        ledger.movements.stored.value = listOf(lunch.copy(amount = Money(900L)))
        advanceUntilIdle()

        vm.onIntent(EditTransactionIntent.SaveClicked)

        assertEquals(MovementWriteFailure.NotSaved, vm.editing.writing.failure)
        assertEquals("Menú", vm.editing.note)
        assertEquals(emptyList(), ledger.movements.updates)
    }

    @Test
    fun `a refused save goes over the new values once they are read`() = runTest {
        val vm: EditTransactionViewModel = open()
        vm.note("Menú")
        ledger.movements.isReadable = false
        ledger.movements.stored.value = listOf(lunch.copy(amount = Money(900L)))
        vm.onIntent(EditTransactionIntent.SaveClicked)

        ledger.movements.isReadable = true
        advanceUntilIdle()
        vm.onIntent(EditTransactionIntent.SaveClicked)

        assertEquals(
            lunch.copy(amount = Money(900L), description = "Menú"),
            ledger.movements.stored.value.single(),
        )
    }

    @Test
    fun `back with no change leaves`() = runTest {
        val vm: EditTransactionViewModel = open()

        vm.onIntent(EditTransactionIntent.BackClicked)

        assertEquals(listOf<EditTransactionEffect>(EditTransactionEffect.NavigateBack), effects)
    }

    @Test
    fun `back with changes asks before it leaves`() = runTest {
        val vm: EditTransactionViewModel = open()
        vm.onIntent(EditTransactionIntent.AmountTyped(Money(2_500L)))

        vm.onIntent(EditTransactionIntent.BackClicked)
        val asked: EditTransactionSheet? = vm.editing.sheet
        val leftUnasked: List<EditTransactionEffect> = effects.toList()
        vm.onIntent(EditTransactionIntent.LeaveConfirmed)

        assertEquals(EditTransactionSheet.LeaveUnsaved, asked)
        assertEquals(emptyList(), leftUnasked)
        assertEquals(listOf<EditTransactionEffect>(EditTransactionEffect.NavigateBack), effects)
        assertEquals(emptyList(), ledger.movements.updates)
    }

    @Test
    fun `staying keeps the changes`() = runTest {
        val vm: EditTransactionViewModel = open()
        vm.onIntent(EditTransactionIntent.AmountTyped(Money(2_500L)))
        vm.onIntent(EditTransactionIntent.BackClicked)

        vm.onIntent(EditTransactionIntent.SheetDismissed)

        assertNull(vm.editing.sheet)
        assertEquals(Money(2_500L), vm.editing.amount)
    }

    @Test
    fun `nothing is saved once leaving is confirmed`() = runTest {
        val vm: EditTransactionViewModel = open()
        vm.onIntent(EditTransactionIntent.AmountTyped(Money(2_500L)))
        vm.onIntent(EditTransactionIntent.BackClicked)
        vm.onIntent(EditTransactionIntent.LeaveConfirmed)

        vm.onIntent(EditTransactionIntent.SaveClicked)

        assertEquals(emptyList(), ledger.movements.updates)
        assertEquals(listOf<EditTransactionEffect>(EditTransactionEffect.NavigateBack), effects)
    }

    @Test
    fun `nothing is deleted once leaving is confirmed`() = runTest {
        val vm: EditTransactionViewModel = open()
        vm.onIntent(EditTransactionIntent.AmountTyped(Money(2_500L)))
        vm.onIntent(EditTransactionIntent.BackClicked)
        vm.onIntent(EditTransactionIntent.LeaveConfirmed)

        vm.onIntent(EditTransactionIntent.DeleteClicked)

        assertEquals(listOf<EditTransactionEffect>(EditTransactionEffect.NavigateBack), effects)
    }

    @Test
    fun `leaving is confirmed once`() = runTest {
        val vm: EditTransactionViewModel = open()
        vm.onIntent(EditTransactionIntent.AmountTyped(Money(2_500L)))

        repeat(2) {
            vm.onIntent(EditTransactionIntent.BackClicked)
            vm.onIntent(EditTransactionIntent.LeaveConfirmed)
        }

        assertEquals(listOf<EditTransactionEffect>(EditTransactionEffect.NavigateBack), effects)
    }

    @Test
    fun `nothing is saved while it asks before it leaves`() = runTest {
        val vm: EditTransactionViewModel = open()
        vm.onIntent(EditTransactionIntent.AmountTyped(Money(2_500L)))
        vm.onIntent(EditTransactionIntent.BackClicked)

        vm.onIntent(EditTransactionIntent.SaveClicked)
        vm.onIntent(EditTransactionIntent.LeaveConfirmed)

        assertEquals(emptyList(), ledger.movements.updates)
        assertEquals(listOf<EditTransactionEffect>(EditTransactionEffect.NavigateBack), effects)
    }

    @Test
    fun `nothing is deleted while it asks before it leaves`() = runTest {
        val vm: EditTransactionViewModel = open()
        vm.onIntent(EditTransactionIntent.AmountTyped(Money(2_500L)))
        vm.onIntent(EditTransactionIntent.BackClicked)

        vm.onIntent(EditTransactionIntent.DeleteClicked)
        vm.onIntent(EditTransactionIntent.LeaveConfirmed)

        assertEquals(listOf<EditTransactionEffect>(EditTransactionEffect.NavigateBack), effects)
    }

    @Test
    fun `a save after staying is written at once`() = runTest {
        val vm: EditTransactionViewModel = open()
        vm.onIntent(EditTransactionIntent.AmountTyped(Money(2_500L)))
        vm.onIntent(EditTransactionIntent.BackClicked)
        vm.onIntent(EditTransactionIntent.SheetDismissed)

        vm.onIntent(EditTransactionIntent.SaveClicked)

        assertEquals(listOf<EditTransactionEffect>(EditTransactionEffect.MovementSaved), effects)
    }

    @Test
    fun `leaving after a failed save stores nothing`() = runTest {
        ledger.movements.refusal = locked
        val vm: EditTransactionViewModel = open()
        vm.onIntent(EditTransactionIntent.AmountTyped(Money(2_500L)))
        vm.onIntent(EditTransactionIntent.SaveClicked)
        ledger.movements.refusal = null
        vm.onIntent(EditTransactionIntent.BackClicked)

        vm.onIntent(EditTransactionIntent.LeaveConfirmed)

        assertEquals(listOf(lunch), ledger.movements.stored.value)
        assertEquals(listOf<EditTransactionEffect>(EditTransactionEffect.NavigateBack), effects)
    }

    @Test
    fun `only a saved spend is split`() = runTest {
        val vm: EditTransactionViewModel = open()
        vm.onIntent(EditTransactionIntent.SplitClicked)
        val opened: List<EditTransactionEffect> = effects.toList()

        vm.onIntent(EditTransactionIntent.AmountTyped(Money(2_500L)))
        vm.onIntent(EditTransactionIntent.SplitClicked)

        assertEquals(listOf<EditTransactionEffect>(EditTransactionEffect.OpenSplit), opened)
        assertEquals(opened, effects)
        assertEquals(SplitOffer.AfterSaving, vm.editing.splitOffer)
    }

    @Test
    fun `the split follows the type on the page`() = runTest {
        val paid: Transaction = lunch.copy(type = TransactionType.Income, categoryId = salary.categoryId)
        val vm: EditTransactionViewModel = EditorLedger(paid).openEditor()
        val whileIncome: SplitOffer = vm.editing.splitOffer

        vm.pick(food)

        assertEquals(listOf(SplitOffer.None, SplitOffer.AfterSaving), listOf(whileIncome, vm.editing.splitOffer))
    }

    @Test
    fun `a retry goes from the failure to loading and to the movement`() = runTest {
        ledger.movements.isReadable = false
        val vm: EditTransactionViewModel = open()
        advanceUntilIdle()
        val pages: MutableList<EditTransactionPage> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.state.collect { pages += it.page } }
        ledger.movements.isReadable = true

        vm.onIntent(EditTransactionIntent.RetryClicked)

        assertEquals(listOf(EditTransactionPage.Unreadable, EditTransactionPage.Loading, vm.editing), pages)
        assertEquals(lunch, vm.editing.stored)
    }

    @Test
    fun `a failed read keeps the movement on the page`() = runTest {
        val vm: EditTransactionViewModel = open()
        ledger.movements.isReadable = false
        ledger.movements.stored.value = listOf(lunch.copy(amount = Money(900L)))
        advanceUntilIdle()
        val kept: Transaction = vm.editing.stored
        ledger.movements.isReadable = true

        vm.onIntent(EditTransactionIntent.SheetRequested(EditTransactionSheet.Day))

        assertEquals(lunch, kept)
        assertEquals(Money(900L), vm.editing.stored.amount)
    }

    @Test
    fun `today follows midnight`() = runTest {
        val vm: EditTransactionViewModel = open()

        ledger.today.value = LocalDate(2026, Month.DECEMBER, 28)

        assertEquals(LocalDate(2026, Month.DECEMBER, 28), vm.state.value.today)
    }

    @Test
    fun `a searched name is created in the type on the page`() = runTest {
        val vm: EditTransactionViewModel = open()
        val fromASpend: NewCategoryRequest = vm.editing.newCategoryFor(" comida")

        vm.pick(salary)

        assertEquals(NewCategoryRequest(CategoryType.Spend, name = "", amountToSave = null), fromASpend)
        assertEquals(
            NewCategoryRequest(CategoryType.Income, name = "Comida", amountToSave = null),
            vm.editing.newCategoryFor(" comida"),
        )
    }

    private fun TestScope.open(): EditTransactionViewModel = ledger.openEditor().also { vm ->
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.effect.toList(effects) }
    }
}
