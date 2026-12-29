package com.emm.justchill.core.backup.auth

import com.emm.justchill.core.backup.SupabaseBackupObjectStore
import com.emm.justchill.core.domain.auth.SignOutResult
import com.emm.justchill.core.domain.shared.error.DomainException
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.annotations.SupabaseExperimental
import io.github.jan.supabase.annotations.SupabaseInternal
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.storage.Storage
import io.github.jan.supabase.storage.resumable.MemoryResumableCache
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.io.IOException
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours

@OptIn(SupabaseInternal::class, SupabaseExperimental::class)
class ExpiredTokenTest {

    private val bearersSent: MutableList<String?> = CopyOnWriteArrayList()

    @Volatile
    private var isReachable: Boolean = false

    private val client: SupabaseClient = sessionClient(
        installOthers = {
            install(Postgrest) { requireValidSession = true }
            install(Storage) {
                requireValidSession = true
                resumable { cache = MemoryResumableCache() }
            }
        },
    ) { request ->
        if (!isReachable) throw IOException("network is unreachable")
        if (!request.isRefresh()) bearersSent += request.headers[HttpHeaders.Authorization]
        respond(if (request.isRefresh()) sessionJson(OWNER_ID) else "[]", headers = JSON_CONTENT)
    }

    @Before
    fun expireTheTokenOfAnOpenApp(): Unit = runBlocking {
        client.settled()
        client.auth.setSessionStatus(SessionStatus.Authenticated(session(expiresAt = Clock.System.now() - 1.hours)))
    }

    @After
    fun stopRetrying(): Unit = client.auth.authScope.cancel()

    @Test
    fun `a storage call refreshes the token first and goes out with the new one`() = runTest {
        isReachable = true

        listSnapshots()

        assertEquals(listOf<String?>("Bearer $NEW_TOKEN"), bearersSent)
    }

    @Test
    fun `a storage call that cannot refresh the token is a network failure, not a request to sign in`() = runTest {
        assertFailsWith<DomainException.NetworkUnavailable> { listSnapshots() }
    }

    @Test
    fun `deleting the account with no network is a network failure, not a request to sign in`() = runTest {
        assertFailsWith<DomainException.NetworkUnavailable> {
            DefaultAuthRepository(client, SessionBoundWork()).deleteAccount()
        }
    }

    @Test
    fun `signing out with no network does not claim the server revoked the session`() = runTest {
        assertEquals(SignOutResult.LocalOnly, DefaultAuthRepository(client, SessionBoundWork()).signOut())
    }

    private suspend fun listSnapshots() {
        SupabaseBackupObjectStore(client).list(prefix = "$OWNER_ID/", limit = 10, offset = 0)
    }
}
