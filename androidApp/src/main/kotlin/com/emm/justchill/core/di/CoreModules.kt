package com.emm.justchill.core.di

import org.koin.core.module.Module

val coreModules: List<Module> = listOf(
    backupModule,
    clockAndIdModule,
    supabaseModule,
    dataModule,
    appScopeModule,
    shellModule,
)
