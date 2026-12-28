package com.emm.justchill.feature.transaction.list

import androidx.lifecycle.viewModelScope
import com.emm.justchill.core.domain.category.CategoryRepository
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.time.TodayFlow
import com.emm.justchill.core.domain.transaction.TransactionFilter
import com.emm.justchill.core.domain.transaction.TransactionRepository
import com.emm.justchill.core.domain.transaction.TransactionTotals
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import com.emm.justchill.core.domain.transaction.withAmountRange
import com.emm.justchill.core.presentation.error.toUserMessage
import com.emm.justchill.core.presentation.format.centsToMoney
import com.emm.justchill.core.presentation.mvi.MviViewModel
import com.emm.justchill.core.presentation.mvi.RestartableRead
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.datetime.LocalDate

private const val SEARCH_DEBOUNCE_MS = 250L

class SeeTransactionsViewModel(
    categoryRepository: CategoryRepository,
    private val transactionRepository: TransactionRepository,
    todayFlow: TodayFlow,
    private val getLedgerGroups: GetLedgerGroups,
) : MviViewModel<SeeTransactionsUiState, SeeTransactionsIntent, SeeTransactionsEffect>(
    SeeTransactionsUiState(month = YearMonth.of(todayFlow.today())),
) {

    private val today: StateFlow<LocalDate> = todayFlow()
        .stateIn(viewModelScope, SharingStarted.Eagerly, todayFlow.today())

    private val filter = MutableStateFlow(TransactionFilter.None)
    private val selectedMonth = MutableStateFlow(initialState.month)
    private val categoryReads: Flow<LedgerCategories> = combine(
        categoryRepository.all(),
        transactionRepository.observeCategoryUsageCounts(),
        ::LedgerCategories,
    )
    private val ledgerCategories: MutableStateFlow<LedgerCategories?> = MutableStateFlow(null)
    private val ledgerRows: MutableStateFlow<LedgerRows?> = MutableStateFlow(null)

    private var isShown: Boolean = true
    private val categoriesRead = RestartableRead {
        categoryReads
            .onEach { read: LedgerCategories ->
                ledgerCategories.value = read
                updateState { copy(hasCategoryReadFailed = false) }
            }
            .launchSafeIn(
                onError = { error: DomainException ->
                    updateState { copy(hasCategoryReadFailed = true) }
                    readErrorIfShown(error)
                },
            )
    }
    private val movementCountRead = RestartableRead {
        transactionRepository.observeTotals()
            .onEach { totals: TransactionTotals ->
                updateState { copy(movementCount = totals.movementCount, hasCountReadFailed = false) }
            }
            .launchSafeIn(
                onError = { error: DomainException ->
                    updateState { copy(hasCountReadFailed = true) }
                    readErrorIfShown(error)
                },
            )
    }
    private var rowsRead: Job? = null

    init {
        combine(ledgerCategories.filterNotNull(), filter, ::Pair)
            .onEach { (read: LedgerCategories, current: TransactionFilter) ->
                val answerable: TransactionFilter = current.withoutDeletedCategory(read.categories)
                if (answerable != current) applyFilter(answerable)
                val categoryFilter: CategoryFilterState = read.toFilterState(current)
                updateState {
                    copy(
                        hasReadCategories = true,
                        activeCategory = categoryFilter.activeCategory,
                        sheetItems = categoryFilter.sheetItems,
                        incomeCount = categoryFilter.incomeCount,
                        spendCount = categoryFilter.spendCount,
                    )
                }
            }
            .launchSafeIn(onError = ::readErrorIfShown)

        combine(selectedMonth, filter, RowsSubject::of)
            .debounce { subject: RowsSubject -> if (subject.filter.query.isBlank()) 0L else SEARCH_DEBOUNCE_MS }
            .distinctUntilChanged()
            .onEach { subject: RowsSubject ->
                updateState { copy(failedSubject = null) }
                readRows(subject)
            }
            .launchSafeIn(onError = ::readErrorIfShown)

        ledgerRows
            .flatMapLatest { rows: LedgerRows? -> if (rows == null) emptyFlow() else listSlices(rows) }
            .onEach { slice: ListSlice -> updateState { withListSlice(slice, selectedMonth.value) } }
            .launchSafeIn(onError = ::readErrorIfShown)

        today
            .map { date -> YearMonth.of(date) }
            .onEach { month ->
                val previousCalendarMonth = state.value.currentMonth
                updateState { copy(currentMonth = month) }
                if (month != previousCalendarMonth && selectedMonth.value == previousCalendarMonth) selectMonth(month)
            }
            .launchSafeIn(onError = ::readErrorIfShown)
    }

    override fun onIntent(intent: SeeTransactionsIntent) {
        when (intent) {
            is SeeTransactionsIntent.ScreenVisibilityChanged -> onScreenVisibilityChanged(intent.isShown)

            is SeeTransactionsIntent.OnMonthSelected -> selectMonth(intent.month)

            is SeeTransactionsIntent.OnQueryChanged -> applyFilter(filter.value.copy(query = intent.query))

            is SeeTransactionsIntent.OnCategoryToggled ->
                applyFilter(filter.value.togglingCategory(CategoryId(intent.categoryId)))

            is SeeTransactionsIntent.OnCategorySelected ->
                applyFilter(filter.value.copy(categoryIds = setOf(CategoryId(intent.categoryId))))

            SeeTransactionsIntent.OnClearCategoryFilter ->
                applyFilter(filter.value.copy(categoryIds = emptySet()).withAmountRange(null, null))

            SeeTransactionsIntent.OnClearFilters -> applyFilter(TransactionFilter.None)

            is SeeTransactionsIntent.LedgerViewIntent -> onLedgerViewIntent(intent)

            is SeeTransactionsIntent.AmountFilterIntent -> onAmountFilterIntent(intent)

            is SeeTransactionsIntent.ScreenChromeIntent -> onScreenChromeIntent(intent)
        }
    }

    private fun readRows(subject: RowsSubject) {
        rowsRead?.cancel()
        rowsRead = transactionRepository.rowsOf(subject)
            .onEach { transactions: List<TransactionWithCategory> ->
                ledgerRows.value = LedgerRows(subject, transactions)
                updateState { copy(failedSubject = null) }
            }
            .catch { cause: Throwable ->
                val isAnotherSubjectDrawn: Boolean = ledgerRows.value?.subject != subject
                if (cause !is CancellationException && isAnotherSubjectDrawn) {
                    ledgerRows.value = null
                    updateState { withoutRows() }
                }
                throw cause
            }
            .launchSafeIn(
                onError = { error: DomainException ->
                    updateState { copy(failedSubject = subject) }
                    if (currentState.askedSubject == subject) readErrorIfShown(error) else null
                },
            )
    }

    private fun readErrorIfShown(error: DomainException): SeeTransactionsEffect? =
        if (isShown) SeeTransactionsEffect.ShowReadError(error.toUserMessage()) else null

    private fun onScreenVisibilityChanged(isShown: Boolean) {
        this.isShown = isShown
        if (!isShown) return
        categoriesRead.restartIfStopped()
        movementCountRead.restartIfStopped()
        if (rowsRead?.isActive == false) readRows(currentState.askedSubject)
    }

    private fun applyFilter(next: TransactionFilter) {
        filter.value = next
        updateState {
            copy(
                askedSubject = RowsSubject.of(selectedMonth.value, next),
                query = next.query,
                minAmount = next.minAmount,
                maxAmount = next.maxAmount,
            )
        }
    }

    private fun listSlices(rows: LedgerRows): Flow<ListSlice> = today.flatMapLatest { todayDate: LocalDate ->
        val slice: ListSlice = rows.toListSlice(todayDate)
        state
            .map { current: SeeTransactionsUiState -> current.view }
            .distinctUntilChanged()
            .map { view: LedgerView -> slice.copy(groups = getLedgerGroups(rows.transactions, todayDate, view)) }
    }

    private fun onLedgerViewIntent(intent: SeeTransactionsIntent.LedgerViewIntent) {
        when (intent) {
            is SeeTransactionsIntent.LedgerViewIntent.OnViewSelected -> updateState { copy(view = intent.view) }

            is SeeTransactionsIntent.LedgerViewIntent.OnGroupOpened ->
                updateState { copy(openedGroupKey = intent.key) }

            SeeTransactionsIntent.LedgerViewIntent.OnGroupClosed -> updateState { copy(openedGroupKey = null) }
        }
    }

    private fun onAmountFilterIntent(intent: SeeTransactionsIntent.AmountFilterIntent) {
        when (intent) {
            is SeeTransactionsIntent.AmountFilterIntent.OnAmountSheetRequested ->
                updateState { copy(amountSheetTarget = intent.target) }

            SeeTransactionsIntent.AmountFilterIntent.OnAmountSheetDismissed ->
                updateState { copy(amountSheetTarget = null) }

            is SeeTransactionsIntent.AmountFilterIntent.OnAmountConfirmed -> onAmountConfirmed(intent)

            is SeeTransactionsIntent.AmountFilterIntent.OnAmountBoundCleared -> {
                val newMin: Money? = if (intent.target == AmountRangeTarget.Min) null else filter.value.minAmount
                val newMax: Money? = if (intent.target == AmountRangeTarget.Max) null else filter.value.maxAmount
                applyFilter(filter.value.withAmountRange(newMin, newMax))
            }
        }
    }

    private fun onAmountConfirmed(intent: SeeTransactionsIntent.AmountFilterIntent.OnAmountConfirmed) {
        val target: AmountRangeTarget = state.value.amountSheetTarget ?: return
        val amount: Money = centsToMoney(intent.digits)
        val newMin: Money? = if (target == AmountRangeTarget.Min) amount else filter.value.minAmount
        val newMax: Money? = if (target == AmountRangeTarget.Max) amount else filter.value.maxAmount
        applyFilter(filter.value.withAmountRange(newMin, newMax))
        updateState { copy(amountSheetTarget = null) }
    }

    private fun onScreenChromeIntent(intent: SeeTransactionsIntent.ScreenChromeIntent) {
        when (intent) {
            SeeTransactionsIntent.ScreenChromeIntent.OnFilterSheetRequested ->
                updateState { copy(showFilterSheet = true) }

            SeeTransactionsIntent.ScreenChromeIntent.OnFilterSheetDismissed ->
                updateState { copy(showFilterSheet = false) }

            SeeTransactionsIntent.ScreenChromeIntent.OnSearchRequested -> updateState { copy(searchRequested = true) }

            SeeTransactionsIntent.ScreenChromeIntent.OnSearchClosed -> {
                applyFilter(filter.value.copy(query = ""))
                updateState { copy(searchRequested = false) }
            }

            SeeTransactionsIntent.ScreenChromeIntent.OnMonthPickerRequested ->
                updateState { copy(showMonthPicker = true) }

            SeeTransactionsIntent.ScreenChromeIntent.OnMonthPickerDismissed ->
                updateState { copy(showMonthPicker = false) }
        }
    }

    private fun selectMonth(month: YearMonth) {
        selectedMonth.value = month
        updateState {
            copy(month = month, askedSubject = RowsSubject.of(month, filter.value), openedGroupKey = null)
        }
    }
}

internal data class ListSlice(
    val subject: RowsSubject,
    val days: List<DayGroup>,
    val summary: MonthSummaryUi?,
    val groups: LedgerGroups? = null,
)

internal fun SeeTransactionsUiState.withListSlice(slice: ListSlice, selectedMonth: YearMonth): SeeTransactionsUiState {
    val isStale: Boolean = slice.subject.month != null && slice.subject.month != selectedMonth
    if (isStale) return this
    val next: SeeTransactionsUiState = copy(
        rowsSubject = slice.subject,
        days = slice.days,
        summary = slice.summary,
        groups = slice.groups,
    )
    return if (next.isGroupOpened) next else next.copy(openedGroupKey = null)
}

private fun SeeTransactionsUiState.withoutRows(): SeeTransactionsUiState =
    copy(rowsSubject = null, days = emptyList(), summary = null, groups = null, openedGroupKey = null)
