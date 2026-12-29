package com.emm.justchill.core.di

import com.emm.justchill.core.backup.BackupOrchestrator
import com.emm.justchill.core.backup.DefaultBackupMetadataStore
import com.emm.justchill.core.backup.DefaultCopyDecisionStore
import com.emm.justchill.core.backup.DefaultCopyOwnershipStore
import com.emm.justchill.core.backup.LocalExportHistory
import com.emm.justchill.core.backup.auth.sessionBoundWork
import com.emm.justchill.core.domain.shared.RemoteWriteMutex
import com.emm.justchill.core.domain.shared.backup.BackupController
import com.emm.justchill.core.domain.shared.backup.BackupMarkReader
import com.emm.justchill.core.domain.shared.backup.BackupMarkRecorder
import com.emm.justchill.core.domain.shared.backup.BackupMetadataStore
import com.emm.justchill.core.domain.shared.backup.BackupRecordEraser
import com.emm.justchill.core.domain.shared.backup.ExportHistory
import com.emm.justchill.core.domain.shared.backup.GetBackupStalenessUseCase
import com.emm.justchill.core.domain.shared.backup.RestoreSnapshotUseCase
import com.emm.justchill.core.domain.shared.backup.cloud.CheckCopiesFromElsewhereUseCase
import com.emm.justchill.core.domain.shared.backup.cloud.CopyDecisionStore
import com.emm.justchill.core.domain.shared.backup.cloud.CopyOwnershipStore
import com.emm.justchill.core.domain.shared.backup.cloud.FindCopyInAccountUseCase
import com.emm.justchill.core.domain.shared.backup.cloud.RestoreCloudSnapshotUseCase
import com.emm.justchill.core.domain.shared.backup.cloud.UndecidedCopies
import com.emm.justchill.core.domain.shared.backup.preview.CheckUntouchedLedgerUseCase
import com.emm.justchill.core.domain.shared.backup.preview.PreviewRestoreUseCase
import com.emm.justchill.core.lifecycle.backgroundEvents
import com.emm.justchill.core.lifecycle.resumeEvents
import io.github.jan.supabase.SupabaseClient
import kotlinx.coroutines.Dispatchers
import org.koin.core.module.Module
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.withOptions
import org.koin.core.qualifier.named
import org.koin.dsl.module

val backupModule: Module = module {
    factoryOf(::RestoreSnapshotUseCase)

    factory { PreviewRestoreUseCase(get(), get(), get(), comparing = Dispatchers.Default) }

    factoryOf(::CheckUntouchedLedgerUseCase)

    factoryOf(::GetBackupStalenessUseCase)

    factory { DefaultBackupMetadataStore(get(durableSettingsQualifier)) } withOptions {
        bind<BackupMetadataStore>()
        bind<BackupMarkReader>()
    }

    factoryOf(::DefaultCopyDecisionStore) { bind<CopyDecisionStore>() }
    factoryOf(::DefaultCopyOwnershipStore) { bind<CopyOwnershipStore>() }

    factoryOf(::UndecidedCopies)

    factoryOf(::LocalExportHistory) { bind<ExportHistory>() }

    single { RemoteWriteMutex() }

    single {
        BackupOrchestrator(
            backupRepository = get(),
            isLedgerUntouched = get(),
            uploader = get(),
            pruner = get(),
            undecidedCopies = get(),
            copyDecisions = get(),
            copyOwnership = get(),
            metadata = get(),
            remoteWriteMutex = get(),
            getSessionStatus = get(),
            sessionBoundWork = get<SupabaseClient>().sessionBoundWork(),
            appVersion = get(named("appVersion")),
            clock = get(),
            timeZone = get(),
            externalScope = get(appScopeQualifier),
            backgroundEvents = backgroundEvents(),
            resumeEvents = resumeEvents(),
            logger = get(),
        )
    } withOptions {
        bind<BackupController>()
        bind<BackupMarkRecorder>()
        bind<BackupRecordEraser>()
    }

    factoryOf(::RestoreCloudSnapshotUseCase)

    factoryOf(::CheckCopiesFromElsewhereUseCase)

    factoryOf(::FindCopyInAccountUseCase)
}
