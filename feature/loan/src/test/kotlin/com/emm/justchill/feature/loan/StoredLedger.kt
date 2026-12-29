package com.emm.justchill.feature.loan

import com.emm.justchill.core.domain.loan.DirectedPersonBalance
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanBalance
import com.emm.justchill.core.domain.loan.LoanPayment
import com.emm.justchill.core.domain.loan.LoanPaymentRepository
import com.emm.justchill.core.domain.loan.LoanPaymentUndoRepository
import com.emm.justchill.core.domain.loan.LoanRepository
import com.emm.justchill.core.domain.loan.LoanUndoRepository
import com.emm.justchill.core.domain.loan.LoanWithPayments
import com.emm.justchill.core.domain.loan.PersonBalance
import com.emm.justchill.core.domain.loan.PersonBalanceRepository
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.LoanPaymentId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.Undo
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.feature.loan.loans.open
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

internal class StoredLedger(vararg stored: LoanWithPayments) {

    val loans: MutableStateFlow<List<Loan>> = MutableStateFlow(stored.map { it.balance.loan })
    val payments: MutableStateFlow<List<LoanPayment>> = MutableStateFlow(stored.flatMap { it.payments })
    var isReadable: Boolean = true
    var refusal: DomainException? = null
    var gate: CompletableDeferred<Unit> = CompletableDeferred(Unit)
    var writes: Int = 0
        private set

    val loanRepository: LoanRepository = StoredLoans()
    val paymentRepository: LoanPaymentRepository = StoredPayments()

    val balances: PersonBalanceRepository = object : PersonBalanceRepository {
        override fun balancesInBothDirections(): Flow<List<DirectedPersonBalance>> = loans.whileReadable()
            .map { all: List<Loan> -> all.map { open(it.personName, it.direction, it.totalDue.cents) } }
    }

    val loanUndo: LoanUndoRepository = object : LoanUndoRepository {
        override suspend fun undoSave(saved: Loan): Unit = notAskedByAnEditor()

        override suspend fun deleteWithUndo(loanId: LoanId): Undo {
            awaitWrite()
            val deleted: Loan = loans.value.single { it.id == loanId }
            val paid: List<LoanPayment> = payments.value.filter { it.loanId == loanId }
            payments.value -= paid.toSet()
            loans.value -= deleted
            return Undo {
                loans.value += deleted
                payments.value += paid
            }
        }
    }

    val paymentUndo: LoanPaymentUndoRepository = object : LoanPaymentUndoRepository {
        override suspend fun undoSave(savedTogether: List<LoanPayment>): Unit = notAskedByAnEditor()

        override suspend fun deleteWithUndo(loanPaymentId: LoanPaymentId): Undo {
            awaitWrite()
            val deleted: LoanPayment = payments.value.single { it.id == loanPaymentId }
            payments.value -= deleted
            return Undo { payments.value += deleted }
        }
    }

    private suspend fun awaitWrite() {
        writes++
        gate.await()
        refusal?.let { throw it }
    }

    private fun <T> Flow<T>.whileReadable(): Flow<T> = map { value: T ->
        if (!isReadable) throw DomainException.DatabaseReadError(IOException("disk"), isDefect = true)
        value
    }

    private fun notAskedByAnEditor(): Nothing = error("An editor never asks for this")

    private inner class StoredLoans : LoanRepository {

        override fun byId(loanId: LoanId): Flow<Loan?> =
            loans.whileReadable().map { all: List<Loan> -> all.find { it.id == loanId } }

        override suspend fun update(loan: Loan) {
            awaitWrite()
            loans.value = loans.value.map { if (it.id == loan.id) loan else it }
        }

        override fun balancesByPerson(): Flow<List<PersonBalance>> = notAskedByAnEditor()

        override fun loansWithBalance(personKey: String): Flow<List<LoanBalance>> = notAskedByAnEditor()

        override suspend fun create(loan: Loan) {
            loans.value += loan
        }

        override suspend fun delete(loanId: LoanId): Unit = notAskedByAnEditor()
    }

    private inner class StoredPayments : LoanPaymentRepository {

        override fun byLoan(loanId: LoanId): Flow<List<LoanPayment>> =
            payments.whileReadable().map { all: List<LoanPayment> -> all.filter { it.loanId == loanId } }

        override fun byId(loanPaymentId: LoanPaymentId): Flow<LoanPayment?> =
            payments.whileReadable().map { all: List<LoanPayment> -> all.find { it.id == loanPaymentId } }

        override suspend fun paidSoFar(loanId: LoanId): Money = byLoan(loanId).first().totalPaid()

        override suspend fun update(loanPayment: LoanPayment) {
            awaitWrite()
            payments.value = payments.value.map { if (it.id == loanPayment.id) loanPayment else it }
        }

        override suspend fun create(loanPayment: LoanPayment): Unit = notAskedByAnEditor()

        override suspend fun delete(loanPaymentId: LoanPaymentId): Unit = notAskedByAnEditor()
    }
}
