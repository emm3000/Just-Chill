package com.emm.justchill.feature.transaction.edit

import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.GetCategoryOrderUseCase
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.transaction.Transaction
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.domain.transaction.UpdateTransactionUseCase
import com.emm.justchill.core.testing.FakeTodayFlow
import com.emm.justchill.feature.transaction.capture.PadAccounts
import com.emm.justchill.feature.transaction.capture.PadCategoryUsages
import com.emm.justchill.feature.transaction.capture.bcp
import com.emm.justchill.feature.transaction.capture.food
import com.emm.justchill.feature.transaction.capture.salary
import com.emm.justchill.feature.transaction.capture.transport
import com.emm.justchill.feature.transaction.capture.yape
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.time.Clock
import kotlin.time.Instant

internal val lunch: Transaction = Transaction(
    transactionId = TransactionId("lunch"),
    type = TransactionType.Spend,
    amount = Money(1_800L),
    description = "Almuerzo",
    occurredAt = LocalDateTime(2026, Month.DECEMBER, 5, 13, 45, 12),
    accountId = yape.accountId,
    categoryId = food.categoryId,
)

internal class EditorLedger(movement: Transaction = lunch) {

    val movements: EditedMovements = EditedMovements(movement)
    val accounts: MutableStateFlow<List<Account>> = MutableStateFlow(listOf(yape, bcp))
    val categories: MutableStateFlow<List<Category>> = MutableStateFlow(listOf(food, transport, salary))
    val usages: PadCategoryUsages = PadCategoryUsages(categories)
    val today: MutableStateFlow<LocalDate> = MutableStateFlow(LocalDate(2026, Month.DECEMBER, 27))

    private val editedId: String = movement.transactionId.value
    private val noonOfToday: Clock = object : Clock {
        override fun now(): Instant = LocalDateTime(today.value, LocalTime(12, 0)).toInstant(TimeZone.UTC)
    }

    fun openEditor(): EditTransactionViewModel = EditTransactionViewModel(
        transactionId = editedId,
        transactionRepository = movements,
        accountRepository = PadAccounts(accounts),
        getCategoryOrder = GetCategoryOrderUseCase(usages, TimeZone.UTC),
        updateTransaction = UpdateTransactionUseCase(movements, noonOfToday, TimeZone.UTC),
        transactionUndoRepository = movements,
        todayFlow = FakeTodayFlow(today),
    )
}
