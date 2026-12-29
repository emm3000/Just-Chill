package com.emm.justchill.core.di

import com.emm.justchill.core.SupabaseConfig
import com.russhwolf.settings.SettingsInitializer
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.annotations.SupabaseInternal
import io.github.jan.supabase.auth.MemorySessionManager
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.auth.user.UserInfo
import io.github.jan.supabase.auth.user.UserSession
import io.github.jan.supabase.storage.storage
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.headersOf
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.shadows.ShadowLog
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours

@OptIn(SupabaseInternal::class)
@RunWith(RobolectricTestRunner::class)
class SupabaseClientLogsNothingTest {

    private val client: SupabaseClient by lazy {
        provideSupabaseClient(
            config = SupabaseConfig(url = "https://project.supabase.co", anonKey = "test-anon-key"),
            sessions = MemorySessionManager(),
            clock = Clock.System,
            engine = MockEngine { request ->
                val isRefresh: Boolean = request.url.parameters["grant_type"] == "refresh_token"
                respond(
                    content = if (isRefresh) REFRESHED_SESSION else "[]",
                    headers = headersOf(HttpHeaders.ContentType, "application/json"),
                )
            },
        )
    }

    @Before
    fun setUp() {
        SettingsInitializer().create(RuntimeEnvironment.getApplication())
    }

    @After
    fun stopRefreshing(): Unit = client.auth.authScope.cancel()

    @Test
    fun `a request that finds the session expired logs nothing`(): Unit = runBlocking {
        client.auth.awaitInitialization()
        client.auth.setSessionStatus(SessionStatus.Authenticated(expiredSession()))
        ShadowLog.reset()

        client.storage.from("backups").list()

        assertEquals("refreshed-access-token", client.auth.currentAccessTokenOrNull())
        assertEquals(emptyList(), ShadowLog.getLogs().map { it.msg })
    }

    private fun expiredSession(): UserSession = UserSession(
        accessToken = "access-token",
        refreshToken = "refresh-token",
        expiresIn = 3600L,
        tokenType = "bearer",
        user = UserInfo(id = "user-1", aud = "authenticated", email = "user@example.com"),
        expiresAt = Clock.System.now() - 1.hours,
    )
}

private const val REFRESHED_SESSION: String =
    """{"access_token":"refreshed-access-token","refresh_token":"next-refresh-token","expires_in":3600,""" +
        """"token_type":"bearer","user":{"id":"user-1","aud":"authenticated"}}"""
