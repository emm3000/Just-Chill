package com.emm.justchill.feature.loan

import com.emm.justchill.feature.loan.addloan.AddLoanViewModel
import com.emm.justchill.feature.loan.addpayment.AddPaymentViewModel
import com.emm.justchill.feature.loan.editloan.EditLoanViewModel
import com.emm.justchill.feature.loan.editpayment.EditPaymentViewModel
import com.emm.justchill.feature.loan.loans.LoansViewModel
import com.emm.justchill.feature.loan.personloans.PersonLoansViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val loanModule: Module = module {
    viewModelOf(::LoansViewModel)

    viewModel { parameters ->
        PersonLoansViewModel(
            personKey = parameters[0],
            personName = parameters[1],
            direction = parameters[2],
            personLoansRepository = get(),
            todayFlow = get(),
        )
    }

    viewModel { parameters ->
        AddLoanViewModel(
            takenBack = parameters.getOrNull(),
            createLoan = get(),
            uniqueIdProvider = get(),
            personBalanceRepository = get(),
            loanUndoRepository = get(),
            todayFlow = get(),
            clock = get(),
            zone = get(),
            savedState = get(),
            logger = get(),
        )
    }

    viewModel { parameters ->
        AddPaymentViewModel(
            route = parameters.get(),
            registerPayment = get(),
            uniqueIdProvider = get(),
            personPaymentRepository = get(),
            loanPaymentRepository = get(),
            loanPaymentUndoRepository = get(),
            todayFlow = get(),
            clock = get(),
            zone = get(),
            savedState = get(),
        )
    }

    viewModel { parameters ->
        EditLoanViewModel(
            loanId = parameters.get(),
            loanRepository = get(),
            loanPaymentRepository = get(),
            personBalanceRepository = get(),
            updateLoan = get(),
            loanUndoRepository = get(),
            todayFlow = get(),
        )
    }

    viewModel { parameters ->
        EditPaymentViewModel(
            paymentId = parameters.get(),
            loanRepository = get(),
            loanPaymentRepository = get(),
            updatePayment = get(),
            loanPaymentUndoRepository = get(),
            todayFlow = get(),
        )
    }
}
