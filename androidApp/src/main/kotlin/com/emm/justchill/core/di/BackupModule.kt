package com.emm.justchill.core.di

import com.emm.justchill.core.backup.LocalExportHistory
import com.emm.justchill.core.domain.shared.backup.ExportHistory
import com.emm.justchill.core.domain.shared.backup.RestoreSnapshotUseCase
import com.emm.justchill.core.domain.shared.backup.preview.CheckUntouchedLedgerUseCase
import com.emm.justchill.core.domain.shared.backup.preview.PreviewRestoreUseCase
import kotlinx.coroutines.Dispatchers
import org.koin.core.module.Module
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.module

val backupModule: Module = module {
    factoryOf(::RestoreSnapshotUseCase)
    factory { PreviewRestoreUseCase(get(), get(), get(), comparing = Dispatchers.Default) }
    factoryOf(::CheckUntouchedLedgerUseCase)
    factoryOf(::LocalExportHistory) { bind<ExportHistory>() }
}
