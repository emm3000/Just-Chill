package com.emm.justchill.feature.transaction.list

import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.TransactionFilter
import com.emm.justchill.core.presentation.category.SelectableCategory
import com.emm.justchill.core.presentation.format.CURRENCY_PREFIX
import com.emm.justchill.feature.transaction.capture.coffee
import com.emm.justchill.feature.transaction.capture.market
import com.emm.justchill.feature.transaction.capture.selectableCategory
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SeeTransactionsUiStateTest {

    private val august = YearMonth(2026, Month.AUGUST)
    private val food: ActiveCategoryInfo = ActiveCategoryInfo(id = "cat-1", name = "Comida")
    private val closedRange: String = "${CURRENCY_PREFIX}20.00 – ${CURRENCY_PREFIX}50.00"

    private val day = DayGroup(
        date = LocalDate(2026, 8, 10),
        today = LocalDate(2026, 8, 10),
        transactions = emptyList(),
    )

    private val augustSubject: RowsSubject = RowsSubject.of(august, TransactionFilter.None)
    private val emptyMonth: SeeTransactionsUiState =
        SeeTransactionsUiState(month = august, rowsSubject = augustSubject, movementCount = 12)
    private val unreadMonth: SeeTransactionsUiState =
        emptyMonth.copy(rowsSubject = null, failedSubject = augustSubject)

    @Test fun unknown_count_is_loading_not_an_empty_state() {
        val state = SeeTransactionsUiState(month = august)

        assertEquals(ListDisplayState.Loading, state.listDisplayState)
    }

    @Test fun the_month_can_change_while_the_count_is_still_unknown() {
        assertTrue(SeeTransactionsUiState(month = august).canChangeMonth)
    }

    @Test fun `an empty ledger opens the month page with no month to change`() {
        val state = SeeTransactionsUiState(month = august, movementCount = 0)

        assertTrue(state.isMonthPage)
        assertFalse(state.canChangeMonth)
    }

    @Test fun the_month_can_change_on_an_empty_month() {
        val state = SeeTransactionsUiState(month = august, movementCount = 12)

        assertTrue(state.canChangeMonth)
    }

    @Test fun the_month_can_change_over_content() {
        val state = SeeTransactionsUiState(month = august, movementCount = 12, days = listOf(day))

        assertTrue(state.canChangeMonth)
    }

    @Test fun the_month_page_closes_once_a_category_filter_makes_the_list_cross_month() {
        val state = SeeTransactionsUiState(
            month = august,
            movementCount = 3,
            activeCategory = food,
        )

        assertFalse(state.isMonthPage)
    }

    @Test fun the_month_page_closes_once_an_amount_bound_makes_the_list_cross_month() {
        val state = SeeTransactionsUiState(
            month = august,
            movementCount = 3,
            minAmount = Money(1000),
        )

        assertFalse(state.isMonthPage)
    }

    @Test fun the_month_page_closes_while_search_is_open() {
        val state = SeeTransactionsUiState(month = august, movementCount = 3, searchRequested = true)

        assertFalse(state.isMonthPage)
    }

    @Test fun a_count_known_to_be_zero_is_an_empty_ledger() {
        val state = SeeTransactionsUiState(month = august, movementCount = 0)

        assertEquals(ListDisplayState.EmptyLedger, state.listDisplayState)
    }

    @Test fun searching_an_empty_ledger_resolves_to_the_empty_ledger_alone() {
        val state = SeeTransactionsUiState(month = august, movementCount = 0, query = "café")

        assertEquals(ListDisplayState.EmptyLedger, state.listDisplayState)
    }

    @Test fun a_filter_that_matches_nothing_in_a_stocked_ledger_is_no_search_results() {
        val state: SeeTransactionsUiState = emptyMonth.copy(query = "café")

        assertEquals(ListDisplayState.NoSearchResults, state.listDisplayState)
    }

    @Test fun a_category_filter_alone_is_enough_to_reach_no_search_results() {
        val state: SeeTransactionsUiState = emptyMonth.copy(activeCategory = food)

        assertEquals(ListDisplayState.NoSearchResults, state.listDisplayState)
    }

    @Test fun a_stocked_ledger_with_an_empty_month_and_no_filter_is_an_empty_month() {
        assertEquals(ListDisplayState.EmptyMonth, emptyMonth.listDisplayState)
    }

    @Test fun `a month not read yet is not an empty one`() {
        val state: SeeTransactionsUiState = emptyMonth.copy(rowsSubject = null)

        assertEquals(ListDisplayState.Loading, state.listDisplayState)
    }

    @Test fun `a read month waits for the count that tells an empty month from an empty ledger`() {
        val state: SeeTransactionsUiState = emptyMonth.copy(movementCount = null)

        assertEquals(ListDisplayState.Loading, state.listDisplayState)
    }

    @Test fun `an empty month says so when the count could not be read`() {
        val state: SeeTransactionsUiState = emptyMonth.copy(movementCount = null, hasCountReadFailed = true)

        assertEquals(ListDisplayState.EmptyMonth, state.listDisplayState)
    }

    @Test fun `the month can change once a count of zero could not be read again`() {
        val state: SeeTransactionsUiState = emptyMonth.copy(movementCount = 0, hasCountReadFailed = true)

        assertTrue(state.canChangeMonth)
    }

    @Test fun `the month can change when it could not be read`() {
        val state: SeeTransactionsUiState = unreadMonth.copy(movementCount = 0)

        assertTrue(state.canChangeMonth)
    }

    @Test fun `a month that could not be read shows no totals`() {
        val totals = MonthSummaryUi(income = Money.Zero, spend = Money.Zero)

        assertNull(unreadMonth.copy(summary = totals).shownSummary)
    }

    @Test fun `a month that keeps its rows is not unreadable`() {
        val state: SeeTransactionsUiState = emptyMonth.copy(days = listOf(day), failedSubject = augustSubject)

        assertEquals(ListDisplayState.Content, state.listDisplayState)
    }

    @Test fun `categories read once stay readable after a later failure`() {
        val state: SeeTransactionsUiState = emptyMonth.copy(hasReadCategories = true, hasCategoryReadFailed = true)

        assertEquals(FilterCategoriesState.Ready, state.filterCategoriesState)
    }

    @Test fun `categories not read yet are not unreadable`() {
        assertEquals(FilterCategoriesState.Reading, emptyMonth.filterCategoriesState)
    }

    @Test fun rows_render_as_content() {
        val state = SeeTransactionsUiState(month = august, movementCount = 12, days = listOf(day))

        assertEquals(ListDisplayState.Content, state.listDisplayState)
    }

    @Test fun rows_that_arrive_before_the_count_still_render_as_content() {
        val state = SeeTransactionsUiState(month = august, days = listOf(day))

        assertEquals(ListDisplayState.Content, state.listDisplayState)
    }

    @Test fun the_month_picker_sheet_is_closed_by_default() {
        assertFalse(SeeTransactionsUiState(month = august).showMonthPicker)
    }

    @Test fun `the totals show only over the rows they add up`() {
        val totals = MonthSummaryUi(income = Money.Zero, spend = Money.Zero)
        val monthWithNoRows: SeeTransactionsUiState = emptyMonth.copy(summary = totals)

        assertNull(monthWithNoRows.shownSummary)
        assertEquals(totals, monthWithNoRows.copy(days = listOf(day)).shownSummary)
    }

    @Test fun `the title carries the year only outside the current one`() {
        val earlierYear = SeeTransactionsUiState(month = YearMonth(2025, Month.DECEMBER), currentMonth = august)
        val sameYear = SeeTransactionsUiState(month = YearMonth(2026, Month.JANUARY), currentMonth = august)

        assertEquals("Diciembre 2025", earlierYear.monthTitle)
        assertEquals("Enero", sameYear.monthTitle)
    }

    @Test
    fun `no category and no range leave the banner empty even with a query`() {
        val state: SeeTransactionsUiState = SeeTransactionsUiState(month = august, query = "pan")

        assertEquals(emptyList(), state.filterBannerSegments)
    }

    @Test
    fun `a category alone emphasises its name inside the guillemets`() {
        val state: SeeTransactionsUiState = SeeTransactionsUiState(month = august, activeCategory = food)

        assertEquals(
            listOf(
                FilterBannerSegment("Filtrando por «", FilterBannerSegmentKind.Plain),
                FilterBannerSegment("Comida", FilterBannerSegmentKind.Emphasis),
                FilterBannerSegment("»", FilterBannerSegmentKind.Plain),
            ),
            state.filterBannerSegments,
        )
    }

    @Test
    fun `a closed range emphasises both bounds joined by an en dash`() {
        val state: SeeTransactionsUiState = SeeTransactionsUiState(
            month = august,
            minAmount = Money(2_000L),
            maxAmount = Money(5_000L),
        )

        assertEquals(
            listOf(
                FilterBannerSegment(closedRange, FilterBannerSegmentKind.Emphasis),
            ),
            state.filterBannerSegments,
        )
    }

    @Test
    fun `a lower bound alone reads desde`() {
        val state: SeeTransactionsUiState = SeeTransactionsUiState(month = august, minAmount = Money(2_000L))

        assertEquals(
            listOf(FilterBannerSegment("desde ${CURRENCY_PREFIX}20.00", FilterBannerSegmentKind.Emphasis)),
            state.filterBannerSegments,
        )
    }

    @Test
    fun `an upper bound alone reads hasta`() {
        val state: SeeTransactionsUiState = SeeTransactionsUiState(month = august, maxAmount = Money(5_000L))

        assertEquals(
            listOf(FilterBannerSegment("hasta ${CURRENCY_PREFIX}50.00", FilterBannerSegmentKind.Emphasis)),
            state.filterBannerSegments,
        )
    }

    @Test
    fun `a category, a range and a query read in that order with the query quoted`() {
        val state: SeeTransactionsUiState = SeeTransactionsUiState(
            month = august,
            activeCategory = food,
            minAmount = Money(2_000L),
            maxAmount = Money(5_000L),
            query = "pan",
        )

        assertEquals(
            listOf(
                FilterBannerSegment("Filtrando por «", FilterBannerSegmentKind.Plain),
                FilterBannerSegment("Comida", FilterBannerSegmentKind.Emphasis),
                FilterBannerSegment("»", FilterBannerSegmentKind.Plain),
                FilterBannerSegment(", ", FilterBannerSegmentKind.Plain),
                FilterBannerSegment(closedRange, FilterBannerSegmentKind.Emphasis),
                FilterBannerSegment(" + \"", FilterBannerSegmentKind.Plain),
                FilterBannerSegment("pan", FilterBannerSegmentKind.Query),
                FilterBannerSegment("\"", FilterBannerSegmentKind.Plain),
            ),
            state.filterBannerSegments,
        )
    }

    @Test
    fun `a blank query adds nothing to the banner`() {
        val state: SeeTransactionsUiState = SeeTransactionsUiState(month = august, activeCategory = food, query = "  ")

        assertEquals(3, state.filterBannerSegments.size)
    }

    @Test
    fun `a sheet search ignores accents and trailing spaces`() {
        assertEquals(listOf(coffee.toSheetItem()), sheetState.sheetItemsMatching(CategoryType.Spend, "cafe "))
    }

    @Test
    fun `a sheet search ignores case and surrounding spaces`() {
        assertEquals(listOf(market.toSheetItem()), sheetState.sheetItemsMatching(CategoryType.Spend, "  SUPER "))
    }

    @Test
    fun `a blank sheet search returns the whole segment`() {
        assertEquals(
            listOf(market.toSheetItem(), coffee.toSheetItem()),
            sheetState.sheetItemsMatching(CategoryType.Spend, "  "),
        )
    }

    @Test
    fun `a sheet search never reaches the other segment`() {
        assertEquals(listOf(cafeteriaTips.toSheetItem()), sheetState.sheetItemsMatching(CategoryType.Income, "cafe"))
    }

    private val cafeteriaTips: SelectableCategory =
        selectableCategory("tips", "Propinas cafetería").copy(categoryType = CategoryType.Income)

    private val sheetState: SeeTransactionsUiState = SeeTransactionsUiState(
        month = august,
        sheetItems = listOf(market, cafeteriaTips, coffee).map { it.toSheetItem() },
    )

    private fun SelectableCategory.toSheetItem(): CategorySheetItem = CategorySheetItem(
        id = categoryId.value,
        name = name,
        iconId = iconId,
        colorId = colorId,
        type = categoryType,
        isActive = false,
    )
}
