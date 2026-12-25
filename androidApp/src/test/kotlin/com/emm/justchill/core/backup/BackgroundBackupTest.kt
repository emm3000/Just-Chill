package com.emm.justchill.core.backup

import android.content.Context
import android.os.Looper
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ProcessLifecycleOwner
import com.emm.justchill.core.SupabaseConfig
import com.emm.justchill.core.backup.auth.DefaultAuthRepository
import com.emm.justchill.core.di.provideSupabaseClient
import com.emm.justchill.core.domain.auth.GetSessionStatusUseCase
import com.emm.justchill.core.domain.shared.RemoteWriteMutex
import com.emm.justchill.core.domain.shared.backup.BackupFailureReason
import com.emm.justchill.core.domain.shared.backup.BackupFailureState
import com.emm.justchill.core.domain.shared.backup.BackupMetadataStore
import com.emm.justchill.core.domain.shared.backup.BackupPruneReport
import com.emm.justchill.core.domain.shared.backup.BackupPruner
import com.emm.justchill.core.domain.shared.backup.BackupRepository
import com.emm.justchill.core.domain.shared.backup.ImportStats
import com.emm.justchill.core.lifecycle.backgroundEvents
import com.emm.justchill.core.lifecycle.resumeEvents
import com.emm.justchill.core.testing.NoOpDiagnosticsLogger
import com.russhwolf.settings.MapSettings
import com.russhwolf.settings.SettingsInitializer
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.annotations.SupabaseInternal
import io.github.jan.supabase.auth.MemorySessionManager
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.user.UserInfo
import io.github.jan.supabase.auth.user.UserSession
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondOk
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.headersOf
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExecutorCoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.datetime.TimeZone
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

// The client, the auth repository, the uploader and the process lifecycle are the production ones:
// what this suite pins is how supabase-kt's session behaves on the edge that starts the backup.
@OptIn(ExperimentalCoroutinesApi::class, SupabaseInternal::class)
class BackgroundBackupTest {

    private val mainThread: ExecutorCoroutineDispatcher = Executors.newSingleThreadExecutor().asCoroutineDispatcher()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val processLifecycle = ProcessLifecycleOwner.get().lifecycle as LifecycleRegistry
    private val bucket = FakeBucket()
    private val metadata = RecordingBackupMetadataStore(DefaultBackupMetadataStore(MapSettings()))
    private val client: SupabaseClient by lazy {
        provideSupabaseClient(
            config = SupabaseConfig(url = "https://project.supabase.co", anonKey = "test-anon-key"),
            sessions = MemorySessionManager(),
            clock = Clock.System,
            engine = MockEngine { request -> with(bucket) { answer(request) } },
        )
    }

    @Before
    fun setUp() {
        val mainLooper: Looper = mockk { every { thread } returns runBlocking(mainThread) { Thread.currentThread() } }
        mockkStatic(Looper::class)
        every { Looper.getMainLooper() } returns mainLooper
        Dispatchers.setMain(mainThread)
        SettingsInitializer().create(mockk<Context>(relaxed = true))
        metadata.setDestinationDisclosed(USER_ID, DISCLOSED_AT)
    }

    @After
    fun tearDown() {
        scope.cancel()
        client.auth.authScope.cancel()
        runBlocking { moveAppTo(Lifecycle.Event.ON_STOP) }
        Dispatchers.resetMain()
        mainThread.close()
        unmockkStatic(Looper::class)
    }

    @Test
    fun `leaving the app uploads the snapshot while the app stays in the background`() = runBlocking {
        openApp(FakeBackupRepository())

        moveAppTo(Lifecycle.Event.ON_STOP)

        assertEquals(CycleEnd.Uploaded, metadata.awaitCycleEnd())
        assertEquals(setOf("$SNAPSHOT_KEY.manifest.json", SNAPSHOT_KEY), bucket.objects.keys.toSet())
    }

    @Test
    fun `a sign-out while the snapshot is being written uploads nothing`() = runBlocking {
        openApp(FakeBackupRepository(onExport = { client.auth.clearSession() }))

        moveAppTo(Lifecycle.Event.ON_STOP)

        assertEquals(CycleEnd.Failed(BackupFailureReason.Unauthorized), metadata.awaitCycleEnd())
        assertEquals(emptySet(), bucket.objects.keys.toSet())
    }

