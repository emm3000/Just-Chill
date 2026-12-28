package com.emm.justchill.feature.category

import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryRepository
import com.emm.justchill.core.domain.category.CategoryUpdate
import com.emm.justchill.core.domain.category.DeleteCategoryUseCase
import com.emm.justchill.core.domain.category.MovementCounts
import com.emm.justchill.core.domain.category.MovementCountsRepository
import com.emm.justchill.core.domain.category.UpdateCategoryUseCase
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.testing.MainDispatcherRule
import com.emm.justchill.core.testing.failedRead
import com.emm.justchill.core.testing.readThatFailsAfter
import com.emm.justchill.core.testing.unfinishedRead
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val WRITE_FAILURE: String = "Hubo un problema guardando tu data"

class CategoriesViewModelTest {

    private val testDispatcher: TestDispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule: MainDispatcherRule = MainDispatcherRule(testDispatcher)

    private val categoryRepository: CategoryRepository = mockk<CategoryRepository>()
    private val movementCountsRepository: MovementCountsRepository = mockk<MovementCountsRepository>()

    private val groceries: Category = category(id = "cat-1", name = "Mercado")

    private fun categoriesViewModel(
        categories: Flow<List<Category>> = flowOf(listOf(groceries)),
        counts: Flow<MovementCounts> = flowOf(MovementCounts(emptyMap(), uncategorizedSpends = 0)),
    ): CategoriesViewModel {
        every { categoryRepository.all() } returns categories
        every { movementCountsRepository.movementCounts() } returns counts
        return CategoriesViewModel(
            categoryRepository,
            movementCountsRepository,
            UpdateCategoryUseCase(categoryRepository),
            DeleteCategoryUseCase(categoryRepository),
        )
    }

    @Test
    fun `nothing is loaded until both reads end`() = runTest {
        val viewModels: List<CategoriesViewModel> = listOf(
            categoriesViewModel(categories = unfinishedRead()),
            categoriesViewModel(counts = unfinishedRead()),
        )

        advanceUntilIdle()

        viewModels.forEach { viewModel: CategoriesViewModel ->
            assertFalse(viewModel.state.value.isLoaded)
            assertFalse(viewModel.state.value.isUnreadable)
        }
    }

    @Test
    fun `either read failing is announced once`() = runTest {
        val viewModels: List<CategoriesViewModel> = listOf(
            categoriesViewModel(categories = failedRead()),
            categoriesViewModel(counts = failedRead()),
        )

        viewModels.forEach { viewModel: CategoriesViewModel ->
            val effects: List<CategoriesEffect> = recordEffects(viewModel)
            advanceUntilIdle()

            assertEquals(listOf<CategoriesEffect>(CategoriesEffect.ShowMessage("No pudimos leer tu data")), effects)
        }
    }

    @Test
    fun `either read failing leaves the page unreadable`() = runTest {
        val viewModels: List<CategoriesViewModel> = listOf(
            categoriesViewModel(categories = failedRead()),
            categoriesViewModel(counts = failedRead()),
        )

        advanceUntilIdle()

        viewModels.forEach { viewModel: CategoriesViewModel ->
            assertTrue(viewModel.state.value.isUnreadable)
        }
    }

    @Test
    fun `a category shows how many movements it has`() = runTest {
        val viewModel: CategoriesViewModel =
            categoriesViewModel(counts = flowOf(MovementCounts(mapOf(groceries.categoryId to 3), 0)))

        advanceUntilIdle()

        assertEquals(listOf("3 mov."), viewModel.state.value.spendRows.map(CategoryRowUi::movementCountLabel))
    }

    @Test
    fun `a category the counts leave out shows none`() = runTest {
        val viewModel: CategoriesViewModel = categoriesViewModel(counts = flowOf(MovementCounts(emptyMap(), 2)))

        advanceUntilIdle()

        assertEquals(listOf("0 mov."), viewModel.state.value.spendRows.map(CategoryRowUi::movementCountLabel))
    }

