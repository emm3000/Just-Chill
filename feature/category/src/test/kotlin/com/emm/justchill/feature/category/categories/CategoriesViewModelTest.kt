package com.emm.justchill.feature.category.categories

import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.testing.MainDispatcherRule
import com.emm.justchill.feature.category.FakeCategoryRepository
import com.emm.justchill.feature.category.FakeMovementCountsRepository
import com.emm.justchill.feature.category.category
import com.emm.justchill.feature.category.food
import com.emm.justchill.feature.category.salary
import com.emm.justchill.feature.category.transport
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class CategoriesViewModelTest {

    @get:Rule
    val mainDispatcherRule: MainDispatcherRule = MainDispatcherRule(StandardTestDispatcher())

    private val repository = FakeCategoryRepository(transport, salary, food)
    private val counts = FakeMovementCountsRepository(
        byCategory = mapOf(food.categoryId to 142, transport.categoryId to 1),
        uncategorizedSpends = 2,
    )

    @Test
    fun `spends come first, the most used on top`() = runTest {
        val page: CategoriesPageUi.Rows = openPage().rows()

        assertEquals(
            listOf("Comida" to "142 movimientos", "Transporte" to "1 movimiento"),
            page.rows.map { row: CategoryRowUi -> row.name to row.movementCount },
        )
        assertEquals("2 movimientos", page.uncategorizedCount)
    }

    @Test
    fun `categories used as much go by name whatever its case or accents`() = runTest {
        repository.ledger.value = listOf(category("z", "zapatos"), category("e", "Élite"), category("g", "Gym"))

        assertEquals(listOf("Élite", "Gym", "zapatos"), openPage().rows().rows.map(CategoryRowUi::name))
    }

    @Test
    fun `incomes are the other list, with no row for what has no category`() = runTest {
        val viewModel: CategoriesViewModel = openPage()

        viewModel.onIntent(CategoriesIntent.TypePicked(CategoryType.Income))

        assertEquals(listOf("Sueldo"), viewModel.rows().rows.map(CategoryRowUi::name))
        assertNull(viewModel.rows().uncategorizedCount)
    }

    @Test
    fun `no movement without a category draws no row for them`() = runTest {
        counts.counts.value = counts.counts.value.copy(uncategorizedSpends = 0)

        assertNull(openPage().rows().uncategorizedCount)
    }

    @Test
    fun `an empty list is empty while the other has categories`() = runTest {
        repository.ledger.value = listOf(salary)

        assertEquals(CategoriesPageUi.Empty(uncategorizedCount = "2 movimientos"), openPage().state.value.page)
    }

    @Test
    fun `a new category is made of the type on screen`() = runTest {
        val viewModel: CategoriesViewModel = openPage()
        viewModel.onIntent(CategoriesIntent.TypePicked(CategoryType.Income))

        viewModel.onIntent(CategoriesIntent.AddCategoryClicked)

        assertEquals(CategoriesEffect.NavigateToAddCategory(CategoryType.Income), viewModel.effect.first())
    }

    @Test
    fun `a read that failed is read again when the page is shown`() = runTest {
        repository.isReadable = false
        val viewModel: CategoriesViewModel = openPage()
        repository.isReadable = true

        viewModel.onIntent(CategoriesIntent.ScreenShown)
        advanceUntilIdle()

        assertFalse(viewModel.rows().hasFailedRead)
    }

    @Test
    fun `a retry goes from the failure to loading and to the rows`() = runTest {
        repository.isReadable = false
        val viewModel: CategoriesViewModel = openPage()
        val pages: List<CategoriesPageUi> = pagesOf(viewModel)
        repository.isReadable = true

        viewModel.onIntent(CategoriesIntent.RetryClicked)
        advanceUntilIdle()

        assertEquals(listOf(CategoriesPageUi.Unreadable, CategoriesPageUi.Loading, viewModel.rows()), pages)
    }

    @Test
    fun `a retry that fails too goes back to the failure`() = runTest {
        repository.isReadable = false
        val viewModel: CategoriesViewModel = openPage()
        val pages: List<CategoriesPageUi> = pagesOf(viewModel)

        viewModel.onIntent(CategoriesIntent.RetryClicked)
        advanceUntilIdle()

        assertEquals(
            listOf(CategoriesPageUi.Unreadable, CategoriesPageUi.Loading, CategoriesPageUi.Unreadable),
            pages,
        )
    }

    @Test
    fun `old rows and their notice stay in sight until the retry answers`() = runTest {
        val viewModel: CategoriesViewModel = openPage()
        failTheNextRead()
        val oldRows: CategoriesPageUi.Rows = viewModel.rows()
        val pages: List<CategoriesPageUi> = pagesOf(viewModel)
        repository.isReadable = true

        viewModel.onIntent(CategoriesIntent.RetryClicked)
        advanceUntilIdle()

        assertTrue(oldRows.hasFailedRead)
        assertEquals(listOf("Comida", "Transporte"), oldRows.rows.map(CategoryRowUi::name))
        assertEquals(listOf<CategoriesPageUi>(oldRows, viewModel.rows()), pages)
        assertEquals(listOf("Comida"), viewModel.rows().rows.map(CategoryRowUi::name))
    }

    @Test
    fun `a list that had no categories never says so while it is read again`() = runTest {
        repository.ledger.value = listOf(food, transport)
        val viewModel: CategoriesViewModel = openPage()
        viewModel.onIntent(CategoriesIntent.TypePicked(CategoryType.Income))
        failTheNextRead()

        viewModel.onIntent(CategoriesIntent.RetryClicked)

        assertEquals(CategoriesPageUi.Loading, viewModel.state.value.page)
    }

    @Test
    fun `rows already read stay under a failed read`() {
        val counted = CountedCategories(listOf(food), counts.counts.value)

        val page: CategoriesPageUi = CategoriesUiState(counted = counted, hasFailedRead = true).page

        assertTrue(assertIs<CategoriesPageUi.Rows>(page).hasFailedRead)
    }

    private fun TestScope.openPage(): CategoriesViewModel {
        val viewModel = CategoriesViewModel(repository, counts)
        advanceUntilIdle()
        return viewModel
    }

    private fun TestScope.failTheNextRead() {
        repository.isReadable = false
        repository.ledger.value = listOf(food)
        advanceUntilIdle()
    }

    private fun TestScope.pagesOf(viewModel: CategoriesViewModel): List<CategoriesPageUi> {
        val pages: MutableList<CategoriesPageUi> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.state.map { state: CategoriesUiState -> state.page }.toList(pages)
        }
        return pages
    }

    private fun CategoriesViewModel.rows(): CategoriesPageUi.Rows = assertIs<CategoriesPageUi.Rows>(state.value.page)
}
