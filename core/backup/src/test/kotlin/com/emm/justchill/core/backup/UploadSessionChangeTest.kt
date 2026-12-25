package com.emm.justchill.core.backup

import com.emm.justchill.core.domain.shared.error.DomainException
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
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// The session changes after the uploader checked the owner and before the payload leaves.
class UploadSessionChangeTest {

    private val uploads: MutableList<HttpRequestData> = mutableListOf()

    @Test
    fun `a sign-out between the owner check and the upload sends nothing`() = runTest {
        val client: SupabaseClient = signedInClient()
        val uploader = DefaultBackupUploader(client.storeThatThen { auth.clearSession() })

        assertFailsWith<DomainException.Unauthorized> { uploader.upload(OWNER_ID, FILE_NAME, PAYLOAD) }

        assertEquals(emptyList(), uploads.toList())
    }

    @Test
    fun `an account switch between the owner check and the upload never reaches the other account's folder`() =
        runTest {
            val client: SupabaseClient = signedInClient()
            val uploader = DefaultBackupUploader(
                client.storeThatThen { auth.importSession(sessionOf(OTHER_ID), autoRefresh = false) },
            )

            assertFailsWith<DomainException> { uploader.upload(OWNER_ID, FILE_NAME, PAYLOAD) }

            assertEquals(
                listOf("/storage/v1/object/backups/$OWNER_ID/$FILE_NAME"),
                uploads.map { it.url.encodedPath },
            )
        }

    private fun SupabaseClient.storeThatThen(change: suspend SupabaseClient.() -> Unit): BackupObjectStore {
        val store = SupabaseBackupObjectStore(this)
        return object : BackupObjectStore by store {
            override suspend fun ownedPrefix(): String = store.ownedPrefix().also { change() }
        }
    }

    // InjectDispatcher: Auth.init() runs on the client's own dispatcher, so the wait needs a real one.
    @Suppress("InjectDispatcher")
    private suspend fun signedInClient(): SupabaseClient {
        val client: SupabaseClient = client()
        withContext(Dispatchers.Default) { client.auth.awaitInitialization() }
        client.auth.importSession(sessionOf(OWNER_ID), autoRefresh = false)
        return client
    }

    // Answers as the bucket's row-level security does: a folder belongs to the account in the token.
    @OptIn(SupabaseExperimental::class)
    private fun client(): SupabaseClient = createSupabaseClient(
        supabaseUrl = "https://project.supabase.co",
        supabaseKey = "test-anon-key",
    ) {
        httpEngine = MockEngine { request ->
            uploads += request
            val owner: String = request.headers[HttpHeaders.Authorization].orEmpty().removePrefix("Bearer token-of-")
            val isOwner: Boolean = request.url.encodedPath.contains("/$owner/")
            respond(
                content = if (isOwner) UPLOADED else REFUSED,
                status = if (isOwner) HttpStatusCode.OK else HttpStatusCode.Forbidden,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }
        install(Auth) { minimalConfig() }
        install(Storage) {
            requireValidSession = true
            resumable { cache = MemoryResumableCache() }
        }
    }

    private fun sessionOf(userId: String): UserSession = UserSession(
        accessToken = "token-of-$userId",
        refreshToken = "refresh-token",
        expiresIn = 3600L,
        tokenType = "bearer",
        user = UserInfo(id = userId, aud = "authenticated"),
    )

    private companion object {

        const val OWNER_ID = "5f1a2b3c-0000-4000-8000-000000000001"
        const val OTHER_ID = "5f1a2b3c-0000-4000-8000-000000000002"
        const val FILE_NAME = "backup-v4-2026-08-14T03-00-00Z.json"
        const val UPLOADED = """{"Id":"object-id","Key":"backups/object"}"""
        const val REFUSED =
            """{"statusCode":"403","error":"Unauthorized","message":"new row violates row-level security policy"}"""
        const val PAYLOAD =
            """{"schemaVersion":4,"exportedAt":1755000000000,"appVersion":"v2.4.0","accounts":[],"categories":[],""" +
                """"transactions":[],"recurringMovements":[],"loans":[],"loanPayments":[]}"""
    }
}
