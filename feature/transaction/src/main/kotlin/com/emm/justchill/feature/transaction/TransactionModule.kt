package com.emm.justchill.feature.transaction

import com.emm.justchill.feature.transaction.capture.AddTransactionViewModel
import com.emm.justchill.feature.transaction.edit.EditTransactionViewModel
import com.emm.justchill.feature.transaction.split.SplitSpendViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val transactionModule: Module = module {
    viewModelOf(::AddTransactionViewModel)

    viewModel { parameters ->
        EditTransactionViewModel(
            transactionId = parameters.get(),
            updateTransaction = get(),
            transactionRepository = get(),
            transactionUndoRepository = get(),
            accountRepository = get(),
            categoryRepository = get(),
            todayFlow = get(),
        )
    }

    viewModel { parameters ->
        SplitSpendViewModel(
            transactionId = parameters.get(),
            transactionRepository = get(),
            accountRepository = get(),
            categoryRepository = get(),
            personBalanceRepository = get(),
            splitSpend = get(),
        )
    }
}
