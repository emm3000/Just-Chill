package com.emm.justchill.core.database.loan

import app.cash.sqldelight.Query
import com.emm.justchill.core.database.JustChillDatabase
import com.emm.justchill.core.database.LedgerDatabase
import com.emm.justchill.core.database.LoansWithBalance
import com.emm.justchill.core.database.shared.nowMillis
import com.emm.justchill.core.domain.loan.LoanBalance
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.LoanPayment
import com.emm.justchill.core.domain.loan.LoansWithPerson
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode
import kotlinx.coroutines.flow.Flow
import kotlin.time.Clock

class PersonPaymentLocalDataSource(private val ledger: LedgerDatabase, private val clock: Clock) {

    fun loansWithPerson(personKey: String, direction: LoanDirection): Flow<LoansWithPerson> = ledger.observe(
        { loansQueries.loansWithBalance(personKey, direction.name) },
    ) { rows: Query<LoansWithBalance> ->
        LoansWithPerson(personKey, direction, rows.executeAsList().asLoanBalances())
    }

    suspend fun createTogether(loanPayments: List<LoanPayment>, shownLoans: LoansWithPerson): Unit = ledger.onIo {
        val now: Long = clock.nowMillis()
        transaction {
            ensureNotNotedYet(loanPayments)
            ensureAsShown(shownLoans)
            loanPayments.forEach { loanPayment: LoanPayment -> loan_paymentsQueries.insert(loanPayment, now) }
        }
    }

    private fun JustChillDatabase.ensureNotNotedYet(loanPayments: List<LoanPayment>) {
        val isAnyNoted: Boolean = loanPayments.any { loanPayment: LoanPayment ->
            undoQueries.loanPaymentRow(loanPayment.id.value).executeAsOneOrNull() != null
        }
        if (isAnyNoted) {
            throw DomainException.ValidationError(
                "The payment was already noted",
                ValidationCode.PaymentAlreadyNoted,
            )
        }
    }

    private fun JustChillDatabase.ensureAsShown(shown: LoansWithPerson) {
        val stored: List<LoanBalance> =
            loansQueries.loansWithBalance(shown.personKey, shown.direction.name).executeAsList().asLoanBalances()
        if (stored.toSet() != shown.balances.toSet()) {
            throw DomainException.ValidationError(
                "The loans are not the ones the payment was shared among on screen",
                ValidationCode.LoansChangedMeanwhile,
            )
        }
    }
}
