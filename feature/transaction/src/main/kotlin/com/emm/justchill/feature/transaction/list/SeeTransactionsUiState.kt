package com.emm.justchill.feature.transaction.list

import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.SearchTerm
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.SEARCH_RESULT_LIMIT
import com.emm.justchill.core.domain.transaction.TransactionFilter
import com.emm.justchill.core.presentation.format.balanceFormatted
import com.emm.justchill.core.presentation.format.monthLabel
import com.emm.justchill.core.presentation.format.monthYearLabel
import com.emm.justchill.core.presentation.mvi.UiState

data class CategorySheetItem(
    val id: String,
    val name: String,
    val iconId: String,
    val colorId: String,
    val type: CategoryType,
    val isActive: Boolean,
)

data class ActiveCategoryInfo(val id: String, val name: String)

data class MonthSummaryUi(val income: Money, val spend: Money) {
    val net: Money
        get() = income - spend
}

enum class FilterBannerSegmentKind {
    Plain,
    Emphasis,
    Query,
}

data class FilterBannerSegment(val text: String, val kind: FilterBannerSegmentKind)

enum class ListDisplayState {
    Loading,
    EmptyLedger,
    NoSearchResults,
    EmptyMonth,
    Unreadable,
    Content,
}

enum class FilterCategoriesState {
    Reading,
    Unreadable,
    Ready,
}

data class SeeTransactionsUiState(
    val month: YearMonth,
    val days: List<DayGroup> = emptyList(),
    val askedSubject: RowsSubject = RowsSubject.of(month, TransactionFilter.None),
    val rowsSubject: RowsSubject? = null,
    val failedSubject: RowsSubject? = null,
    val view: LedgerView = LedgerView.List,
    val groups: LedgerGroups? = null,
    val openedGroupKey: LedgerGroupKey? = null,
    val summary: MonthSummaryUi? = null,
    val movementCount: Long? = null,
    val hasCountReadFailed: Boolean = false,
    val query: String = "",
    val activeCategory: ActiveCategoryInfo? = null,
    val hasReadCategories: Boolean = false,
    val hasCategoryReadFailed: Boolean = false,
    val sheetItems: List<CategorySheetItem> = emptyList(),
    val incomeCount: Int = 0,
    val spendCount: Int = 0,
    val minAmount: Money? = null,
    val maxAmount: Money? = null,
    val amountSheetTarget: AmountRangeTarget? = null,
    val currentMonth: YearMonth = month,
    val showFilterSheet: Boolean = false,
    val searchRequested: Boolean = false,
    val showMonthPicker: Boolean = false,
) : UiState {

    val isMonthYearVisible: Boolean
        get() = month.year != currentMonth.year

    val isCategoryOrAmountFilterActive: Boolean
        get() = activeCategory != null || minAmount != null || maxAmount != null

    val isFilterActive: Boolean
        get() = query.isNotBlank() || isCategoryOrAmountFilterActive

    val isSearchOpen: Boolean
        get() = searchRequested || query.isNotBlank()

    val listDisplayState: ListDisplayState
        get() = when {
            isUnreadable -> ListDisplayState.Unreadable
            days.isNotEmpty() -> ListDisplayState.Content
            isLedgerEmpty -> ListDisplayState.EmptyLedger
            isStillReading -> ListDisplayState.Loading
            isFilterActive -> ListDisplayState.NoSearchResults
            else -> ListDisplayState.EmptyMonth
        }

    val hasRowsReadFailed: Boolean
        get() = failedSubject == askedSubject

    val filterCategoriesState: FilterCategoriesState
        get() = when {
            hasReadCategories -> FilterCategoriesState.Ready
            hasCategoryReadFailed -> FilterCategoriesState.Unreadable
            else -> FilterCategoriesState.Reading
        }

    private val hasReadRows: Boolean
        get() = rowsSubject == askedSubject

    private val isUnreadable: Boolean
        get() = hasRowsReadFailed && !hasReadRows

    private val isLedgerEmpty: Boolean
        get() = movementCount == 0L && !hasCountReadFailed

    private val isStillReading: Boolean
        get() = !hasReadRows || (movementCount == null && !hasCountReadFailed)

    val isMonthPage: Boolean
        get() = !isFilterActive && !isSearchOpen

    val shownView: LedgerView
        get() = when (view) {
            LedgerView.List -> LedgerView.List
            LedgerView.Categories, LedgerView.Days -> groups?.view ?: LedgerView.List
        }

    val categories: List<CategoryGroup>?
        get() = (groups as? LedgerGroups.ByCategory)?.categories

    val calendar: List<CalendarMonth>?
        get() = (groups as? LedgerGroups.ByDay)?.months

    val openedCategory: CategoryGroup?
        get() = categories?.firstOrNull { group -> group.key == openedGroupKey }

    val openedDay: CalendarDay?
        get() = calendar?.firstNotNullOfOrNull { month ->
            month.days.values.firstOrNull { day -> day.key == openedGroupKey }
        }

    val isGroupOpened: Boolean
        get() = openedCategory != null || openedDay != null

    val hasViewStrip: Boolean
        get() = listDisplayState == ListDisplayState.Content

    val isCappedAtNewestResults: Boolean
        get() {
            val isFiltered: Boolean = rowsSubject?.filter?.isEmpty == false
            return isFiltered && days.sumOf { day -> day.transactions.size } >= SEARCH_RESULT_LIMIT
        }

    val canChangeMonth: Boolean
        get() = isMonthPage && listDisplayState != ListDisplayState.EmptyLedger

    val monthTitle: String
        get() = if (isMonthYearVisible) month.monthYearLabel() else month.monthLabel()

    val shownSummary: MonthSummaryUi?
        get() = summary?.takeIf { listDisplayState == ListDisplayState.Content }

    val filterBannerSegments: List<FilterBannerSegment>
        get() {
            if (!isCategoryOrAmountFilterActive) return emptyList()
            val categoryName: String? = activeCategory?.name
            val range: String? = amountRangeText
            return buildList {
                if (categoryName != null) {
                    add(FilterBannerSegment("Filtrando por «", FilterBannerSegmentKind.Plain))
                    add(FilterBannerSegment(categoryName, FilterBannerSegmentKind.Emphasis))
                    add(FilterBannerSegment("»", FilterBannerSegmentKind.Plain))
                }
                if (range != null) {
                    if (categoryName != null) add(FilterBannerSegment(", ", FilterBannerSegmentKind.Plain))
                    add(FilterBannerSegment(range, FilterBannerSegmentKind.Emphasis))
                }
                if (query.isNotBlank()) {
                    add(FilterBannerSegment(" + \"", FilterBannerSegmentKind.Plain))
                    add(FilterBannerSegment(query, FilterBannerSegmentKind.Query))
                    add(FilterBannerSegment("\"", FilterBannerSegmentKind.Plain))
                }
            }
        }

    fun sheetItemsMatching(segment: CategoryType, query: String): List<CategorySheetItem> {
        val term = SearchTerm(query)
        return sheetItems.filter { item: CategorySheetItem -> item.type == segment && term.isFoundIn(item.name) }
    }

    private val amountRangeText: String?
        get() {
            val minimum: String? = minAmount?.balanceFormatted()
            val maximum: String? = maxAmount?.balanceFormatted()
            return when {
                minimum != null && maximum != null -> "$minimum – $maximum"
                minimum != null -> "desde $minimum"
                maximum != null -> "hasta $maximum"
                else -> null
            }
        }
}
