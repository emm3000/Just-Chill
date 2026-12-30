package com.emm.justchill.feature.profile.replace

import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.shared.backup.LocalSnapshot
import com.emm.justchill.core.domain.shared.backup.preview.LedgerFigures
import com.emm.justchill.core.domain.shared.backup.preview.LeftAlone
import com.emm.justchill.core.domain.shared.backup.preview.OnlyOnPhone
import com.emm.justchill.core.domain.shared.backup.preview.RestorePreview
import com.emm.justchill.core.domain.transaction.Transaction
import com.emm.justchill.core.domain.transaction.TransactionType
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month

internal val nothingLost: OnlyOnPhone = OnlyOnPhone(
    movements = 0,
    debts = 0,
    payments = 0,
    paymentsOfDebtsThatStay = 0,
    accountsMadeByHand = emptyList(),
    categoriesMadeByHand = emptyList(),
    monthsThatSetLimit = 0,
    limitInForce = null,
)

internal val fullLoss: OnlyOnPhone = OnlyOnPhone(
    movements = 12_345,
    debts = 12,
    payments = 340,
    paymentsOfDebtsThatStay = 34,
    accountsMadeByHand = listOf("Interbank", "Scotiabank", "Banco de la Nación").map(::accountNamed),
    categoriesMadeByHand = listOf("Universidad", "Mantenimiento").map(::categoryNamed),
    monthsThatSetLimit = 4,
    limitInForce = Money(1_250_000L),
)

internal val nothingLeftAlone: LeftAlone = LeftAlone(lentDebts = 0, borrowedDebts = 0, monthsThatSetLimit = 0)

internal fun questionOf(
    onlyOnPhone: OnlyOnPhone = nothingLost,
    leftAlone: LeftAlone = nothingLeftAlone,
    phone: LedgerFigures = LedgerFigures(movements = 412, debts = 5),
    copy: LedgerFigures = LedgerFigures(movements = 399, debts = 4),
    unreadRowsOfCopy: Int = 0,
): ReplaceQuestion = ReplaceQuestion(
    preview = RestorePreview(
        copyTakenAt = LocalDateTime(2026, Month.DECEMBER, 15, 21, 40),
        phone = phone,
        copy = copy,
        unreadRowsOfCopy = unreadRowsOfCopy,
        onlyOnPhone = onlyOnPhone,
        leftAlone = leftAlone,
        isPhoneUntouched = false,
    ),
    today = LocalDate(2026, Month.DECEMBER, 28),
)

internal fun accountNamed(name: String): Account = Account(AccountId(name), name)

internal fun categoryNamed(name: String): Category =
    Category(CategoryId(name), name, icon = "food", color = "green", categoryType = CategoryType.Spend)

internal fun ledgerOf(vararg movements: String): LocalSnapshot = LocalSnapshot(
    accounts = emptyList(),
    categories = emptyList(),
    transactions = movements.map(::movement),
    recurringMovements = emptyList(),
    loanDirections = LoanDirection.entries.toSet(),
    loans = emptyList(),
    loanPayments = emptyList(),
    monthlyLimits = emptyList(),
)

private fun movement(id: String): Transaction = Transaction(
    transactionId = TransactionId(id),
    type = TransactionType.Spend,
    amount = Money(1_800L),
    description = "",
    occurredAt = LocalDateTime(2026, Month.DECEMBER, 20, 12, 0),
    accountId = AccountId("cash"),
    categoryId = null,
)
