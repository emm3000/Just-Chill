package com.emm.justchill.core.di

import com.emm.justchill.core.domain.shared.logging.DiagnosticsLogger
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.core.module.Module
import org.koin.core.qualifier.Qualifier
import org.koin.core.qualifier.named
import org.koin.dsl.module

val appScopeQualifier: Qualifier = named("appScope")

val appScopeModule: Module = module {
    single<CoroutineScope>(appScopeQualifier) {
        val logger = get<DiagnosticsLogger>()
        val handler = CoroutineExceptionHandler { _, throwable ->
            logger.warn("uncaught in appScope", throwable)
        }
        CoroutineScope(SupervisorJob() + Dispatchers.Default + handler)
    }
}
