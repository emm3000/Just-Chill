package com.emm.justchill.core.domain.shared.backup.preview

import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.AccountType
import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.limit.MonthlyLimit
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.LoanPayment
import com.emm.justchill.core.domain.loan.PaymentMethod
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.LoanPaymentId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.shared.backup.LocalSnapshot
import com.emm.justchill.core.domain.transaction.Transaction
import com.emm.justchill.core.domain.transaction.TransactionType
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month

private val noon: LocalDateTime = LocalDateTime(2026, Month.DECEMBER, 20, 12, 0)

internal val seededAccount: Account = Account(AccountId("seeded-cash"), "Efectivo", AccountType.Cash)
internal val seededFood: Category =
    Category(CategoryId("seeded-food"), "Comida", "food", "orange", CategoryType.Spend)
internal val seededSalary: Category =
    Category(CategoryId("seeded-salary"), "Sueldo", "salary", "green", CategoryType.Income)
internal val oldSeededFood: Category = seededFood.copy(name = "Restaurantes")
internal val accountMadeByHand: Account = Account(AccountId("bcp"), "BCP", AccountType.Bank)
internal val categoryMadeByHand: Category =
    Category(CategoryId("pets"), "Mascotas", "pets", "teal", CategoryType.Spend)

internal val twoSeeds: LedgerSeeds = LedgerSeeds(
    listOf(
        LedgerSeed(accounts = emptySet(), categories = setOf(oldSeededFood)),
        LedgerSeed(accounts = setOf(seededAccount), categories = setOf(seededFood, seededSalary)),
    ),
)

internal val emptyLedger: LocalSnapshot = LocalSnapshot(
    accounts = emptyList(),
    categories = emptyList(),
    transactions = emptyList(),
    recurringMovements = emptyList(),
    loanDirections = LoanDirection.entries.toSet(),
    loans = emptyList(),
    loanPayments = emptyList(),
    monthlyLimits = emptyList(),
)

internal val newInstall: LocalSnapshot =
    emptyLedger.copy(accounts = listOf(seededAccount), categories = listOf(seededFood, seededSalary))

internal fun movement(id: String): Transaction = Transaction(
    transactionId = TransactionId(id),
    type = TransactionType.Spend,
    amount = Money(1_800L),
    description = "",
    occurredAt = noon,
    accountId = seededAccount.accountId,
    categoryId = null,
)

internal fun debt(id: String, direction: LoanDirection = LoanDirection.Lent): Loan = Loan(
    id = LoanId(id),
    personName = "Ana",
    personKey = "ana",
    principal = Money(10_000L),
    interestBps = 0,
    totalDue = Money(10_000L),
    note = "",
    lentAt = noon,
    direction = direction,
)

internal fun payment(id: String, debtId: String): LoanPayment =
    LoanPayment(LoanPaymentId(id), LoanId(debtId), Money(4_000L), PaymentMethod.Cash, noon, "")

internal fun limitFrom(month: Month, amount: Money? = Money(150_000L)): MonthlyLimit =
    MonthlyLimit(YearMonth(2026, month), amount)