    private suspend fun openApp(ledger: BackupRepository) {
        moveAppTo(Lifecycle.Event.ON_START)
        client.auth.awaitInitialization()
        client.auth.importSession(session())
        BackupOrchestrator(
            backupRepository = ledger,
            uploader = DefaultBackupUploader(client),
            pruner = NothingToPrune,
            metadata = metadata,
            remoteWriteMutex = RemoteWriteMutex(),
            getSessionStatus = GetSessionStatusUseCase(DefaultAuthRepository(client)),
            appVersion = "2.4.0",
            clock = FixedClock,
            timeZone = TimeZone.UTC,
            externalScope = scope,
            backgroundEvents = backgroundEvents(),
            resumeEvents = resumeEvents(),
            logger = NoOpDiagnosticsLogger(),
        ).also { it.start() }.health.first { it.canUploadToDestination }
        withTimeout(DEADLOCK_GUARD) { awaitLifecycleObservers() }
    }

    private suspend fun awaitLifecycleObservers() = withContext(Dispatchers.Main) {
        while (processLifecycle.observerCount < SESSION_AND_BACKUP_OBSERVERS) delay(OBSERVER_POLL)
    }

    private suspend fun moveAppTo(event: Lifecycle.Event) = withContext(Dispatchers.Main) {
        processLifecycle.handleLifecycleEvent(event)
    }

    private fun session(): UserSession = UserSession(
        accessToken = "access-token",
        refreshToken = "refresh-token",
        expiresIn = 3600L,
        tokenType = "bearer",
        user = UserInfo(id = USER_ID, aud = "authenticated", email = "user@example.com"),
    )
}

private const val USER_ID = "5f1a2b3c-0000-4000-8000-000000000001"
private const val SNAPSHOT_KEY = "$USER_ID/backup-v4-2026-08-14T12-00-00Z.json"
private val NOW: Instant = Instant.parse("2026-08-14T12:00:00Z")
private val CHANGED_AT: Long = Instant.parse("2026-08-14T10:00:00Z").toEpochMilliseconds()
private val DISCLOSED_AT: Long = Instant.parse("2026-08-01T00:00:00Z").toEpochMilliseconds()
private const val SESSION_AND_BACKUP_OBSERVERS = 3
private val OBSERVER_POLL: Duration = 5.milliseconds
private val EXPORT_DURATION: Duration = 200.milliseconds
private val DEADLOCK_GUARD: Duration = 30.seconds

private object FixedClock : Clock {
    override fun now(): Instant = NOW
}

private object NothingToPrune : BackupPruner {
    override suspend fun prune() = BackupPruneReport(kept = 1, deleted = 0, failedDeletes = emptyList())
}

private class FakeBackupRepository(private val onExport: suspend () -> Unit = {}) : BackupRepository {

    // The export outlasts supabase-kt's own reaction to the edge, as it does on a phone.
    override suspend fun exportToJson(exportedAt: Long, appVersion: String): String {
        onExport()
        delay(EXPORT_DURATION)
        return checkNotNull(javaClass.getResource("/backup/snapshot-v4-trunk.json")).readText()
    }

    override suspend fun importFromJson(json: String): ImportStats = error("no restore in this suite")

    override suspend fun latestLocalChangeAt(): Long = CHANGED_AT

    override fun observeLatestLocalChangeAt(): Flow<Long?> = emptyFlow()
}

private class FakeBucket {

    val objects: MutableMap<String, ByteArray> = ConcurrentHashMap()

    suspend fun MockRequestHandleScope.answer(request: HttpRequestData): HttpResponseData {
        val path: String = request.url.encodedPath
        val key: String = path.substringAfter("/backups/", missingDelimiterValue = "")
        return when {
            key.isEmpty() -> respondOk()

            request.method == HttpMethod.Get -> respond(objects.getValue(key))

            else -> {
                objects[key] = request.body.toByteArray()
                respond(
                    """{"Id":"object-id","Key":"backups/$key"}""",
                    headers = headersOf(HttpHeaders.ContentType, "application/json"),
                )
            }
        }
    }
}

private sealed interface CycleEnd {
    data object Uploaded : CycleEnd
    data class Failed(val reason: BackupFailureReason) : CycleEnd
}

private class RecordingBackupMetadataStore(private val store: BackupMetadataStore) : BackupMetadataStore by store {

    private val cycleEnd: CompletableDeferred<CycleEnd> = CompletableDeferred()

    suspend fun awaitCycleEnd(): CycleEnd = withTimeout(DEADLOCK_GUARD) { cycleEnd.await() }

    override fun setLastSuccessfulBackupAt(userId: String, epochMillis: Long) {
        store.setLastSuccessfulBackupAt(userId, epochMillis)
        cycleEnd.complete(CycleEnd.Uploaded)
    }

    override fun recordFailure(userId: String, reason: BackupFailureReason): BackupFailureState {
        cycleEnd.complete(CycleEnd.Failed(reason))
        return store.recordFailure(userId, reason)
    }
}
