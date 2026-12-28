package com.emm.justchill.core.domain.shared.backup.preview

import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.LoanPaymentId
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.shared.backup.DatedSnapshot
import com.emm.justchill.core.domain.shared.backup.LiveLedger
import com.emm.justchill.core.domain.shared.backup.LocalSnapshot
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

class PreviewRestoreUseCase(
    private val liveLedger: LiveLedger,
    private val seeds: LedgerSeeds,
    private val timeZone: TimeZone,
    private val comparing: CoroutineDispatcher,
) {

    suspend operator fun invoke(copy: DatedSnapshot): RestorePreview = invoke(copy, phone = liveLedger.export())

    suspend operator fun invoke(copy: DatedSnapshot, phone: LocalSnapshot): RestorePreview = withContext(comparing) {
        RestorePreview(
            copyDay = copy.exportedAt.toLocalDateTime(timeZone).date,
            phone = phone.figures(),
            copy = copy.content.figures(),
            onlyOnPhone = onlyOnPhone(phone, copy.content),
            leftAlone = leftAlone(phone, copy.content),
            isPhoneUntouched = seeds.isUntouched(phone),
        )
    }

    private fun onlyOnPhone(phone: LocalSnapshot, copy: LocalSnapshot): OnlyOnPhone {
        val copiedMovements: Set<TransactionId> = copy.transactions.mapTo(mutableSetOf()) { it.transactionId }
        val copiedDebts: Set<LoanId> = copy.loans.mapTo(mutableSetOf()) { it.id }
        val copiedAccounts: Set<AccountId> = copy.accounts.mapTo(mutableSetOf()) { it.accountId }
        val copiedCategories: Set<CategoryId> = copy.categories.mapTo(mutableSetOf()) { it.categoryId }
        return OnlyOnPhone(
            movements = phone.transactions.count { it.transactionId !in copiedMovements },
            debts = phone.loans.count { it.direction in copy.loanDirections && it.id !in copiedDebts },
            payments = paymentsOnlyOnPhone(phone, copy, copiedDebts),
            accountsMadeByHand = seeds.accountsMadeByHandIn(phone).filter { it.accountId !in copiedAccounts },
            categoriesMadeByHand = seeds.categoriesMadeByHandIn(phone).filter { it.categoryId !in copiedCategories },
            monthsWithLimit = monthsWithLimitOnlyOnPhone(phone, copy),
        )
    }
}

private fun LocalSnapshot.figures(): LedgerFigures = LedgerFigures(movements = transactions.size, debts = loans.size)

private fun paymentsOnlyOnPhone(phone: LocalSnapshot, copy: LocalSnapshot, copiedDebts: Set<LoanId>): Int {
    val replacedDebts: Set<LoanId> =
        phone.loans.filter { it.direction in copy.loanDirections }.mapTo(mutableSetOf(), Loan::id)
    val restorablePayments: Set<LoanPaymentId> =
        copy.loanPayments.filter { it.loanId in copiedDebts }.mapTo(mutableSetOf()) { it.id }
    return phone.loanPayments.count { it.loanId in replacedDebts && it.id !in restorablePayments }
}

private fun monthsWithLimitOnlyOnPhone(phone: LocalSnapshot, copy: LocalSnapshot): Int {
    if (copy.monthlyLimits == null) return 0
    return (phone.monthsWithLimit() - copy.monthsWithLimit()).size
}

private fun leftAlone(phone: LocalSnapshot, copy: LocalSnapshot): LeftAlone {
    val debtsLeft: List<Loan> = phone.loans.filter { it.direction !in copy.loanDirections }
    return LeftAlone(
        lentDebts = debtsLeft.count { it.direction == LoanDirection.Lent },
        borrowedDebts = debtsLeft.count { it.direction == LoanDirection.Borrowed },
        monthsWithLimit = if (copy.monthlyLimits == null) phone.monthsWithLimit().size else 0,
    )
}