    @Test
    fun `the row of no category shows its spends`() = runTest {
        val viewModel: CategoriesViewModel = categoriesViewModel(counts = flowOf(MovementCounts(emptyMap(), 2)))

        advanceUntilIdle()

        assertEquals("2 mov.", viewModel.state.value.uncategorizedCountLabel)
    }

    @Test
    fun `categories read as none are loaded`() = runTest {
        val viewModel: CategoriesViewModel = categoriesViewModel(categories = flowOf(emptyList()))

        advanceUntilIdle()

        assertTrue(viewModel.state.value.isLoaded)
    }

    @Test
    fun `a read that fails after one that succeeded keeps the categories`() = runTest {
        val viewModel: CategoriesViewModel = categoriesViewModel(categories = readThatFailsAfter(listOf(groceries)))
        val effects: List<CategoriesEffect> = recordEffects(viewModel)

        advanceUntilIdle()

        assertEquals(listOf<CategoriesEffect>(CategoriesEffect.ShowMessage("No pudimos leer tu data")), effects)
        assertTrue(viewModel.state.value.isLoaded)
        assertEquals(listOf(groceries), viewModel.state.value.categories)
    }

    private fun TestScope.recordEffects(viewModel: CategoriesViewModel): List<CategoriesEffect> {
        val effects: MutableList<CategoriesEffect> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.effect.collect { effects += it } }
        return effects
    }

    private fun TestScope.openRename(typedName: String): CategoriesViewModel {
        val viewModel: CategoriesViewModel = categoriesViewModel()
        advanceUntilIdle()
        viewModel.onIntent(CategoriesIntent.OnEditClick(groceries))
        viewModel.onIntent(CategoriesIntent.OnEditNameChange(typedName))
        return viewModel
    }

    private fun TestScope.confirmRename(viewModel: CategoriesViewModel) {
        viewModel.onIntent(CategoriesIntent.OnEditConfirm)
        advanceUntilIdle()
    }

    private fun failedWrite(): DomainException = DomainException.DatabaseError(IllegalStateException("disk full"))

    @Test
    fun `a rename that fails keeps the typed name`() = runTest {
        coEvery { categoryRepository.update(any(), any()) } throws failedWrite()
        val viewModel: CategoriesViewModel = openRename(typedName = "Ahorros")

        confirmRename(viewModel)

        assertEquals("Ahorros", viewModel.state.value.edit?.name)
    }

    @Test
    fun `a rename that fails says why in its dialog`() = runTest {
        coEvery { categoryRepository.update(any(), any()) } throws failedWrite()
        val viewModel: CategoriesViewModel = openRename(typedName = "Ahorros")

        confirmRename(viewModel)

        assertEquals(WRITE_FAILURE, viewModel.state.value.edit?.failureMessage)
    }

    @Test
    fun `a failure told in the dialog is not told again on the page behind it`() = runTest {
        coEvery { categoryRepository.update(any(), any()) } throws failedWrite()
        val viewModel: CategoriesViewModel = openRename(typedName = "Ahorros")
        val effects: List<CategoriesEffect> = recordEffects(viewModel)

        confirmRename(viewModel)

        assertEquals(WRITE_FAILURE, viewModel.state.value.edit?.failureMessage)
        assertEquals(emptyList(), effects)
    }

    @Test
    fun `a blank name is refused in the dialog`() = runTest {
        val viewModel: CategoriesViewModel = openRename(typedName = "   ")

        confirmRename(viewModel)

        assertEquals("El nombre no puede estar vacío", viewModel.state.value.edit?.failureMessage)
        assertEquals("   ", viewModel.state.value.edit?.name)
    }

    @Test
    fun `a new try takes the last failure out of the dialog`() = runTest {
        coEvery { categoryRepository.update(any(), any()) } throws failedWrite()
        val viewModel: CategoriesViewModel = openRename(typedName = "Ahorros")
        confirmRename(viewModel)
        assertEquals(1, viewModel.state.value.edit?.failureCount)
        coEvery { categoryRepository.update(any(), any()) } coAnswers { awaitCancellation() }

        confirmRename(viewModel)

        val editInFlight: CategoryEditUi = checkNotNull(viewModel.state.value.edit)
        assertTrue(editInFlight.isSaving)
        assertNull(editInFlight.failureMessage)
    }

    @Test
    fun `typing takes the last failure out of the dialog`() = runTest {
        coEvery { categoryRepository.update(any(), any()) } throws failedWrite()
        val viewModel: CategoriesViewModel = openRename(typedName = "Ahorros")
        confirmRename(viewModel)
        assertEquals(1, viewModel.state.value.edit?.failureCount)

        viewModel.onIntent(CategoriesIntent.OnEditNameChange("Ahorro"))

        assertNull(checkNotNull(viewModel.state.value.edit).failureMessage)
    }

    @Test
    fun `a rename that failed can be saved on the next try`() = runTest {
        coEvery { categoryRepository.update(any(), any()) } throws failedWrite()
        val viewModel: CategoriesViewModel = openRename(typedName = "Ahorros")
        confirmRename(viewModel)
        coEvery { categoryRepository.update(any(), any()) } returns Unit

        confirmRename(viewModel)

        coVerify(exactly = 2) { categoryRepository.update(groceries.categoryId, any()) }
        assertNull(viewModel.state.value.edit)
    }

    @Test
    fun `failing twice in the same words is two failures`() = runTest {
        coEvery { categoryRepository.update(any(), any()) } throws failedWrite()
        val viewModel: CategoriesViewModel = openRename(typedName = "Ahorros")

        confirmRename(viewModel)
        confirmRename(viewModel)

        assertEquals(WRITE_FAILURE, viewModel.state.value.edit?.failureMessage)
        assertEquals(2, viewModel.state.value.edit?.failureCount)
    }

    @Test
    fun `a second tap while saving does not save twice`() = runTest {
        val gate: CompletableDeferred<Unit> = CompletableDeferred()
        coEvery { categoryRepository.update(any(), any()) } coAnswers { gate.await() }
        val viewModel: CategoriesViewModel = openRename(typedName = "Ahorros")

        repeat(2) { viewModel.onIntent(CategoriesIntent.OnEditConfirm) }
        advanceUntilIdle()
        gate.complete(Unit)
        advanceUntilIdle()

        coVerify(exactly = 1) { categoryRepository.update(groceries.categoryId, any()) }
    }

    @Test
    fun `a rename that works closes its dialog`() = runTest {
        coEvery { categoryRepository.update(any(), any()) } returns Unit
        val viewModel: CategoriesViewModel = openRename(typedName = "Ahorros")
        assertEquals("Ahorros", viewModel.state.value.edit?.name)

        confirmRename(viewModel)

        assertNull(viewModel.state.value.edit)
    }

    @Test
    fun `a rename keeps the look of the category`() = runTest {
        coEvery { categoryRepository.update(any(), any()) } returns Unit
        val viewModel: CategoriesViewModel = openRename(typedName = "Ahorros")

        confirmRename(viewModel)

        coVerify { categoryRepository.update(any(), CategoryUpdate("Ahorros", groceries.icon, groceries.color)) }
    }

    @Test
    fun `a dismissal while saving waits for the save to say how it ended`() = runTest {
        val gate: CompletableDeferred<Unit> = CompletableDeferred()
        coEvery { categoryRepository.update(any(), any()) } coAnswers { gate.await() }
        val viewModel: CategoriesViewModel = openRename(typedName = "Ahorros")
        confirmRename(viewModel)

        viewModel.onIntent(CategoriesIntent.OnEditDismiss)
        gate.completeExceptionally(failedWrite())
        advanceUntilIdle()

        assertEquals("Ahorros", viewModel.state.value.edit?.name)
        assertEquals(WRITE_FAILURE, viewModel.state.value.edit?.failureMessage)
    }

    @Test
    fun `a read that fails under the edit dialog waits for the dialog to close`() = runTest {
        val viewModel: CategoriesViewModel = openRenameWhoseReadFails()
        val effects: List<CategoriesEffect> = recordEffects(viewModel)

        advanceUntilIdle()

        assertTrue(viewModel.state.value.hasReadFailed)
        assertNull(checkNotNull(viewModel.state.value.edit).failureMessage)
        assertEquals(emptyList(), effects)
    }

    @Test
    fun `a read that failed under the edit dialog is told on the page once the rename is saved`() = runTest {
        coEvery { categoryRepository.update(any(), any()) } returns Unit
        val viewModel: CategoriesViewModel = openRenameWhoseReadFails()
        val effects: List<CategoriesEffect> = recordEffects(viewModel)
        advanceUntilIdle()

        confirmRename(viewModel)

        assertEquals(toldReadFailure, effects)
    }

    @Test
    fun `a failed try does not lose a read that failed under the edit dialog`() = runTest {
        coEvery { categoryRepository.update(any(), any()) } throws failedWrite()
        val viewModel: CategoriesViewModel = openRenameWhoseReadFails()
        val effects: List<CategoriesEffect> = recordEffects(viewModel)
        advanceUntilIdle()
        confirmRename(viewModel)
        assertEquals(WRITE_FAILURE, viewModel.state.value.edit?.failureMessage)

        viewModel.onIntent(CategoriesIntent.OnEditDismiss)
        advanceUntilIdle()

        assertEquals(toldReadFailure, effects)
    }

    @Test
    fun `a read failure told as the edit dialog closed is not told at the next close`() = runTest {
        val viewModel: CategoriesViewModel = openRenameWhoseReadFails()
        val effects: List<CategoriesEffect> = recordEffects(viewModel)
        advanceUntilIdle()

        repeat(2) {
            viewModel.onIntent(CategoriesIntent.OnEditDismiss)
            viewModel.onIntent(CategoriesIntent.OnEditClick(groceries))
            advanceUntilIdle()
        }

        assertEquals(toldReadFailure, effects)
    }

    private fun TestScope.openRenameWhoseReadFails(): CategoriesViewModel {
        val viewModel: CategoriesViewModel = categoriesViewModel(categories = readThatFailsAfter(listOf(groceries)))
        runCurrent()
        viewModel.onIntent(CategoriesIntent.OnEditClick(groceries))
        return viewModel
    }

    private val toldReadFailure: List<CategoriesEffect> =
        listOf(CategoriesEffect.ShowMessage("No pudimos leer tu data"))

    @Test
    fun `asking to delete from the edit dialog takes its place`() = runTest {
        val viewModel: CategoriesViewModel = openRename(typedName = "Ahorros")

        viewModel.onIntent(CategoriesIntent.OnDeleteClick(groceries))

        assertEquals(groceries, viewModel.state.value.pendingDelete)
        assertNull(viewModel.state.value.edit)
    }

    @Test
    fun `asking to delete while a rename is saving does nothing`() = runTest {
        coEvery { categoryRepository.update(any(), any()) } coAnswers { awaitCancellation() }
        val viewModel: CategoriesViewModel = openRename(typedName = "Ahorros")
        confirmRename(viewModel)

        viewModel.onIntent(CategoriesIntent.OnDeleteClick(groceries))

        assertEquals(true, viewModel.state.value.edit?.isSaving)
        assertNull(viewModel.state.value.pendingDelete)
    }

    @Test
    fun `a read that failed under the edit dialog also waits for the delete dialog that follows it`() = runTest {
        val viewModel: CategoriesViewModel = openRenameWhoseReadFails()
        val effects: List<CategoriesEffect> = recordEffects(viewModel)
        advanceUntilIdle()

        viewModel.onIntent(CategoriesIntent.OnDeleteClick(groceries))
        advanceUntilIdle()
        val effectsUnderTheDeleteDialog: List<CategoriesEffect> = effects.toList()
        viewModel.onIntent(CategoriesIntent.OnDeleteDismiss)
        advanceUntilIdle()

        assertEquals(emptyList(), effectsUnderTheDeleteDialog)
        assertEquals(toldReadFailure, effects)
    }
}
