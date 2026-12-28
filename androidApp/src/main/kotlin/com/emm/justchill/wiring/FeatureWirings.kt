package com.emm.justchill.wiring

import com.emm.justchill.feature.report.di.reportModule
import org.koin.core.module.Module

val featureWirings: List<Module> = listOf(
    homeWiring,
    transactionWiring,
    accountWiring,
    categoryWiring,
    reportModule,
    loanWiring,
    profileWiring,
    authWiring,
)
