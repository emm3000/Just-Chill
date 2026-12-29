package com.emm.justchill.shell

import com.emm.justchill.core.domain.category.CategoryRepository
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.category.CategoryUpsert
import com.emm.justchill.core.domain.loan.CreateLoanUseCase
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.LoanInsert
import com.emm.justchill.core.domain.loan.LoanPayment
import com.emm.justchill.core.domain.loan.LoanPaymentRepository
import com.emm.justchill.core.domain.loan.PaymentMethod
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.LoanPaymentId
import com.emm.justchill.core.domain.shared.Money
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month

internal fun AppHostRule.saveOneOfEach(): Unit = runBlocking {
    val fares = LoanId("fares")
    val lentDay = LocalDateTime(2026, Month.AUGUST, 3, 9, 0)
    saveASpend()
    val _: Loan = get<CreateLoanUseCase>()(
        fares,
        LoanInsert(LoanDirection.Lent, "Ana", Money(20_000L), interestBps = 0, note = "Pasajes", lentAt = lentDay),
    )
    get<LoanPaymentRepository>().create(
        LoanPayment(LoanPaymentId("first"), fares, Money(500L), PaymentMethod.Cash, lentDay, note = ""),
    )
    get<CategoryRepository>().create(
        CategoryUpsert(CategoryId("food"), "Comida", "food", "orange", CategoryType.Spend),
    )
}
