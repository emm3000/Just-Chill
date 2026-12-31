package com.emm.justchill.wiring

import com.emm.justchill.core.domain.limit.RemoveMonthlyLimitUseCase
import com.emm.justchill.core.domain.limit.SetMonthlyLimitUseCase
import com.emm.justchill.core.domain.shared.backup.FindStoppedCopiesUseCase
import com.emm.justchill.core.preferences.AppPreferences
import com.emm.justchill.feature.home.LimitOffer
import com.emm.justchill.feature.home.homeModule
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.module

val homeWiring: Module = module {
    includes(homeModule)

    factory<LimitOffer> { get<AppPreferences>() }
    factoryOf(::SetMonthlyLimitUseCase)
    factoryOf(::RemoveMonthlyLimitUseCase)
    factoryOf(::FindStoppedCopiesUseCase)
}
