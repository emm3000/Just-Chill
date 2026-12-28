package com.emm.justchill.core.domain.shared.backup

import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.limit.MonthlyLimit
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.LoanPayment
import com.emm.justchill.core.domain.recurring.RecurringMovement
import com.emm.justchill.core.domain.transaction.Transaction

data class LocalSnapshot(
    val accounts: List<Account>,
    val categories: List<Category>,
    val transactions: List<Transaction>,
    val recurringMovements: List<RecurringMovement>?,
    val loanDirections: Set<LoanDirection>,
    val loans: List<Loan>,
    val loanPayments: List<LoanPayment>,
    val monthlyLimits: List<MonthlyLimit>?,
)
