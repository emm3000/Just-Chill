package com.emm.justchill.core.backup

import com.emm.justchill.core.backup.auth.SessionBoundWork
import com.emm.justchill.core.domain.auth.GetSessionStatusUseCase
import com.emm.justchill.core.domain.shared.RemoteWriteMutex
import com.emm.justchill.core.domain.shared.backup.BackupHealth
import com.emm.justchill.core.domain.shared.backup.BackupMark
import com.emm.justchill.core.domain.shared.backup.BackupRepository
import com.emm.justchill.core.domain.shared.backup.BackupUploader
import com.emm.justchill.core.domain.shared.backup.GetBackupStalenessUseCase
import com.emm.justchill.core.domain.shared.backup.cloud.CloudSnapshots
import com.emm.justchill.core.domain.shared.backup.cloud.FindCopyInAccountUseCase
import com.emm.justchill.core.domain.shared.backup.cloud.UndecidedCopies
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.testing.FakeTodayFlow
import com.emm.justchill.core.testing.NoOpDiagnosticsLogger
import com.emm.justchill.core.testing.touchedLedgerCheck
import com.emm.justchill.feature.profile.cloud.CloudCopyReader
import com.emm.justchill.feature.profile.cloud.CloudCopyStatus
import com.emm.justchill.shell.SignedInAuthRepository
import com.russhwolf.settings.MapSettings
import io.github.jan.supabase.SupabaseClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

internal class PhoneOfTheAccount(
    private val storage: StorageOfTheAccount,
    private val clock: MovableClock,
    scope: CoroutineScope,
) {
    private val comingBack: MutableSharedFlow<Unit> = MutableSharedFlow()
    private val settings = MapSettings()
    private val client: SupabaseClient = runBlocking { storage.client() }
    private val cloudSnapshots: CloudSnapshots = DefaultCloudSnapshots(client, DefaultSnapshotReader(), TimeZone.UTC)
    private val ledger = LedgerChangedJustNow(clock)
    private val uploads = UploadsToTheStorage(storage)

    val metadata = DefaultBackupMetadataStore(settings)
    val copyDecisions = DefaultCopyDecisionStore(settings)
    val copyOwnership = DefaultCopyOwnershipStore(settings)
    val orchestrator: BackupOrchestrator = BackupOrchestrator(
        backupRepository = ledger,
        isLedgerUntouched = touchedLedgerCheck(),
        uploader = uploads,
        pruner = DefaultBackupPruner(client, clock, TimeZone.UTC),
        undecidedCopies = UndecidedCopies(metadata, copyDecisions, cloudSnapshots),
        copyDecisions = copyDecisions,
        copyOwnership = copyOwnership,
        metadata = metadata,
        remoteWriteMutex = RemoteWriteMutex(),
        getSessionStatus = GetSessionStatusUseCase(SignedInAuthRepository()),
        sessionBoundWork = SessionBoundWork(),
        appVersion = "1.0",
        clock = clock,
        timeZone = TimeZone.UTC,
        externalScope = scope,
        backgroundEvents = emptyFlow(),
        resumeEvents = comingBack,
        logger = NoOpDiagnosticsLogger(),
    )

    fun losesTheNextAnswer() {
        uploads.losesTheNextAnswer = true
    }

    fun chooseThisPhone(): Unit = runBlocking {
        orchestrator.keepThisPhone(cloudSnapshots.newestFirst().first().takenAt)
    }

    fun openAt(moment: Instant): Unit = runBlocking {
        clock.now = moment
        val failuresBefore: Int = orchestrator.health.value.consecutiveFailures
        comingBack.emit(Unit)
        orchestrator.health.first { health: BackupHealth ->
            health.mark?.recordedAt == moment.toEpochMilliseconds() || health.consecutiveFailures > failuresBefore
        }
        orchestrator.isBackingUp.first { isBackingUp: Boolean -> !isBackingUp }
    }

    fun bringBackCopyTakenAt(takenAt: Instant) {
        val mark = BackupMark(
            snapshotTakenAt = takenAt.toEpochMilliseconds(),
            recordedAt = clock.now.toEpochMilliseconds(),
            holdsWholeLedger = true,
        )
        orchestrator.record("ana", mark)
    }

    fun page(): CloudCopyStatus = runBlocking {
        val reader: CloudCopyReader = reader()
        reader.onPageShown()
        reader().first { status: CloudCopyStatus -> status != CloudCopyStatus.Loading }
    }

    private fun reader(): CloudCopyReader = CloudCopyReader(
        getSessionStatus = GetSessionStatusUseCase(SignedInAuthRepository()),
        backupController = orchestrator,
        backupRepository = ledger,
        getBackupStaleness = GetBackupStalenessUseCase(ledger, touchedLedgerCheck(), clock, TimeZone.UTC),
        isLedgerUntouched = touchedLedgerCheck(),
        findCopyInAccount = FindCopyInAccountUseCase(cloudSnapshots, copyOwnership, NoOpDiagnosticsLogger()),
        todayFlow = FakeTodayFlow(MutableStateFlow(clock.now.toLocalDateTime(TimeZone.UTC).date)),
        timeZone = TimeZone.UTC,
        logger = NoOpDiagnosticsLogger(),
    )
}

internal class MovableClock(@Volatile var now: Instant) : Clock {
    override fun now(): Instant = now
}

private class UploadsToTheStorage(private val storage: StorageOfTheAccount) : BackupUploader {

    @Volatile
    var losesTheNextAnswer: Boolean = false

    override suspend fun upload(userId: String, fileName: String, payload: String) {
        if (storage.isOffline) throw offline()
        storage.hold(fileName)
        if (losesTheNextAnswer) {
            losesTheNextAnswer = false
            throw offline()
        }
    }

    private fun offline(): DomainException = DomainException.NetworkUnavailable(IllegalStateException("offline"))
}

private class LedgerChangedJustNow(private val clock: Clock) : BackupRepository {
    override suspend fun exportToJson(exportedAt: Long, appVersion: String): String = "{}"
    override suspend fun latestLocalChangeAt(): Long = clock.now().toEpochMilliseconds()
    override fun observeLatestLocalChangeAt(): Flow<Long?> = flowOf(null)
}
