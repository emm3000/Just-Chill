package com.emm.justchill.feature.transaction.list

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.TransactionFilter
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.presentation.format.formatExpense
import com.emm.justchill.core.presentation.format.formatIncome
import com.emm.justchill.core.presentation.format.moneyCentsString
import com.emm.justchill.core.presentation.transaction.TransactionUi
import com.emm.justchill.core.ui.atoms.AmountTone
import com.emm.justchill.core.ui.atoms.PageHeader
import com.emm.justchill.core.ui.atoms.PageOpening
import com.emm.justchill.core.ui.navigation.BottomBarRoute
import com.emm.justchill.core.ui.navigation.ResultEffect
import com.emm.justchill.core.ui.navigation.ResultSlot
import com.emm.justchill.core.ui.navigation.TabReselectedEffect
import com.emm.justchill.core.ui.sheets.AmountInputSheet
import com.emm.justchill.core.ui.sheets.MonthPickerSheet
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.feature.transaction.SeeTransactionRoute
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.uuid.Uuid

@Composable
fun SeeTransactionsScreen(
    onEditTransaction: (String) -> Unit,
    vm: SeeTransactionsViewModel,
    reselections: Flow<BottomBarRoute>,
    savedMonth: ResultSlot<YearMonth>,
) {
    val state: SeeTransactionsUiState by vm.state.collectAsStateWithLifecycle()
    val listState: LazyListState = rememberTransactionsListState(state)

    ResultEffect(savedMonth) { month: YearMonth ->
        vm.onIntent(SeeTransactionsIntent.OnMonthSelected(month))
        listState.requestScrollToItem(0)
    }

    SeeTransactionsContent(
        state = state,
        onIntent = vm::onIntent,
        navigateToEdit = onEditTransaction,
        reselections = reselections,
        listState = listState,
    )
}

@Composable
internal fun SeeTransactionsContent(
    state: SeeTransactionsUiState,
    onIntent: (SeeTransactionsIntent) -> Unit,
    navigateToEdit: (String) -> Unit,
    reselections: Flow<BottomBarRoute> = emptyFlow(),
    listState: LazyListState = rememberTransactionsListState(state),
) {
    val searchFocus: FocusRequester = rememberSearchFocus(state.isSearchOpen)
    val closeGroup: () -> Unit = { onIntent(SeeTransactionsIntent.LedgerViewIntent.OnGroupClosed) }

    TabReselectedEffect(SeeTransactionRoute, reselections) {
        if (state.isGroupOpened) {
            listState.requestScrollToItem(0)
            closeGroup()
        } else {
            listState.animateScrollToItem(0)
        }
    }

    BackHandler(enabled = state.isSearchOpen) { onIntent(SeeTransactionsIntent.ScreenChromeIntent.OnSearchClosed) }
    BackHandler(enabled = state.isGroupOpened, onBack = closeGroup)

    val openedCategory: CategoryGroup? = state.openedCategory
    val openedDay: CalendarDay? = state.openedDay
    when {
        openedCategory != null -> OpenedCategoryPage(
            state = state,
            category = openedCategory,
            onBack = closeGroup,
            onItemClick = navigateToEdit,
        )

        openedDay != null -> OpenedDayPage(
            state = state,
            day = openedDay,
            onBack = closeGroup,
            onItemClick = navigateToEdit,
        )

        else -> LedgerPage(
            state = state,
            listState = listState,
            searchFocus = searchFocus,
            onIntent = onIntent,
            navigateToEdit = navigateToEdit,
        )
    }

    FilterSheets(state = state, onIntent = onIntent)

    if (state.showMonthPicker) {
        MonthPickerSheet(
            current = state.month,
            onSelect = { onIntent(SeeTransactionsIntent.OnMonthSelected(it)) },
            onDismiss = { onIntent(SeeTransactionsIntent.ScreenChromeIntent.OnMonthPickerDismissed) },
        )
    }
}

@Composable
private fun LedgerPage(
    state: SeeTransactionsUiState,
    listState: LazyListState,
    searchFocus: FocusRequester,
    onIntent: (SeeTransactionsIntent) -> Unit,
    navigateToEdit: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LocalEmmColors.current.bg),
    ) {
        if (!state.isMonthPage) ResultsHeader(state = state, searchFocus = searchFocus, onIntent = onIntent)

        TransactionListColumn(
            state = state,
            listState = listState,
            onIntent = onIntent,
            navigateToEdit = navigateToEdit,
        )
    }
}

