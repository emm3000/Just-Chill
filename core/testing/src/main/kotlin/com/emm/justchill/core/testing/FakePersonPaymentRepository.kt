package com.emm.justchill.core.testing

import com.emm.justchill.core.domain.loan.LoanBalance
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.LoanPayment
import com.emm.justchill.core.domain.loan.LoansWithPerson
import com.emm.justchill.core.domain.loan.PersonPaymentRepository
import com.emm.justchill.core.domain.shared.LoanPaymentId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakePersonPaymentRepository(stored: List<LoanBalance> = emptyList()) : PersonPaymentRepository {

    val balances: MutableStateFlow<List<LoanBalance>> = MutableStateFlow(stored)

    val savedTogether: MutableList<List<LoanPayment>> = mutableListOf()

    var brokenRead: Flow<LoansWithPerson>? = null

    var refusal: DomainException? = null

    override fun loansWithPerson(personKey: String, direction: LoanDirection): Flow<LoansWithPerson> =
        brokenRead ?: balances.map { stored: List<LoanBalance> -> stored.with(personKey, direction) }

    override suspend fun createTogether(loanPayments: List<LoanPayment>, shownLoans: LoansWithPerson) {
        val refused: DomainException? = refusal ?: refusalOf(loanPayments, shownLoans)
        if (refused != null) throw refused
        balances.value = balances.value.map { balance: LoanBalance -> balance.paidWith(loanPayments) }
        savedTogether += listOf(loanPayments)
    }

    private fun refusalOf(loanPayments: List<LoanPayment>, shownLoans: LoansWithPerson): DomainException? {
        val savedIds: Set<LoanPaymentId> = savedTogether.flatten().map(LoanPayment::id).toSet()
        val stored: LoansWithPerson = balances.value.with(shownLoans.personKey, shownLoans.direction)
        return when {
            loanPayments.any { it.id in savedIds } ->
                DomainException.ValidationError("The payment was saved before", ValidationCode.PaymentAlreadyNoted)

            stored.balances.toSet() != shownLoans.balances.toSet() ->
                DomainException.ValidationError("The loans shown are old", ValidationCode.LoansChangedMeanwhile)

            else -> null
        }
    }

    private fun List<LoanBalance>.with(personKey: String, direction: LoanDirection): LoansWithPerson = LoansWithPerson(
        personKey = personKey,
        direction = direction,
        balances = filter { it.loan.personKey == personKey && it.loan.direction == direction },
    )

    private fun LoanBalance.paidWith(loanPayments: List<LoanPayment>): LoanBalance {
        val paidNow: Long = loanPayments.filter { it.loanId == loan.id }.sumOf { it.amount.cents }
        return copy(paidSoFar = paidSoFar + Money(paidNow))
    }
}
