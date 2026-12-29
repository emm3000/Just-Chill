package com.emm.justchill.core.backup

import com.emm.justchill.core.backup.auth.SessionBoundWork
import com.emm.justchill.core.domain.auth.AuthRepository
import com.emm.justchill.core.domain.auth.DeleteUserAccountUseCase
import com.emm.justchill.core.domain.auth.GetSessionStatusUseCase
import com.emm.justchill.core.domain.shared.RemoteWriteMutex
import com.emm.justchill.core.domain.shared.backup.BackupHealth
import com.emm.justchill.core.domain.shared.backup.BackupMark
import com.emm.justchill.core.domain.shared.backup.BackupPruneReport
import com.emm.justchill.core.domain.shared.backup.BackupPruner
import com.emm.justchill.core.domain.shared.backup.BackupRepository
import com.emm.justchill.core.domain.shared.backup.BackupUploader
import com.emm.justchill.core.domain.shared.backup.cloud.CloudSnapshot
import com.emm.justchill.core.domain.shared.backup.cloud.UndecidedCopies
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.testing.FakeCloudSnapshots
import com.emm.justchill.core.testing.NoOpDiagnosticsLogger
import com.emm.justchill.core.testing.cloudSnapshotTakenAt
import com.emm.justchill.core.testing.touchedLedgerCheck
import com.emm.justchill.shell.SignedInAuthRepository
import com.russhwolf.settings.MapSettings
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.annotations.SupabaseExperimental
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.minimalConfig
import io.github.jan.supabase.auth.user.UserInfo
import io.github.jan.supabase.auth.user.UserSession
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.storage.Storage
import io.github.jan.supabase.storage.resumable.MemoryResumableCache
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.junit.After
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Clock
import kotlin.time.Instant

class DeletionStoppedHalfWayTest {

    private val scope: CoroutineScope = CoroutineScope(Dispatchers.Unconfined + SupervisorJob())
    private val comingBack: MutableSharedFlow<Unit> = MutableSharedFlow()
    private val authRepository: AuthRepository = SignedInAuthRepository()
    private val remoteWriteMutex = RemoteWriteMutex()
    private val uploader = UploadsHeard()
    private val copyOfToday: BackupMark =
        BackupMark.uploadedAt(Instant.parse("2026-12-28T09:00:00Z").toEpochMilliseconds())
    private val metadata = DefaultBackupMetadataStore(MapSettings()).apply {
        setMark(USER_ID, copyOfToday)
        setDestinationDisclosed(USER_ID, DISCLOSED_AT)
    }
    private val survivors = FakeCloudSnapshots()
    private val copyDecisions = DefaultCopyDecisionStore(MapSettings())
    private val orchestrator: BackupOrchestrator = BackupOrchestrator(
        backupRepository = LedgerChangedAfterTheCopy,
        isLedgerUntouched = touchedLedgerCheck(),
        uploader = uploader,
        pruner = NoOldCopies,
        undecidedCopies = UndecidedCopies(metadata, copyDecisions, survivors),
        copyDecisions = copyDecisions,
        metadata = metadata,
        remoteWriteMutex = remoteWriteMutex,
        getSessionStatus = GetSessionStatusUseCase(authRepository),
        sessionBoundWork = SessionBoundWork(),
        appVersion = "1.0",
        clock = LaterThatDay,
        timeZone = TimeZone.UTC,
        externalScope = scope,
        backgroundEvents = emptyFlow(),
        resumeEvents = comingBack,
        logger = NoOpDiagnosticsLogger(),
    )

    @After
    fun tearDown() {
        scope.cancel()
    }

    @Test
    fun `once a copy is gone the next cycle makes another, under the same consent`() = runBlocking {
        orchestrator.start()
        val server = CopiesOnTheServer(TODAY, OLD).apply { refusesToDelete += OLD }

        assertFailsWith<DomainException.BackupsNotErased> { deleteAccountOn(server) }

        assertEquals(listOf(OLD), server.copies)
        survivors.copies = listOf(copyNamed(OLD, Instant.parse("2026-12-01T09:00:00Z")))
        assertEquals(healthWith(mark = null), orchestrator.health.value)
        comingBack.emit(Unit)
        assertEquals(1, uploader.uploads)
    }

    @Test
    fun `while no copy is gone the record stays and no other copy is made`() = runBlocking {
        orchestrator.start()
        val server = CopiesOnTheServer(TODAY, OLD).apply { refusesToDelete += listOf(TODAY, OLD) }

        assertFailsWith<DomainException.BackupsNotErased> { deleteAccountOn(server) }

        assertEquals(listOf(TODAY, OLD), server.deletesAsked)
        assertEquals(listOf(TODAY, OLD), server.copies)
        assertEquals(healthWith(copyOfToday), orchestrator.health.value)
        comingBack.emit(Unit)
        assertEquals(0, uploader.uploads)
    }

