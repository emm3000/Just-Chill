package com.emm.justchill.core.backup.auth

import com.emm.justchill.core.backup.DefaultBackupEraser
import com.emm.justchill.core.domain.auth.DeleteUserAccountUseCase
import com.emm.justchill.core.domain.shared.RemoteWriteMutex
import com.emm.justchill.core.domain.shared.backup.BackupMetadataStore
import com.emm.justchill.core.domain.shared.error.DomainException
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.annotations.SupabaseExperimental
import io.github.jan.supabase.annotations.SupabaseInternal
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.minimalConfig
import io.github.jan.supabase.auth.status.RefreshFailureCause
import io.github.jan.supabase.auth.user.UserInfo
import io.github.jan.supabase.auth.user.UserSession
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.storage.Storage
import io.github.jan.supabase.storage.resumable.MemoryResumableCache
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondOk
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpStatusCode
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.io.IOException
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue
import io.github.jan.supabase.auth.status.SessionStatus as SupabaseSessionStatus

@OptIn(SupabaseInternal::class)
class DefaultAuthRepositoryDeleteAccountTest {

    @Test
    fun `deleteAccount clears the session when the RPC succeeds but the revoke POST fails`() = runTest {
        val client = clientWithSession { request ->
            if (request.url.encodedPath == LOGOUT_PATH) throw IOException("network is unreachable") else respondOk()
        }
        val repository = DefaultAuthRepository(client)

        repository.deleteAccount()

        assertTrue(client.auth.sessionStatus.value is SupabaseSessionStatus.NotAuthenticated)
        assertNull(client.auth.currentSessionOrNull())
    }

    @Test
    fun `deleteAccount clears the session when the RPC and the revoke POST both succeed`() = runTest {
        val client = clientWithSession { respondOk() }
        val repository = DefaultAuthRepository(client)

        repository.deleteAccount()

        assertTrue(client.auth.sessionStatus.value is SupabaseSessionStatus.NotAuthenticated)
        assertNull(client.auth.currentSessionOrNull())
    }

    @Test
    fun `deleteAccount clears the session even when a cancellation interrupts the revoke POST`() =
        runTest(timeout = HANG_BOUND) {
            val revokeStarted = CompletableDeferred<Unit>()
            val client = clientWithHangingRevoke { revokeStarted.complete(Unit) }
            val repository = DefaultAuthRepository(client)

            val deferred = async { repository.deleteAccount() }
            revokeStarted.await()
            deferred.cancel()

            assertFailsWith<CancellationException> {
                deferred.await()
            }
            assertTrue(
                client.auth.sessionStatus.value is SupabaseSessionStatus.NotAuthenticated,
                "The account is already gone server-side, so a cancelled revoke must still leave " +
                    "the device signed out — not Authenticated against an account that no longer exists.",
            )
            assertNull(client.auth.currentSessionOrNull())
        }

    @Test
    fun `deleteAccount propagates a failing RPC and leaves the session untouched`() = runTest {
        val client = clientWithSession { request ->
            if (request.url.encodedPath == RPC_PATH) {
                respond(content = RPC_FAILURE_BODY, status = HttpStatusCode.InternalServerError)
            } else {
                respondOk()
            }
        }
        val repository = DefaultAuthRepository(client)

        assertFailsWith<DomainException.RemoteRejected> {
            repository.deleteAccount()
        }
        assertTrue(client.auth.sessionStatus.value is SupabaseSessionStatus.Authenticated)
    }

    @Test
    fun `deleteAccount with an unrefreshed session is a network failure, not a request to sign in`() = runTest {
        val client: SupabaseClient = clientRequiringSession { throw IOException("network is unreachable") }
        val offline = RefreshFailureCause.NetworkError(IOException("offline"))
        client.auth.setSessionStatus(SupabaseSessionStatus.RefreshFailure(offline))

        assertFailsWith<DomainException.NetworkUnavailable> { DefaultAuthRepository(client).deleteAccount() }
    }

    @Test
    fun `deleteAccount with nobody signed in still asks to sign in`() = runTest {
        val client: SupabaseClient = clientRequiringSession { respondOk() }
        client.auth.clearSession()

        assertFailsWith<DomainException.Unauthorized> { DefaultAuthRepository(client).deleteAccount() }
    }

    @Test
    fun `deleting the account with an unrefreshed session erases nothing and never asks to sign in`() = runBlocking {
        val requests: MutableList<String> = CopyOnWriteArrayList()
        val client: SupabaseClient = clientRequiringSession { request ->
            requests += request.url.encodedPath
            throw IOException("network is unreachable")
        }
        val offline = RefreshFailureCause.NetworkError(IOException("offline"))
        client.auth.sessionManager.saveSession(session())
        client.auth.setSessionStatus(SupabaseSessionStatus.RefreshFailure(offline))
        val metadata: BackupMetadataStore = mockk(relaxed = true)
        val deleteUserAccount = DeleteUserAccountUseCase(
            authRepository = DefaultAuthRepository(client),
            backupEraser = DefaultBackupEraser(client),
            backupMetadataStore = metadata,
            remoteWriteMutex = RemoteWriteMutex(),
            logger = mockk(relaxed = true),
        )

        assertFailsWith<DomainException.BackupsNotErased> { deleteUserAccount() }

        assertEquals(emptyList(), requests)
        verify(exactly = 0) { metadata.clear(any()) }
    }

    @OptIn(SupabaseExperimental::class)
    private suspend fun clientRequiringSession(
        handler: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData,
    ): SupabaseClient = createSupabaseClient(
        supabaseUrl = "https://project.supabase.co",
        supabaseKey = "test-anon-key",
    ) {
        httpEngine = MockEngine { request -> handler(request) }
        install(Auth) { minimalConfig() }
        install(Postgrest) { requireValidSession = true }
        install(Storage) {
            requireValidSession = true
            resumable { cache = MemoryResumableCache() }
        }
    }.settled()

    private suspend fun clientWithSession(
        handler: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData,
    ): SupabaseClient = createSupabaseClient(
        supabaseUrl = "https://project.supabase.co",
        supabaseKey = "test-anon-key",
    ) {
        httpEngine = MockEngine { request -> handler(request) }
        install(Auth) { minimalConfig() }
        install(Postgrest)
    }.settled().also { client ->
        client.auth.importSession(session(), autoRefresh = false)
    }

    private suspend fun clientWithHangingRevoke(onRevokeStarted: () -> Unit): SupabaseClient = createSupabaseClient(
        supabaseUrl = "https://project.supabase.co",
        supabaseKey = "test-anon-key",
    ) {
        requestTimeout = DISABLED_REQUEST_TIMEOUT
        httpEngine = MockEngine { request ->
            if (request.url.encodedPath != LOGOUT_PATH) return@MockEngine respondOk()
            onRevokeStarted()
            awaitCancellation()
        }
        install(Auth) { minimalConfig() }
        install(Postgrest)
    }.settled().also { client ->
        client.auth.importSession(session(), autoRefresh = false)
    }

    private fun session(): UserSession = UserSession(
        accessToken = "access-token",
        refreshToken = "refresh-token",
        expiresIn = 3600L,
        tokenType = "bearer",
        user = UserInfo(id = "user-1", aud = "authenticated", email = "user@example.com"),
    )

    private companion object {

        const val RPC_PATH = "/rest/v1/rpc/delete_account"
        const val LOGOUT_PATH = "/auth/v1/logout"
        const val RPC_FAILURE_BODY = """{"code":"XX000","message":"delete_account failed"}"""
    }
}
