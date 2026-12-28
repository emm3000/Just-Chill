package com.emm.justchill.feature.loan

import androidx.compose.ui.semantics.getOrNull
import com.emm.justchill.feature.loan.addloan.AddLoanViewModel
import com.emm.justchill.feature.loan.addpayment.AddPaymentViewModel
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
        LoanDetailViewModel(
            loanId = parameters.get(),
            loanRepository = get(),
            loanPaymentRepository = get(),
            deleteLoan = get(),
            registerLoanPayment = get(),
            updateLoanPayment = get(),
            todayFlow = get(),
            clock = get(),
            zone = get(),
        )
    }

    viewModel { parameters ->
        AddLoanViewModel(
            takenBack = parameters.getOrNull(),
            createLoan = get(),
            uniqueIdProvider = get(),
            personBalanceRepository = get(),
            todayFlow = get(),
            clock = get(),
            zone = get(),
            savedState = get(),
        )
    }

    viewModel { parameters ->
        AddPaymentViewModel(
            route = parameters.get(),
            registerPayment = get(),
            uniqueIdProvider = get(),
            personPaymentRepository = get(),
            loanPaymentRepository = get(),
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
            updateLoan = get(),
            todayFlow = get(),
            clock = get(),
            zone = get(),
        )
    }
}