@Composable
private fun ResultsHeader(
    state: SeeTransactionsUiState,
    searchFocus: FocusRequester,
    onIntent: (SeeTransactionsIntent) -> Unit,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Column {
        if (state.isSearchOpen) {
            SearchBar(
                query = state.query,
                onQueryChange = { onIntent(SeeTransactionsIntent.OnQueryChanged(it)) },
                onClose = { onIntent(SeeTransactionsIntent.ScreenChromeIntent.OnSearchClosed) },
                focusRequester = searchFocus,
            )
        } else {
            PageHeader(
                title = "Movimientos",
                column = spacing.s6,
                modifier = Modifier.padding(vertical = spacing.s2),
                actions = { SearchAndFilterActions(state.isCategoryOrAmountFilterActive, onIntent) },
            )
        }

        val segments: List<FilterBannerSegment> = state.filterBannerSegments
        if (segments.isNotEmpty()) {
            ActiveFilterLine(
                segments = segments,
                onClear = { onIntent(SeeTransactionsIntent.OnClearCategoryFilter) },
            )
        }
        if (state.hasViewStrip) {
            LedgerViewStrip(
                selected = state.view,
                onSelect = { onIntent(SeeTransactionsIntent.LedgerViewIntent.OnViewSelected(it)) },
            )
        }
    }
}

@Composable
private fun TransactionListColumn(
    state: SeeTransactionsUiState,
    listState: LazyListState,
    onIntent: (SeeTransactionsIntent) -> Unit,
    navigateToEdit: (String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = listState,
        contentPadding = PaddingValues(bottom = LocalEmmSpacing.current.s4),
    ) {
        if (state.isMonthPage) {
            item(key = "month-cover", contentType = "month-cover") {
                PageOpening(hasCover = true, icon = Icons.Outlined.CalendarMonth, column = LocalEmmSpacing.current.s6)
            }
            stickyHeader(key = "month-title", contentType = "month-title") {
                MonthTitle(state = state, onIntent = onIntent)
            }
            state.shownSummary?.let { summary: MonthSummaryUi ->
                item(key = "month-totals", contentType = "month-totals") { MonthTotals(summary) }
            }
            if (state.hasViewStrip) {
                item(key = "view-strip", contentType = "view-strip") {
                    LedgerViewStrip(
                        selected = state.view,
                        onSelect = { onIntent(SeeTransactionsIntent.LedgerViewIntent.OnViewSelected(it)) },
                    )
                }
            }
        }

        val emptyStateModifier: LazyItemScope.() -> Modifier = {
            if (state.isMonthPage) Modifier.fillMaxWidth() else Modifier.fillMaxWidth().fillParentMaxHeight()
        }

        when (state.listDisplayState) {
            ListDisplayState.Loading -> Unit

            ListDisplayState.Unreadable -> item(key = "unread", contentType = "unread") {
                UnreadCallout(sentence = if (state.isMonthPage) UNREAD_MONTH else UNREAD_RESULTS)
            }

            ListDisplayState.EmptyLedger -> item {
                EmptyNoTransactionsAtAll(modifier = emptyStateModifier())
            }

            ListDisplayState.EmptyMonth -> item {
                EmptyMonth(modifier = emptyStateModifier())
            }

            ListDisplayState.NoSearchResults -> item {
                EmptyFilteredNoResults(
                    query = state.query,
                    activeCategoryName = state.activeCategory?.name,
                    onClear = { onIntent(SeeTransactionsIntent.OnClearFilters) },
                    modifier = emptyStateModifier(),
                )
            }

            ListDisplayState.Content -> shownViewItems(state, onIntent, navigateToEdit)
        }
    }
}

@Composable
private fun FilterSheets(state: SeeTransactionsUiState, onIntent: (SeeTransactionsIntent) -> Unit) {
    if (state.showFilterSheet) {
        CategoryFilterSheet(
            items = state.sheetItems,
            hasReadCategories = state.hasReadCategories,
            hasUnreadableCategories = state.hasUnreadableCategories,
            incomeCount = state.incomeCount,
            spendCount = state.spendCount,
            hasActiveFilter = state.isCategoryOrAmountFilterActive,
            initialSegment = state.sheetItems
                .firstOrNull { it.id == state.activeCategory?.id }
                ?.type
                ?: CategoryType.Spend,
            minAmount = state.minAmount,
            maxAmount = state.maxAmount,
            search = state::sheetItemsMatching,
            onSelect = { onIntent(SeeTransactionsIntent.OnCategorySelected(it)) },
            onClear = { onIntent(SeeTransactionsIntent.OnClearCategoryFilter) },
            onAmountBoundClick = {
                onIntent(SeeTransactionsIntent.AmountFilterIntent.OnAmountSheetRequested(it))
            },
            onAmountBoundClear = {
                onIntent(SeeTransactionsIntent.AmountFilterIntent.OnAmountBoundCleared(it))
            },
            onDismiss = { onIntent(SeeTransactionsIntent.ScreenChromeIntent.OnFilterSheetDismissed) },
        )
    }

    val amountSheetTarget: AmountRangeTarget? = state.amountSheetTarget
    if (amountSheetTarget != null) {
        val currentAmount: Money? = when (amountSheetTarget) {
            AmountRangeTarget.Min -> state.minAmount
            AmountRangeTarget.Max -> state.maxAmount
        }
        AmountInputSheet(
            amountDigits = currentAmount?.let { moneyCentsString(it) } ?: "",
            title = when (amountSheetTarget) {
                AmountRangeTarget.Min -> "Monto mínimo"
                AmountRangeTarget.Max -> "Monto máximo"
            },
            tone = AmountTone.Neutral,
            onAmountConfirm = {
                onIntent(SeeTransactionsIntent.AmountFilterIntent.OnAmountConfirmed(it))
            },
            onDismiss = { onIntent(SeeTransactionsIntent.AmountFilterIntent.OnAmountSheetDismissed) },
        )
    }
}

