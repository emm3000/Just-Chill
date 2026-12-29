package com.emm.justchill.feature.transaction.capture

import androidx.lifecycle.SavedStateHandle
import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.CreateAccountUseCase
import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.category.GetCategoryOrderUseCase
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.transaction.CreateTransactionUseCase
import com.emm.justchill.core.testing.FakeTodayFlow
import com.emm.justchill.core.testing.FakeTransactionUndoRepository
import com.emm.justchill.core.testing.PadWarnings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TransitionHandler
import kotlinx.datetime.toInstant
import kotlin.time.Clock
import kotlin.time.Instant

internal val yape: Account = Account(AccountId("yape"), "Yape")
internal val bcp: Account = Account(AccountId("bcp"), "BCP")
internal val food: Category = Category(CategoryId("food"), "Comida", "food", "orange", CategoryType.Spend)
internal val transport: Category = Category(CategoryId("bus"), "Transporte", "bus", "blue", CategoryType.Spend)
internal val salary: Category = Category(CategoryId("salary"), "Sueldo", "salary", "green", CategoryType.Income)

internal class PadLedger(accounts: List<Account> = listOf(yape, bcp)) {

    val accounts: MutableStateFlow<List<Account>> = MutableStateFlow(accounts)
    val categories: PadCategoryUsages = PadCategoryUsages(food, transport, salary)
    val storedAccounts: PadAccounts = PadAccounts(this.accounts)
    val transactions: PadTransactions = PadTransactions()
    val undo: FakeTransactionUndoRepository = FakeTransactionUndoRepository()
    var lastUsedAccountId: AccountId? = null
    var lastUsedAccountFailure: DomainException? = null
    val warnings: PadWarnings = PadWarnings()
    val savedState: SavedStateHandle = SavedStateHandle()

    private val ids: PadIds = PadIds("movement")
    private val accountIds: PadIds = PadIds("account")
    private val zone: TimeZone = TimeZone.UTC
    private val days: MutableStateFlow<LocalDate> = MutableStateFlow(LocalDate(2026, Month.AUGUST, 31))
    private var now: LocalDateTime = LocalDateTime(2026, Month.AUGUST, 31, 14, 30)
    private val clock: Clock = object : Clock {
        override fun now(): Instant = this@PadLedger.now.toInstant(zone, TransitionHandler.USE_OFFSET_BEFORE)
    }

    fun moveTo(moment: LocalDateTime) {
        now = moment
        days.value = moment.date
    }

    fun openPad(savedState: SavedStateHandle = this.savedState): AddTransactionViewModel =
        openPadOffScreen(savedState).apply { onIntent(AddTransactionIntent.OnResumed) }

    fun openPadOffScreen(savedState: SavedStateHandle): AddTransactionViewModel = AddTransactionViewModel(
        createTransaction = CreateTransactionUseCase(
            transactionRepository = transactions,
            clock = clock,
            zone = zone,
        ),
        createAccount = CreateAccountUseCase(storedAccounts, accountIds),
        uniqueIdProvider = ids,
        getCategoryOrder = GetCategoryOrderUseCase(categories, zone),
        transactionStatsRepository = PadStats(lastUsedAccountId, lastUsedAccountFailure),
        transactionUndoRepository = undo,
        accountRepository = storedAccounts,
        todayFlow = FakeTodayFlow(days),
        clock = clock,
        zone = zone,
        savedState = savedState,
        logger = warnings,
    )

    fun openPadAfterProcessDeath(): AddTransactionViewModel = openPad(savedState.leftByTheProcess())
}

internal fun SavedStateHandle.leftByTheProcess(): SavedStateHandle =
    SavedStateHandle(keys().associateWith { key: String -> get<Any?>(key) })
