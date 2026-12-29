package com.emm.justchill.feature.profile

import androidx.lifecycle.ViewModelStore
import com.emm.justchill.core.backup.DefaultCopyDecisionStore
import com.emm.justchill.core.backup.DefaultCopyOwnershipStore
import com.emm.justchill.core.backup.WiredBackup
import com.emm.justchill.core.backup.auth.SessionBoundWork
import com.emm.justchill.core.backup.wiredBackup
import com.emm.justchill.core.domain.auth.AuthUser
import com.emm.justchill.core.domain.auth.GetSessionStatusUseCase
import com.emm.justchill.core.domain.auth.SessionStatus
import com.emm.justchill.core.domain.category.CategoryRepository
import com.emm.justchill.core.domain.shared.RemoteWriteMutex
import com.emm.justchill.core.domain.shared.backup.BackupFailureReason
import com.emm.justchill.core.domain.shared.backup.BackupFailureState
import com.emm.justchill.core.domain.shared.backup.BackupMetadataStore
import com.emm.justchill.core.domain.shared.backup.BackupPruneReport
import com.emm.justchill.core.domain.shared.backup.BackupPruner
import com.emm.justchill.core.domain.shared.backup.BackupRepository
import com.emm.justchill.core.domain.shared.backup.BackupUploader
import com.emm.justchill.core.domain.shared.backup.ExportHistory
import com.emm.justchill.core.domain.shared.backup.GetBackupStalenessUseCase
import com.emm.justchill.core.domain.shared.backup.cloud.CheckCopiesFromElsewhereUseCase
import com.emm.justchill.core.domain.shared.backup.cloud.FindCopyInAccountUseCase
import com.emm.justchill.core.domain.shared.backup.cloud.UndecidedCopies
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode
import com.emm.justchill.core.domain.shared.logging.DiagnosticsLogger
import com.emm.justchill.core.preferences.ThemePreference
import com.emm.justchill.core.testing.FakeBackupAvailability
import com.emm.justchill.core.testing.FakeCloudSnapshots
import com.emm.justchill.core.testing.FakeMonthlyLimits
import com.emm.justchill.core.testing.FakeTodayFlow
import com.emm.justchill.core.testing.MainDispatcherRule
import com.emm.justchill.core.testing.touchedLedgerCheck
import com.emm.justchill.feature.profile.cloud.CloudCopyReader
import com.emm.justchill.feature.profile.replace.PhoneFileWriter
import com.emm.justchill.feature.profile.toText
import com.russhwolf.settings.MapSettings
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModelBackupFailureTest {

    private val testDispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(testDispatcher)

    private val backupRepository: BackupRepository = mockk(relaxed = true) {
        every { observeLatestLocalChangeAt() } returns flowOf(null)
    }
    private val uploader = mockk<BackupUploader>(relaxed = true)
    private val pruner = mockk<BackupPruner>(relaxed = true)
    private val metadata = mockk<BackupMetadataStore>(relaxed = true)
    private val copyDecisions = DefaultCopyDecisionStore(MapSettings())
    private val copyOwnership = DefaultCopyOwnershipStore(MapSettings())
    private val undecidedCopies = UndecidedCopies(metadata, copyDecisions, FakeCloudSnapshots())
    private val logger = mockk<DiagnosticsLogger>(relaxed = true)
    private val remoteWriteMutex = RemoteWriteMutex()

    private val sessionFlow = MutableStateFlow<SessionStatus>(SessionStatus.Initializing)
    private val getSessionStatus = mockk<GetSessionStatusUseCase>()
    private val backgroundFlow = MutableSharedFlow<Unit>(extraBufferCapacity = 8)
    private val resumeFlow = MutableSharedFlow<Unit>(extraBufferCapacity = 8)

    private val categoryRepository = mockk<CategoryRepository> {
        every { all() } returns flowOf(emptyList())
    }
    private val localExportHistory = mockk<ExportHistory>(relaxed = true) {
        every { daysSinceLastExport(any()) } returns null
    }
    private val todayFlow = FakeTodayFlow(MutableStateFlow(LocalDate(2026, 8, 28)))

    @Before
    fun setUp() {
        every { getSessionStatus.invoke() } returns sessionFlow
        coEvery { backupRepository.exportToJson(any(), any()) } returns PAYLOAD
        coEvery { pruner.prune() } returns BackupPruneReport(
            foundTakenAt = emptyList(),
            kept = 1,
            deleted = 0,
            failedDeletes = emptyList(),
        )
        every { metadata.mark(any()) } returns null
        every { metadata.destinationDisclosedAt(any()) } returns DISCLOSED_AT
        every { metadata.failureState(any()) } returns BackupFailureState.None
        every { metadata.recordFailure(any(), any()) } answers { BackupFailureState(1, secondArg()) }
    }

    @Test
    fun `an export the serializer could not encode does not blame the user`() = runTest(testDispatcher) {
        coEvery { backupRepository.exportToJson(any(), any()) } throws
            DomainException.SerializationError(RuntimeException("bad json"))

        assertEquals(
            "No pudimos armar tu copia. Es una falla de la app, no tuya.",
            backUpNow(),
            "a SerializationError must reach the user as ${BackupFailureReason.Serialization}",
        )
    }

    @Test
    fun `an upload that never left the phone tells the user to check the connection`() = runTest(testDispatcher) {
        coEvery { uploader.upload(any(), any(), any()) } throws
            DomainException.NetworkUnavailable(RuntimeException("connect timed out"))

        assertEquals(
            "No llegamos a la nube. Revisa tu internet y vuelve a intentar.",
            backUpNow(),
            "a NetworkUnavailable must reach the user as ${BackupFailureReason.Network}",
        )
    }

    @Test
    fun `a snapshot the server refused is not the user's to fix`() = runTest(testDispatcher) {
        coEvery { uploader.upload(any(), any(), any()) } throws DomainException.RemoteRejected(
            "Snapshot backup failed: the payload could not be uploaded. The server answered HTTP 413.",
            statusCode = 413,
            cause = RuntimeException("rest"),
        )

        assertEquals(
            "La nube no aceptó tu copia. La app vuelve a intentar más tarde.",
            backUpNow(),
            "a RemoteRejected must reach the user as ${BackupFailureReason.RemoteRejected}",
        )
    }

    @Test
    fun `a snapshot whose owner no longer holds the session asks for a new sign-in`() = runTest(testDispatcher) {
        coEvery { uploader.upload(any(), any(), any()) } throws DomainException.Unauthorized(
            "Snapshot backup failed: the signed-in account changed while the snapshot was being taken.",
        )

        assertEquals(
            "Tu sesión venció. Cierra sesión y vuelve a entrar para hacer la copia.",
            backUpNow(),
            "an Unauthorized must reach the user as ${BackupFailureReason.Unauthorized}",
        )
    }

    @Test
    fun `a lock another operation holds says wait, not try again`() = runTest(testDispatcher) {
        val holder = CompletableDeferred<Unit>()
        launch { remoteWriteMutex.withLock { holder.await() } }

        val shown: String = backUpNow()
        holder.complete(Unit)

        assertEquals(
            "Hay otra operación en curso. Tu copia se hace sola después.",
            shown,
            "the RemoteWriteMutex acquire timeout must reach the user as ${BackupFailureReason.Busy}",
        )
    }

    @Test
    fun `a payload that did not read back as uploaded says it was discarded`() = runTest(testDispatcher) {
        coEvery { uploader.upload(any(), any(), any()) } throws DomainException.ValidationError(
            "Snapshot backup failed: the payload read back does not match the digest its manifest states.",
            ValidationCode.BackupUploadUnverified,
        )

        assertEquals(
            "Tu copia no llegó completa y la descartamos. La app vuelve a intentar sola.",
            backUpNow(),
            "a BackupUploadUnverified must reach the user as ${BackupFailureReason.Unverified}",
        )
    }

    @Test
    fun `a ledger the device could not read names the phone, not the network`() = runTest(testDispatcher) {
        coEvery { backupRepository.exportToJson(any(), any()) } throws
            DomainException.DatabaseError(RuntimeException("disk I O error"), isDefect = true)

        assertEquals(
            "No pudimos leer lo que hay en este teléfono para copiarlo.",
            backUpNow(),
            "a DatabaseError must reach the user as ${BackupFailureReason.LocalDatabase}",
        )
    }

    @Test
    fun `a failure nothing classified still says a backup failed`() = runTest(testDispatcher) {
        coEvery { uploader.upload(any(), any(), any()) } throws IllegalStateException("nobody saw this coming")

        assertEquals(
            "No se pudo hacer la copia. No es algo que hayas hecho mal.",
            backUpNow(),
            "an exception the orchestrator had to wrap must reach the user as ${BackupFailureReason.Unknown}",
        )
    }

    private suspend fun TestScope.backUpNow(): String {
        val orchestrator: WiredBackup = buildOrchestrator()
        val store = ViewModelStore()
        val vm: ProfileViewModel = buildViewModel(orchestrator)
        store.put(PROFILE_VIEW_MODEL_KEY, vm)
        try {
            orchestrator.start()
            sessionFlow.emit(SessionStatus.Authenticated(AuthUser(userId = USER_ID, email = "a@b.com")))
            advanceUntilIdle()

            val messages: MutableList<ProfileMessage> = mutableListOf()
            val job: Job = launch {
                vm.effect.collect { effect -> if (effect is ProfileEffect.Notify) messages.add(effect.message) }
            }
            advanceUntilIdle()

            vm.onIntent(ProfileIntent.BackUpNow)
            advanceUntilIdle()
            job.cancel()

            return messages.single().toText()
        } finally {
            store.clear()
            advanceUntilIdle()
        }
    }

    private fun TestScope.buildOrchestrator(): WiredBackup = wiredBackup(
        backupRepository = backupRepository,
        isLedgerUntouched = touchedLedgerCheck(),
        uploader = uploader,
        pruner = pruner,
        undecidedCopies = undecidedCopies,
        copyDecisions = copyDecisions,
        copyOwnership = copyOwnership,
        metadata = metadata,
        remoteWriteMutex = remoteWriteMutex,
        getSessionStatus = getSessionStatus,
        sessionBoundWork = SessionBoundWork(),
        appVersion = APP_VERSION,
        clock = object : Clock {
            override fun now(): Instant = NOW
        },
        timeZone = TimeZone.UTC,
        externalScope = CoroutineScope(StandardTestDispatcher(testScheduler) + SupervisorJob()),
        backgroundEvents = backgroundFlow,
        resumeEvents = resumeFlow,
        logger = logger,
    )

    private fun buildViewModel(orchestrator: WiredBackup): ProfileViewModel = ProfileViewModel(
        fileReader = mockk(),
        previewRestore = mockk(),
        restoreSnapshot = mockk(),
        backupController = orchestrator,
        hasCopiesFromElsewhere = CheckCopiesFromElsewhereUseCase(
            authRepository = mockk(),
            undecidedCopies = undecidedCopies,
        ),
        cloudCopyReader = CloudCopyReader(
            getSessionStatus = getSessionStatus,
            backupController = orchestrator,
            backupRepository = backupRepository,
            getBackupStaleness = mockk<GetBackupStalenessUseCase>(relaxed = true),
            isLedgerUntouched = touchedLedgerCheck(),
            findCopyInAccount = FindCopyInAccountUseCase(FakeCloudSnapshots(), copyOwnership, logger),
            todayFlow = todayFlow,
            timeZone = TimeZone.UTC,
            logger = logger,
        ),
        backupAvailability = FakeBackupAvailability(isAvailable = false),
        exportTransactionsCsv = mockk(),
        themeSetting = ThemePreference(MapSettings()),
        phoneFileExport = PhoneFileExport(
            phoneFileWriter = PhoneFileWriter(
                backupRepository = backupRepository,
                todayFlow = todayFlow,
                clock = object : Clock {
                    override fun now(): Instant = NOW
                },
                appVersion = APP_VERSION,
            ),
            exportHistory = localExportHistory,
            todayFlow = todayFlow,
        ),
        rows = ProfileRowsReader(
            todayFlow = todayFlow,
            monthlyLimitRepository = FakeMonthlyLimits(),
            categoryRepository = categoryRepository,
            accountRepository = mockk { every { all() } returns flowOf(emptyList()) },
            getSessionStatus = getSessionStatus,
        ),
        todayFlow = todayFlow,
    )
}

private const val USER_ID = "user-1"
private const val PROFILE_VIEW_MODEL_KEY = "profile"
private const val APP_VERSION = "2.4.0"
private const val PAYLOAD = """{"schemaVersion":3}"""
private const val DISCLOSED_AT = 1_755_000_000_000L
private val NOW = Instant.parse("2026-08-16T10:00:00Z")