@Preview
@Composable
private fun SeeTransactionsEmptyPreview() {
    EmmTheme {
        SeeTransactionsContent(
            state = SeeTransactionsUiState(month = PREVIEW_MONTH, movementCount = 0L),
            onIntent = {},
            navigateToEdit = {},
        )
    }
}

@Preview
@Composable
private fun SeeTransactionsMonthPreview() {
    EmmTheme {
        val txs: List<TransactionUi> = remember {
            listOf(
                TransactionUi(
                    transactionId = Uuid.random().toString(),
                    type = TransactionType.Spend,
                    amount = formatExpense("84.20"),
                    description = "Mercado del lunes",
                    occurredAt = PREVIEW_OCCURRED_AT,
                    categoryName = "Supermercado",
                    categoryColorId = "green",
                ),
                TransactionUi(
                    transactionId = Uuid.random().toString(),
                    type = TransactionType.Income,
                    amount = formatIncome("3,200.00"),
                    description = "Sueldo",
                    occurredAt = PREVIEW_OCCURRED_AT,
                    categoryName = "Ingresos",
                    categoryColorId = "gray",
                ),
                TransactionUi(
                    transactionId = Uuid.random().toString(),
                    type = TransactionType.Spend,
                    amount = formatExpense("12.00"),
                    description = "",
                    occurredAt = PREVIEW_OCCURRED_AT,
                    categoryName = "Transporte",
                    categoryColorId = "blue",
                ),
            )
        }
        SeeTransactionsContent(
            state = SeeTransactionsUiState(
                month = PREVIEW_MONTH,
                days = listOf(previewDayGroup(txs)),
                summary = MonthSummaryUi(income = Money(320_000L), spend = Money(8_420L)),
                movementCount = 2,
            ),
            onIntent = {},
            navigateToEdit = {},
        )
    }
}

@Preview
@Composable
private fun SeeTransactionsPopulatedPreview() {
    EmmTheme {
        val txs: List<TransactionUi> = remember {
            listOf(
                TransactionUi(
                    transactionId = Uuid.random().toString(),
                    type = TransactionType.Spend,
                    amount = formatExpense("84.20"),
                    description = "Mercado del lunes",
                    occurredAt = PREVIEW_OCCURRED_AT,
                    categoryName = "Supermercado",
                    categoryColorId = "green",
                ),
            )
        }
        SeeTransactionsContent(
            state = SeeTransactionsUiState(
                month = PREVIEW_MONTH,
                days = listOf(previewDayGroup(txs)),
                movementCount = 1,
                activeCategory = ActiveCategoryInfo("4", "Ocio"),
            ),
            onIntent = {},
            navigateToEdit = {},
        )
    }
}

@Preview
@Composable
private fun SeeTransactionsNoResultsPreview() {
    EmmTheme {
        SeeTransactionsContent(
            state = SeeTransactionsUiState(
                month = PREVIEW_MONTH,
                askedSubject = PREVIEW_SEARCH,
                rowsSubject = PREVIEW_SEARCH,
                movementCount = 5,
                query = "café",
                activeCategory = ActiveCategoryInfo("1", "Comida"),
            ),
            onIntent = {},
            navigateToEdit = {},
        )
    }
}

@Preview
@Composable
private fun SeeTransactionsLongMonthPreview() {
    EmmTheme {
        SeeTransactionsContent(
            state = SeeTransactionsUiState(
                month = YearMonth(2026, Month.SEPTEMBER),
                rowsSubject = RowsSubject.of(YearMonth(2026, Month.SEPTEMBER), TransactionFilter.None),
                movementCount = 12,
            ),
            onIntent = {},
            navigateToEdit = {},
        )
    }
}

private fun previewDayGroup(transactions: List<TransactionUi>): DayGroup {
    val today: LocalDate = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
    return DayGroup(date = today, today = today, transactions = transactions)
}

private val PREVIEW_OCCURRED_AT = LocalDateTime(2026, 8, 10, 14, 30)

private val PREVIEW_MONTH = YearMonth(2026, Month.AUGUST)

private val PREVIEW_SEARCH: RowsSubject = RowsSubject.of(PREVIEW_MONTH, TransactionFilter(query = "café"))
