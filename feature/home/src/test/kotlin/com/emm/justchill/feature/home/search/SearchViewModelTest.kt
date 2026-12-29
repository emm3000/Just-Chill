package com.emm.justchill.feature.home.search

import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.category.GetCategoryOrderUseCase
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.transaction.TransactionFilter
import com.emm.justchill.core.presentation.category.SelectableCategory
import com.emm.justchill.core.testing.FakeTodayFlow
import com.emm.justchill.core.testing.MainDispatcherRule
import com.emm.justchill.feature.home.DayTransactionUi
import com.emm.justchill.feature.home.december
import com.emm.justchill.feature.home.foodCategory
import com.emm.justchill.feature.home.november
import com.emm.justchill.feature.home.salaryCategory
import com.emm.justchill.feature.home.search.SearchIntent.SheetIntent
import com.emm.justchill.feature.home.spend
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class SearchViewModelTest {

    private val dispatcher: TestDispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule: MainDispatcherRule = MainDispatcherRule(dispatcher)

    private val today: MutableStateFlow<LocalDate> = MutableStateFlow(december(27))
    private val ledger: FakeTransactionSearchRepository = FakeTransactionSearchRepository(
        taxi(december(22), 1_800L),
        taxi(november(6), 2_600L, note = "Taxi al aeropuerto"),
        spend(december(20), 1_250L),
    )
    private val categories: FakeCategories = FakeCategories(foodCategory, carCategory, salaryCategory)

    @Test
    fun `a word finds the movements of every month`() = runTest(dispatcher) {
        val vm: SearchViewModel = openSearch()

        type(vm, "taxi")

        assertEquals(listOf("Taxi", "Taxi al aeropuerto"), vm.foundTitles())
    }

    @Test
    fun `typing fast reads once for the last word`() = runTest(dispatcher) {
        val vm: SearchViewModel = openSearch()

        listOf("t", "ta", "tax", "taxi").forEach { query: String ->
            vm.onIntent(SearchIntent.QueryChanged(query))
            advanceTimeBy(100.milliseconds)
        }
        advanceUntilIdle()

        assertEquals(listOf(TransactionFilter(query = "taxi")), ledger.asked)
    }

    @Test
    fun `the read before stops at the first letter of another word`() = runTest(dispatcher) {
        val vm: SearchViewModel = openSearch()
        type(vm, "taxi")
        assertTrue(ledger.left.isEmpty())

        vm.onIntent(SearchIntent.QueryChanged("taxi a"))
        runCurrent()

        assertEquals(listOf(TransactionFilter(query = "taxi")), ledger.left)
    }

    @Test
    fun `a late answer never lands on another word`() = runTest(dispatcher) {
        ledger.delays["comida"] = 1.seconds
        val vm: SearchViewModel = openSearch()
        val shown: List<SearchPage> = recordPages(vm)
        vm.onIntent(SearchIntent.QueryChanged("comida"))
        advanceTimeBy(900.milliseconds)

        type(vm, "taxi")

        val askedOfShown: List<TransactionFilter> =
            shown.filterIsInstance<SearchPage.Found>().map { page: SearchPage.Found -> page.results.asked }
        assertEquals(listOf(TransactionFilter(query = "taxi")), askedOfShown)
    }

    @Test
    fun `spaces only are nothing asked`() = runTest(dispatcher) {
        val vm: SearchViewModel = openSearch()

        type(vm, "   ")

        assertEquals(SearchPage.NothingAsked, vm.state.value.page)
        assertTrue(ledger.asked.isEmpty())
    }

    @Test
    fun `a space after the word does not read again`() = runTest(dispatcher) {
        val vm: SearchViewModel = openSearch()
        type(vm, "taxi")

        type(vm, "taxi ")

        assertEquals(1, ledger.asked.size)
        assertEquals("taxi ", vm.state.value.filter.query)
    }

    @Test
    fun `a category without a word finds its movements`() = runTest(dispatcher) {
        val vm: SearchViewModel = openSearch()

        toggle(vm, carCategory)

        assertEquals(listOf("Taxi", "Taxi al aeropuerto"), vm.foundTitles())
    }

    @Test
    fun `several categories are searched together`() = runTest(dispatcher) {
        val vm: SearchViewModel = openSearch()

        toggle(vm, carCategory)
        toggle(vm, foodCategory)

        assertEquals(setOf(CategoryId("car"), CategoryId("food")), ledger.asked.last().categoryIds)
    }

    @Test
    fun `a category pressed again leaves the filter`() = runTest(dispatcher) {
        val vm: SearchViewModel = openSearch()
        toggle(vm, carCategory)

        toggle(vm, carCategory)

        assertEquals(SearchPage.NothingAsked, vm.state.value.page)
    }

    @Test
    fun `clearing the word takes its results away at once`() = runTest(dispatcher) {
        val vm: SearchViewModel = openSearch()
        type(vm, "taxi")

        vm.onIntent(SearchIntent.QueryChanged(""))

        assertEquals(SearchPage.NothingAsked, vm.state.value.page)
    }

    @Test
    fun `a word typed after clearing does not bring the old results back`() = runTest(dispatcher) {
        val vm: SearchViewModel = openSearch()
        type(vm, "taxi")
        type(vm, "")

        vm.onIntent(SearchIntent.QueryChanged("comida"))
        runCurrent()

        assertEquals(SearchPage.Loading, vm.state.value.page)
    }

    @Test
    fun `the results stay while another word is read`() = runTest(dispatcher) {
        val vm: SearchViewModel = openSearch()
        type(vm, "taxi")

        vm.onIntent(SearchIntent.QueryChanged("taxi al"))
        runCurrent()

        assertEquals(listOf("Taxi", "Taxi al aeropuerto"), vm.foundTitles())
    }

    @Test
    fun `quitting the filters keeps the word`() = runTest(dispatcher) {
        val vm: SearchViewModel = openSearch()
        type(vm, "taxi")
        toggle(vm, foodCategory)

        vm.onIntent(SearchIntent.FiltersCleared)
        advanceUntilIdle()

        assertEquals(TransactionFilter(query = "taxi"), vm.state.value.asked)
        assertEquals(listOf("Taxi", "Taxi al aeropuerto"), vm.foundTitles())
    }

    @Test
    fun `a deleted category leaves the filter`() = runTest(dispatcher) {
        val vm: SearchViewModel = openSearch()
        type(vm, "taxi")
        toggle(vm, foodCategory)
        assertIs<SearchPage.NothingFound>(vm.state.value.page)

        categories.stored.value = listOf(carCategory)
        advanceUntilIdle()

        assertEquals(emptyList(), vm.state.value.chosenCategories)
        assertEquals(listOf("Taxi", "Taxi al aeropuerto"), vm.foundTitles())
    }

    @Test
    fun `a renamed category keeps the filter under its new name`() = runTest(dispatcher) {
        val vm: SearchViewModel = openSearch()
        toggle(vm, carCategory)

        categories.stored.value = listOf(foodCategory, carCategory.copy(name = "Movilidad"))
        advanceUntilIdle()

        assertEquals("Movilidad", categoriesChipLabel(vm.state.value.chosenCategories))
        assertEquals(1, ledger.asked.size)
    }

    @Test
    fun `the range applies when its sheet closes`() = runTest(dispatcher) {
        val vm: SearchViewModel = openSearch()
        vm.onIntent(SheetIntent.AmountsClicked)
        vm.onIntent(SheetIntent.SmallestAmountTyped("15"))
        advanceUntilIdle()
        assertTrue(ledger.asked.isEmpty())

        vm.onIntent(SheetIntent.AmountsClosed(smallest = "15", largest = ""))
        advanceUntilIdle()

        assertEquals(listOf(TransactionFilter(minAmount = Money(1_500L))), ledger.asked)
        assertNull(vm.state.value.openSheet)
    }

    @Test
    fun `the sheet of amounts opens on the range that applies`() = runTest(dispatcher) {
        val vm: SearchViewModel = openSearch()
        vm.onIntent(SheetIntent.AmountsClicked)
        vm.onIntent(SheetIntent.LargestAmountTyped("20.5"))
        vm.onIntent(SheetIntent.AmountsClosed(smallest = "", largest = "20.5"))

        vm.onIntent(SheetIntent.AmountsClicked)

        assertEquals("20.50", assertIs<SearchSheet.Amounts>(vm.state.value.openSheet).range.largest.text)
    }

    @Test
    fun `the range that applies is the one that came with the close`() = runTest(dispatcher) {
        val vm: SearchViewModel = openSearch()
        vm.onIntent(SheetIntent.AmountsClicked)
        vm.onIntent(SheetIntent.SmallestAmountTyped("1"))

        vm.onIntent(SheetIntent.AmountsClosed(smallest = "10", largest = "20,5"))

        assertEquals(
            TransactionFilter(minAmount = Money(1_000L), maxAmount = Money(2_050L)),
            vm.state.value.filter,
        )
    }

    @Test
    fun `a sheet that closes twice keeps the range`() = runTest(dispatcher) {
        val vm: SearchViewModel = openSearch()
        vm.onIntent(SheetIntent.AmountsClicked)
        vm.onIntent(SheetIntent.AmountsClosed(smallest = "10", largest = ""))

        vm.onIntent(SheetIntent.AmountsClosed(smallest = "", largest = ""))

        assertEquals(TransactionFilter(minAmount = Money(1_000L)), vm.state.value.filter)
    }

    @Test
    fun `an amount told after the range was quit does not bring it back`() = runTest(dispatcher) {
        val vm: SearchViewModel = openSearch()
        vm.onIntent(SheetIntent.AmountsClicked)
        vm.onIntent(SheetIntent.AmountsCleared)

        vm.onIntent(SheetIntent.SmallestAmountTyped("10"))

        assertNull(vm.state.value.openSheet)
        assertEquals(TransactionFilter.None, vm.state.value.filter)
    }

    @Test
    fun `quitting the range closes its sheet`() = runTest(dispatcher) {
        val vm: SearchViewModel = openSearch()
        vm.onIntent(SheetIntent.AmountsClicked)
        vm.onIntent(SheetIntent.LargestAmountTyped("20"))

        vm.onIntent(SheetIntent.AmountsCleared)

        assertNull(vm.state.value.openSheet)
        assertEquals(TransactionFilter.None, vm.state.value.filter)
    }

    @Test
    fun `quitting the categories closes their sheet`() = runTest(dispatcher) {
        val vm: SearchViewModel = openSearch()
        vm.onIntent(SheetIntent.CategoriesClicked)
        toggle(vm, carCategory)

        vm.onIntent(SheetIntent.CategoriesCleared)

        assertNull(vm.state.value.openSheet)
        assertEquals(TransactionFilter.None, vm.state.value.filter)
    }

    @Test
    fun `a movement edited elsewhere changes the results`() = runTest(dispatcher) {
        val vm: SearchViewModel = openSearch()
        type(vm, "taxi")

        ledger.transactions.value = listOf(taxi(december(22), 1_800L, note = "Taxi al trabajo"))
        advanceUntilIdle()

        assertEquals(listOf("Taxi al trabajo"), vm.foundTitles())
    }

    @Test
    fun `the last movement found deleted elsewhere leaves nothing found`() = runTest(dispatcher) {
        val vm: SearchViewModel = openSearch()
        type(vm, "aeropuerto")

        ledger.transactions.value = emptyList()
        advanceUntilIdle()

        assertIs<SearchPage.NothingFound>(vm.state.value.page)
    }

    @Test
    fun `a search that fails is a failure`() = runTest(dispatcher) {
        ledger.isReadable.value = false
        val vm: SearchViewModel = openSearch()

        type(vm, "taxi")

        assertEquals(SearchPage.Unreadable, vm.state.value.page)
    }

    @Test
    fun `trying again goes back to loading until the results arrive`() = runTest(dispatcher) {
        ledger.isReadable.value = false
        val vm: SearchViewModel = openSearch()
        type(vm, "taxi")
        val pages: List<SearchPage> = recordPages(vm)

        ledger.isReadable.value = true
        vm.onIntent(SearchIntent.RetryClicked)
        advanceUntilIdle()

        assertEquals(listOf(SearchPage.Unreadable, SearchPage.Loading, vm.state.value.page), pages)
        assertEquals(listOf("Taxi", "Taxi al aeropuerto"), vm.foundTitles())
    }

    @Test
    fun `results under a failure stay with their notice until the read answers`() = runTest(dispatcher) {
        val vm: SearchViewModel = openSearch()
        type(vm, "taxi")
        ledger.isReadable.value = false
        advanceUntilIdle()
        val failed: SearchPage.Found = assertIs(vm.state.value.page)

        ledger.isReadable.value = true
        vm.onIntent(SearchIntent.RetryClicked)
        assertEquals<SearchPage>(failed, vm.state.value.page)
        assertTrue(failed.hasFailedRead)
        advanceUntilIdle()

        assertEquals<SearchPage>(failed.copy(hasFailedRead = false), vm.state.value.page)
    }

    @Test
    fun `coming back to the page reads what could not be read`() = runTest(dispatcher) {
        ledger.isReadable.value = false
        val vm: SearchViewModel = openSearch()
        type(vm, "taxi")
        ledger.isReadable.value = true

        vm.onIntent(SearchIntent.ScreenShown)
        advanceUntilIdle()

        assertEquals(listOf("Taxi", "Taxi al aeropuerto"), vm.foundTitles())
    }

    @Test
    fun `coming back to the page does not read again what was read`() = runTest(dispatcher) {
        val vm: SearchViewModel = openSearch()
        type(vm, "taxi")

        vm.onIntent(SearchIntent.ScreenShown)
        advanceUntilIdle()

        assertEquals(1, ledger.asked.size)
    }

    @Test
    fun `a failure over results keeps them`() = runTest(dispatcher) {
        val vm: SearchViewModel = openSearch()
        type(vm, "taxi")

        ledger.isReadable.value = false
        advanceUntilIdle()

        assertTrue(assertIs<SearchPage.Found>(vm.state.value.page).hasFailedRead)
        assertEquals(listOf("Taxi", "Taxi al aeropuerto"), vm.foundTitles())
    }

    @Test
    fun `another word after a failure is not shown as failed`() = runTest(dispatcher) {
        ledger.isReadable.value = false
        val vm: SearchViewModel = openSearch()
        type(vm, "taxi")
        ledger.isReadable.value = true

        vm.onIntent(SearchIntent.QueryChanged("comida"))
        assertEquals(SearchPage.Loading, vm.state.value.page)
        advanceUntilIdle()

        assertEquals(listOf("Comida"), vm.foundTitles())
    }

    @Test
    fun `a failure does not bring back the results of the word before it`() = runTest(dispatcher) {
        val vm: SearchViewModel = openSearch()
        type(vm, "taxi")
        ledger.isReadable.value = false
        type(vm, "comida")

        vm.onIntent(SearchIntent.QueryChanged("comida r"))

        assertEquals(SearchPage.Loading, vm.state.value.page)
    }

    @Test
    fun `the categories come in the pad's order`() = runTest(dispatcher) {
        categories.timesUsed += mapOf(foodCategory to 1, carCategory to 2)

        val read: SearchCategories.Read = assertIs(openSearch().state.value.categories)

        val spends: List<String> = read.matching(CategoryType.Spend, "").map(SelectableCategory::name)
        assertEquals(listOf(carCategory.name, foodCategory.name), spends)
    }

    @Test
    fun `categories that could not be read go back to loading when they are read again`() = runTest(dispatcher) {
        categories.isReadable.value = false
        val vm: SearchViewModel = openSearch()
        assertEquals(SearchCategories.Unreadable, vm.state.value.categories)
        categories.isReadable.value = true

        vm.onIntent(SearchIntent.RetryClicked)
        assertEquals(SearchCategories.Loading, vm.state.value.categories)
        advanceUntilIdle()

        assertIs<SearchCategories.Read>(vm.state.value.categories)
    }

    @Test
    fun `a failure keeps the categories that were read`() = runTest(dispatcher) {
        val vm: SearchViewModel = openSearch()

        categories.isReadable.value = false
        advanceUntilIdle()

        assertIs<SearchCategories.Read>(vm.state.value.categories)
    }

    @Test
    fun `midnight renames the day of a movement`() = runTest(dispatcher) {
        ledger.transactions.value = listOf(taxi(december(27), 1_800L))
        val vm: SearchViewModel = openSearch()
        type(vm, "taxi")

        today.value = december(28)
        advanceUntilIdle()

        assertEquals("Ayer, domingo 27\u00A0· Transporte\u00A0· Efectivo", vm.found().single().detail)
    }

    private fun TestScope.openSearch(): SearchViewModel {
        val vm = SearchViewModel(ledger, GetCategoryOrderUseCase(categories, TimeZone.UTC), FakeTodayFlow(today))
        advanceUntilIdle()
        return vm
    }

    private fun TestScope.type(vm: SearchViewModel, query: String) {
        vm.onIntent(SearchIntent.QueryChanged(query))
        advanceUntilIdle()
    }

    private fun TestScope.toggle(vm: SearchViewModel, category: Category) {
        vm.onIntent(SheetIntent.CategoryToggled(category.categoryId))
        advanceUntilIdle()
    }

    private fun TestScope.recordPages(vm: SearchViewModel): List<SearchPage> {
        val pages: MutableList<SearchPage> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.state.map { state: SearchUiState -> state.page }.distinctUntilChanged().collect(pages::add)
        }
        return pages
    }

    private fun SearchViewModel.found(): List<DayTransactionUi> =
        assertIs<SearchPage.Found>(state.value.page).results.months.flatMap(FoundMonthUi::transactions)

    private fun SearchViewModel.foundTitles(): List<String> = found().map(DayTransactionUi::title)
}
