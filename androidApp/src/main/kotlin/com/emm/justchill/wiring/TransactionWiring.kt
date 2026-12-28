package com.emm.justchill.wiring

import com.emm.justchill.core.domain.category.GetCategoryOrderUseCase
import com.emm.justchill.core.domain.split.SplitSpendUseCase
import com.emm.justchill.core.domain.transaction.CreateTransactionUseCase
import com.emm.justchill.core.domain.transaction.UpdateTransactionUseCase
import com.emm.justchill.feature.transaction.transactionModule
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.module

val transactionWiring: Module = module {
    includes(transactionModule)

    factoryOf(::CreateTransactionUseCase)
    factoryOf(::UpdateTransactionUseCase)
    factoryOf(::SplitSpendUseCase)
    factoryOf(::GetCategoryOrderUseCase)
}
