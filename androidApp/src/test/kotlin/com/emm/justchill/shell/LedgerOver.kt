package com.emm.justchill.shell

import com.emm.justchill.core.database.LedgerDatabase
import kotlinx.coroutines.CoroutineDispatcher
import org.koin.core.module.Module
import org.koin.dsl.module

internal fun ledgerOver(io: CoroutineDispatcher): Module = module {
    single { LedgerDatabase(database = get(), io = io) }
}
