package com.emm.justchill.core.domain.shared.backup.preview

import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.LoanPayment
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.LoanPaymentId
import com.emm.justchill.core.domain.shared.Money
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

    suspend operator fun invoke(copy: DatedSnapshot, shown: PreviewedLedger? = null): PreviewedLedger {
        val phone: LocalSnapshot = liveLedger.export()
        return withContext(comparing) {
            if (shown != null && shown.ledger == phone) shown else PreviewedLedger(phone, preview(copy, phone))
        }
    }

    private fun preview(copy: DatedSnapshot, phone: LocalSnapshot): RestorePreview = RestorePreview(
        copyTakenAt = copy.exportedAt.toLocalDateTime(timeZone),
        phone = phone.figures(),
        copy = copy.content.figures(),
        unreadRowsOfCopy = copy.unreadRows,
        onlyOnPhone = onlyOnPhone(phone, copy.content),
        leftAlone = leftAlone(phone, copy.content),
        isPhoneUntouched = seeds.isUntouched(phone),
    )

    private fun onlyOnPhone(phone: LocalSnapshot, copy: LocalSnapshot): OnlyOnPhone {
        val copiedMovements: Set<TransactionId> = copy.transactions.mapTo(mutableSetOf()) { it.transactionId }
        val copiedDebts: Set<LoanId> = copy.loans.mapTo(mutableSetOf()) { it.id }
        val copiedAccounts: Set<AccountId> = copy.accounts.mapTo(mutableSetOf()) { it.accountId }
        val copiedCategories: Set<CategoryId> = copy.categories.mapTo(mutableSetOf()) { it.categoryId }
        val paymentsOnlyHere: List<LoanPayment> = paymentsOnlyOnPhone(phone, copy, copiedDebts)
        return OnlyOnPhone(
            movements = phone.transactions.count { it.transactionId !in copiedMovements },
            debts = phone.loans.count { it.direction in copy.loanDirections && it.id !in copiedDebts },
            payments = paymentsOnlyHere.size,
            paymentsOfDebtsThatStay = paymentsOnlyHere.count { it.loanId in copiedDebts },
            accountsMadeByHand = seeds.accountsMadeByHandIn(phone).filter { it.accountId !in copiedAccounts },
            categoriesMadeByHand = seeds.categoriesMadeByHandIn(phone).filter { it.categoryId !in copiedCategories },
            monthsThatSetLimit = monthsThatSetLimitOnlyOnPhone(phone, copy),
            limitInForce = limitInForceOnlyOnPhone(phone, copy),
        )
    }
}

private fun LocalSnapshot.figures(): LedgerFigures = LedgerFigures(movements = transactions.size, debts = loans.size)

private fun paymentsOnlyOnPhone(
    phone: LocalSnapshot,
    copy: LocalSnapshot,
    copiedDebts: Set<LoanId>,
): List<LoanPayment> {
    val replacedDebts: Set<LoanId> =
        phone.loans.filter { it.direction in copy.loanDirections }.mapTo(mutableSetOf(), Loan::id)
    val restorablePayments: Set<LoanPaymentId> =
        copy.loanPayments.filter { it.loanId in copiedDebts }.mapTo(mutableSetOf()) { it.id }
    return phone.loanPayments.filter { it.loanId in replacedDebts && it.id !in restorablePayments }
}

private fun monthsThatSetLimitOnlyOnPhone(phone: LocalSnapshot, copy: LocalSnapshot): Int {
    if (copy.monthlyLimits == null) return 0
    return (phone.monthsThatSetLimit() - copy.monthsThatSetLimit()).size
}

private fun limitInForceOnlyOnPhone(phone: LocalSnapshot, copy: LocalSnapshot): Money? {
    if (copy.monthlyLimits == null) return null
    return phone.limitInForce().takeIf { it != copy.limitInForce() }
}

private fun LocalSnapshot.limitInForce(): Money? = monthlyLimits.orEmpty().maxByOrNull { it.month }?.amount

private fun leftAlone(phone: LocalSnapshot, copy: LocalSnapshot): LeftAlone {
    val debtsLeft: List<Loan> = phone.loans.filter { it.direction !in copy.loanDirections }
    return LeftAlone(
        lentDebts = debtsLeft.count { it.direction == LoanDirection.Lent },
        borrowedDebts = debtsLeft.count { it.direction == LoanDirection.Borrowed },
        monthsThatSetLimit = if (copy.monthlyLimits == null) phone.monthsThatSetLimit().size else 0,
    )
}
