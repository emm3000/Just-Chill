package com.emm.justchill.core.di

import com.emm.justchill.core.backup.DriveCopyOnLeaving
import com.emm.justchill.core.backup.LocalExportHistory
import com.emm.justchill.core.backup.drive.DefaultDriveCopyReader
import com.emm.justchill.core.backup.drive.DriveCleanUp
import com.emm.justchill.core.backup.drive.DriveLedgerCopier
import com.emm.justchill.core.domain.shared.backup.DriveCopyReader
import com.emm.justchill.core.domain.shared.backup.ExportHistory
import com.emm.justchill.core.domain.shared.backup.LedgerCopier
import com.emm.justchill.core.domain.shared.backup.RestoreSnapshotUseCase
import com.emm.justchill.core.domain.shared.backup.preview.CheckUntouchedLedgerUseCase
import com.emm.justchill.core.domain.shared.backup.preview.PreviewRestoreUseCase
import kotlinx.coroutines.Dispatchers
import org.koin.core.module.Module
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.factoryOf
import org.koin.core.qualifier.named
import org.koin.dsl.module

val backupModule: Module = module {
    factoryOf(::RestoreSnapshotUseCase)
    factory { PreviewRestoreUseCase(get(), get(), get(), comparing = Dispatchers.Default) }
    factoryOf(::CheckUntouchedLedgerUseCase)
    factoryOf(::LocalExportHistory) { bind<ExportHistory>() }
    factoryOf(::DriveCleanUp)
    factoryOf(::DefaultDriveCopyReader) { bind<DriveCopyReader>() }
    single<LedgerCopier> {
        DriveLedgerCopier(
            availability = get(),
            memory = get(),
            snapshots = get(),
            isUntouched = get(),
            backups = get(),
            drive = get(),
            cleanUp = get(),
            clock = get(),
            appVersion = get(named("appVersion")),
            logger = get(),
        )
    }
    single { DriveCopyOnLeaving(copier = get(), workManager = get(), scope = get(appScopeQualifier)) }
}
