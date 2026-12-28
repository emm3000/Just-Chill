package com.emm.justchill.feature.transaction.list

import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import com.emm.justchill.core.presentation.transaction.TransactionUi
import com.emm.justchill.core.testing.FakeTodayFlow
import com.emm.justchill.core.testing.MainDispatcherRule
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals

private const val TWENTY_NINES: String = "99999999999999999999"
private val AUGUST: YearMonth = YearMonth(2026, Month.AUGUST)
private val JULY: YearMonth = YearMonth(2026, Month.JULY)

class LedgerSearchViewModelTest {

    private val dispatcher: TestDispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(dispatcher)

    private val ledger: MutableStateFlow<List<TransactionWithCategory>> = MutableStateFlow(
        listOf(
            transactionFixture("lunch", TransactionType.Spend, 1_000L, AUGUST),
            transactionFixture("receipt $TWENTY_NINES", TransactionType.Spend, 500L, AUGUST),
            transactionFixture("dinner", TransactionType.Spend, 700L, JULY),
        ),
    )

    @Test
    fun `a search of twenty nines shows the note that holds them`() = runTest(dispatcher) {
        val vm: SeeTransactionsViewModel = openLedger()
        assertEquals(setOf("lunch", "receipt $TWENTY_NINES"), vm.state.value.shownIds())

        search(vm, TWENTY_NINES)

        assertEquals(setOf("receipt $TWENTY_NINES"), vm.state.value.shownIds())
    }

    @Test
    fun `the list still answers to a month after a search of twenty nines`() = runTest(dispatcher) {
        val vm: SeeTransactionsViewModel = openLedger()
        search(vm, TWENTY_NINES)

        search(vm, "")
        vm.onIntent(SeeTransactionsIntent.OnMonthSelected(JULY))
        advanceUntilIdle()

        assertEquals(setOf("dinner"), vm.state.value.shownIds())
    }

    private fun TestScope.openLedger(): SeeTransactionsViewModel {
        val vm = SeeTransactionsViewModel(
            categoryRepository = FakeCategoryRepository(),
            transactionRepository = FakeTransactionRepository(ledger),
            todayFlow = FakeTodayFlow(MutableStateFlow(LocalDate(2026, Month.AUGUST, 31))),
            getLedgerGroups = GetLedgerGroups(grouping = dispatcher),
        )
        advanceUntilIdle()
        return vm
    }

    private fun TestScope.search(vm: SeeTransactionsViewModel, query: String) {
        vm.onIntent(SeeTransactionsIntent.OnQueryChanged(query))
        advanceUntilIdle()
    }

    private fun SeeTransactionsUiState.shownIds(): Set<String> =
        days.flatMap { day: DayGroup -> day.transactions.map(TransactionUi::transactionId) }.toSet()
}
