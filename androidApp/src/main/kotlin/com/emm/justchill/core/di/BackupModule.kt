package com.emm.justchill.core.di

import com.emm.justchill.core.backup.AnotherPhone
import com.emm.justchill.core.backup.BackupOrchestrator
import com.emm.justchill.core.backup.BackupRecord
import com.emm.justchill.core.backup.BackupRecordLock
import com.emm.justchill.core.backup.ChangesAfterAFailure
import com.emm.justchill.core.backup.DefaultBackupMetadataStore
import com.emm.justchill.core.backup.DefaultCopyDecisionStore
import com.emm.justchill.core.backup.DefaultCopyOwnershipStore
import com.emm.justchill.core.backup.FirstUploadWait
import com.emm.justchill.core.backup.LedgerUpload
import com.emm.justchill.core.backup.LocalExportHistory
import com.emm.justchill.core.backup.OwedRetryStore
import com.emm.justchill.core.backup.PublishedHealth
import com.emm.justchill.core.backup.RetentionAfterUpload
import com.emm.justchill.core.backup.SignedInAccount
import com.emm.justchill.core.backup.SnapshotCycle
import com.emm.justchill.core.backup.SnapshotRefusals
import com.emm.justchill.core.backup.auth.sessionBoundWork
import com.emm.justchill.core.domain.shared.RemoteWriteMutex
import com.emm.justchill.core.domain.shared.backup.BackupController
import com.emm.justchill.core.domain.shared.backup.BackupMarkReader
import com.emm.justchill.core.domain.shared.backup.BackupMarkRecorder
import com.emm.justchill.core.domain.shared.backup.BackupMetadataStore
import com.emm.justchill.core.domain.shared.backup.BackupRecordEraser
import com.emm.justchill.core.domain.shared.backup.ExportHistory
import com.emm.justchill.core.domain.shared.backup.GetBackupStalenessUseCase
import com.emm.justchill.core.domain.shared.backup.LedgerReplacementListener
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

    factory { OwedRetryStore(get(durableSettingsQualifier)) } withOptions {
        bind<LedgerReplacementListener>()
    }

    factoryOf(::UndecidedCopies)

    factoryOf(::LocalExportHistory) { bind<ExportHistory>() }

    single { RemoteWriteMutex() }

    singleOf(::SignedInAccount)

    singleOf(::BackupRecordLock)

    singleOf(::PublishedHealth)

    factoryOf(::AnotherPhone)

    singleOf(::BackupRecord) {
        bind<BackupMarkRecorder>()
        bind<BackupRecordEraser>()
    }

    factoryOf(::FirstUploadWait)

    factoryOf(::SnapshotRefusals)

    factory {
        LedgerUpload(
            backupRepository = get(),
            metadata = get(),
            uploader = get(),
            firstUploadWait = get(),
            anotherPhone = get(),
            record = get(),
            account = get(),
            appVersion = get(named("appVersion")),
            clock = get(),
            logger = get(),
        )
    }

    factoryOf(::RetentionAfterUpload)

    factoryOf(::SnapshotCycle)

    factoryOf(::ChangesAfterAFailure)

    single {
        BackupOrchestrator(
            snapshotCycle = get(),
            record = get(),
            published = get(),
            account = get(),
            changesAfterAFailure = get(),
            getSessionStatus = get(),
            sessionBoundWork = get<SupabaseClient>().sessionBoundWork(),
            externalScope = get(appScopeQualifier),
            backgroundEvents = backgroundEvents(),
            resumeEvents = resumeEvents(),
            logger = get(),
        )
    } withOptions {
        bind<BackupController>()
    }

    factoryOf(::RestoreCloudSnapshotUseCase)

    factoryOf(::CheckCopiesFromElsewhereUseCase)

    factoryOf(::FindCopyInAccountUseCase)
}
