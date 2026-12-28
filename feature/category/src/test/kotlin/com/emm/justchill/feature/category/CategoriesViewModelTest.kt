package com.emm.justchill.feature.category

import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryRepository
import com.emm.justchill.core.domain.category.DeleteCategoryUseCase
import com.emm.justchill.core.domain.category.UpdateCategoryUseCase
import com.emm.justchill.core.domain.transaction.TransactionRepository
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import com.emm.justchill.core.testing.MainDispatcherRule
import com.emm.justchill.core.testing.failedRead
import com.emm.justchill.core.testing.readThatFailsAfter
import com.emm.justchill.core.testing.unfinishedRead
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CategoriesViewModelTest {

    private val testDispatcher: TestDispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule: MainDispatcherRule = MainDispatcherRule(testDispatcher)

    private val categoryRepository: CategoryRepository = mockk<CategoryRepository>()
    private val transactionRepository: TransactionRepository = mockk<TransactionRepository>()

    private val groceries: Category = category(id = "cat-1", name = "Mercado")

    private fun categoriesViewModel(
        categories: Flow<List<Category>> = flowOf(listOf(groceries)),
        movements: Flow<List<TransactionWithCategory>> = flowOf(emptyList()),
    ): CategoriesViewModel {
        every { categoryRepository.all() } returns categories
        every { transactionRepository.fetchAllWithCategory() } returns movements
        return CategoriesViewModel(
            categoryRepository,
            transactionRepository,
            UpdateCategoryUseCase(categoryRepository),
            DeleteCategoryUseCase(categoryRepository),
        )
    }

    @Test
    fun `a refused rename closes its dialog and says why once, as a refused delete does`() = runTest {
        val viewModel: CategoriesViewModel = categoriesViewModel()
        val dialogs: MutableList<Pair<Category?, String>> = mutableListOf()
        val effects: MutableList<CategoriesEffect> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.state.map { it.pendingEdit to it.editName }.distinctUntilChanged().collect { dialogs += it }
        }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.effect.collect { effects += it }
        }

        viewModel.onIntent(CategoriesIntent.OnEditClick(groceries))
        viewModel.onIntent(CategoriesIntent.OnEditNameChange("   "))
        viewModel.onIntent(CategoriesIntent.OnEditConfirm)
        advanceUntilIdle()

        assertEquals(listOf(null to "", groceries to "Mercado", groceries to "   ", null to ""), dialogs)
        assertEquals(
            listOf<CategoriesEffect>(CategoriesEffect.ShowMessage("El nombre no puede estar vacío")),
            effects,
        )
    }

    @Test
    fun `nothing is loaded until both reads end`() = runTest {
        val viewModels: List<CategoriesViewModel> = listOf(
            categoriesViewModel(categories = unfinishedRead()),
            categoriesViewModel(movements = unfinishedRead()),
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
            categoriesViewModel(movements = failedRead()),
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
            categoriesViewModel(movements = failedRead()),
        )

        advanceUntilIdle()

        viewModels.forEach { viewModel: CategoriesViewModel ->
            assertTrue(viewModel.state.value.isUnreadable)
        }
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
}
