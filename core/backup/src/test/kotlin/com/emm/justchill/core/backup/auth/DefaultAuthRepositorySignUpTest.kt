package com.emm.justchill.core.backup.auth

import com.emm.justchill.core.domain.auth.AuthUser
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.minimalConfig
import io.github.jan.supabase.createSupabaseClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DefaultAuthRepositorySignUpTest {

    @Test
    fun `signUp answers nobody while no session is live, even when the server returns the new user`() = runTest {
        val client: SupabaseClient = clientAnswering(UNCONFIRMED_USER)

        assertNull(DefaultAuthRepository(client, SessionBoundWork()).signUp(EMAIL, PASSWORD))
    }

    @Test
    fun `signUp answers the user of the session it opened`() = runTest {
        val client: SupabaseClient = clientAnswering(SESSION)

        assertEquals(
            AuthUser(userId = "user-1", email = EMAIL),
            DefaultAuthRepository(client, SessionBoundWork()).signUp(EMAIL, PASSWORD),
        )
    }

    private suspend fun clientAnswering(body: String): SupabaseClient = createSupabaseClient(
        supabaseUrl = "https://project.supabase.co",
        supabaseKey = "test-anon-key",
    ) {
        httpEngine = MockEngine { respond(body, headers = headersOf(HttpHeaders.ContentType, "application/json")) }
        install(Auth) { minimalConfig() }
    }.settled()

    private companion object {

        const val EMAIL: String = "user@example.com"
        const val PASSWORD: String = "long-enough"
        const val UNCONFIRMED_USER: String = """{"id":"user-1","aud":"authenticated","email":"$EMAIL"}"""
        const val SESSION: String =
            """{"access_token":"access-token","refresh_token":"refresh-token","expires_in":3600,""" +
                """"token_type":"bearer","user":$UNCONFIRMED_USER}"""
    }
}
