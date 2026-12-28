package com.emm.justchill.wiring

import com.emm.justchill.core.domain.category.GetCategoryOrderUseCase
import com.emm.justchill.core.domain.split.SplitSpendUseCase
import com.emm.justchill.core.domain.transaction.CreateTransactionUseCase
import com.emm.justchill.core.domain.transaction.DeleteTransactionUseCase
import com.emm.justchill.core.domain.transaction.GetFrequentCombosUseCase
import com.emm.justchill.core.domain.transaction.GetTopUsedCategoryIdsUseCase
import com.emm.justchill.core.domain.transaction.UpdateTransactionUseCase
import com.emm.justchill.feature.transaction.capture.GetSpendShortcutCombos
import com.emm.justchill.feature.transaction.list.GetLedgerGroups
import com.emm.justchill.feature.transaction.transactionModule
import kotlinx.coroutines.Dispatchers
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.module

val transactionWiring: Module = module {
    includes(transactionModule)

    factoryOf(::CreateTransactionUseCase)
    factoryOf(::UpdateTransactionUseCase)
    factoryOf(::DeleteTransactionUseCase)
    factoryOf(::SplitSpendUseCase)
    factoryOf(::GetTopUsedCategoryIdsUseCase)
    factoryOf(::GetFrequentCombosUseCase)
    factoryOf(::GetCategoryOrderUseCase)
    factoryOf(::GetSpendShortcutCombos)
    factory { GetLedgerGroups(grouping = Dispatchers.Default) }
}
