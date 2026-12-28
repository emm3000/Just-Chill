package com.emm.justchill.wiring

import com.emm.justchill.core.domain.limit.RemoveMonthlyLimitUseCase
import com.emm.justchill.core.domain.limit.SetMonthlyLimitUseCase
import com.emm.justchill.feature.home.homeModule
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.module

val homeWiring: Module = module {
    includes(homeModule)

    factoryOf(::SetMonthlyLimitUseCase)
    factoryOf(::RemoveMonthlyLimitUseCase)
}