    private fun healthWith(mark: BackupMark?): BackupHealth = BackupHealth(
        mark = mark,
        consecutiveFailures = 0,
        lastFailureReason = null,
        canUploadToDestination = true,
        isAwaitingCopyDecision = false,
    )

    private fun copyNamed(fileName: String, takenAt: Instant): CloudSnapshot =
        cloudSnapshotTakenAt(takenAt.toLocalDateTime(TimeZone.UTC), USER_ID).copy(fileName = fileName)

    private suspend fun deleteAccountOn(server: CopiesOnTheServer) {
        DeleteUserAccountUseCase(
            authRepository = authRepository,
            backupEraser = DefaultBackupEraser(clientOf(server)),
            backupRecordEraser = orchestrator,
            remoteWriteMutex = remoteWriteMutex,
            logger = NoOpDiagnosticsLogger(),
        )()
    }

    @OptIn(SupabaseExperimental::class)
    private suspend fun clientOf(server: CopiesOnTheServer): SupabaseClient = createSupabaseClient(
        supabaseUrl = "https://project.supabase.co",
        supabaseKey = "test-anon-key",
    ) {
        httpEngine = MockEngine { request -> with(server) { answer(request) } }
        install(Auth) { minimalConfig() }
        install(Storage) { resumable { cache = MemoryResumableCache() } }
    }.also { client ->
        client.auth.awaitInitialization()
        client.auth.importSession(session, autoRefresh = false)
    }

    private companion object {
        const val USER_ID: String = "ana"
        const val DISCLOSED_AT: Long = 1_786_000_000_000L
        const val TODAY: String = "backup-v6-2026-12-28T09-00-00Z.json"
        const val OLD: String = "backup-v6-2026-12-01T09-00-00Z.json"
        val session: UserSession = UserSession(
            accessToken = "access-token",
            refreshToken = "refresh-token",
            expiresIn = 3600L,
            tokenType = "bearer",
            user = UserInfo(id = USER_ID, aud = "authenticated"),
        )
    }
}

private class CopiesOnTheServer(vararg names: String) {

    val copies: MutableList<String> = names.toMutableList()
    val refusesToDelete: MutableSet<String> = mutableSetOf()
    val deletesAsked: MutableList<String> = mutableListOf()

    suspend fun MockRequestHandleScope.answer(request: HttpRequestData): HttpResponseData {
        val body: String = request.body.toByteArray().decodeToString()
        return if (request.method == HttpMethod.Delete) {
            answerDelete(copies.first { copy: String -> copy in body })
        } else {
            json(if ("\"offset\":0" in body) copies.toListing() else "[]")
        }
    }

    private fun MockRequestHandleScope.answerDelete(name: String): HttpResponseData {
        deletesAsked += name
        if (name in refusesToDelete) return json("""{"message":"boom"}""", HttpStatusCode.InternalServerError)
        copies -= name
        return json("[]")
    }

    private fun MockRequestHandleScope.json(
        content: String,
        status: HttpStatusCode = HttpStatusCode.OK,
    ): HttpResponseData = respond(content, status, headersOf(HttpHeaders.ContentType, "application/json"))

    private fun List<String>.toListing(): String = joinToString(prefix = "[", postfix = "]") { name: String ->
        """{"name":"$name","id":"$name","metadata":{},""" +
            """"created_at":"$DAY","updated_at":"$DAY","last_accessed_at":"$DAY"}"""
    }

    private companion object {
        const val DAY: String = "2026-12-28T09:00:00Z"
    }
}

private class UploadsHeard : BackupUploader {

    var uploads: Int = 0
        private set

    override suspend fun upload(userId: String, fileName: String, payload: String) {
        uploads++
    }
}

private object NoOldCopies : BackupPruner {
    override suspend fun prune(): BackupPruneReport = BackupPruneReport(
        kept = 1,
        deleted = 0,
        failedDeletes = emptyList(),
    )
}

private object LedgerChangedAfterTheCopy : BackupRepository {
    override suspend fun exportToJson(exportedAt: Long, appVersion: String): String = "{}"
    override suspend fun latestLocalChangeAt(): Long = Instant.parse("2026-12-28T10:00:00Z").toEpochMilliseconds()
    override fun observeLatestLocalChangeAt(): Flow<Long?> = emptyFlow()
}

private object LaterThatDay : Clock {
    override fun now(): Instant = Instant.parse("2026-12-28T11:00:00Z")
}
