package com.emm.justchill.feature.home

import com.emm.justchill.feature.home.limitpad.LimitPadViewModel
import com.emm.justchill.feature.home.search.SearchViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val homeModule: Module = module {
    viewModelOf(::HomeViewModel)
    viewModelOf(::SearchViewModel)
    viewModelOf(::LimitPadViewModel)
}
