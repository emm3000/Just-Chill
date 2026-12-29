package com.emm.justchill.core.di

import com.emm.justchill.core.ledger.LedgerWrites
import com.emm.justchill.shell.UndoNoticeHolder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.plus
import org.koin.core.module.Module
import org.koin.dsl.module

val shellModule: Module = module {
    single { LedgerWrites(get()) }

    single {
        UndoNoticeHolder(
            scope = get<CoroutineScope>(appScopeQualifier) + Dispatchers.Main.immediate,
            timeSource = get(),
            ledgerWrites = get(),
        )
    }
}
