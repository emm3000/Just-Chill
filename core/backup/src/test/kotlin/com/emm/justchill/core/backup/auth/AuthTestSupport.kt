package com.emm.justchill.core.backup.auth

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.SupabaseClientBuilder
import io.github.jan.supabase.annotations.SupabaseInternal
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.MemoryCodeVerifierCache
import io.github.jan.supabase.auth.MemorySessionManager
import io.github.jan.supabase.auth.SessionManager
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.user.UserInfo
import io.github.jan.supabase.auth.user.UserSession
import io.github.jan.supabase.createSupabaseClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandler
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.headersOf
import kotlinx.coroutines.job
import kotlinx.coroutines.joinAll
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

internal suspend fun SupabaseClient.settled(): SupabaseClient = also { it.auth.awaitInitialization() }

@OptIn(SupabaseInternal::class)
internal suspend fun Auth.joinSessionJobs(): Unit = authScope.coroutineContext.job.children.toList().joinAll()

internal val DISABLED_REQUEST_TIMEOUT: Duration = Duration.INFINITE

internal val HANG_BOUND: Duration = 10.seconds

internal val LIBRARY_RETRY_DELAY: Duration = 10.seconds

internal val JSON_CONTENT: Headers = headersOf(HttpHeaders.ContentType, "application/json")

internal const val OLD_TOKEN: String = "access-token"
internal const val NEW_TOKEN: String = "new-access-token"
internal const val OWNER_ID: String = "user-1"
internal const val OTHER_ID: String = "user-2"

@OptIn(SupabaseInternal::class)
internal fun sessionClient(
    sessions: SessionManager = MemorySessionManager(),
    retryDelay: Duration = LIBRARY_RETRY_DELAY,
    installOthers: SupabaseClientBuilder.() -> Unit = {},
    answer: MockRequestHandler,
): SupabaseClient = createSupabaseClient(
    supabaseUrl = "https://project.supabase.co",
    supabaseKey = "test-anon-key",
) {
    httpEngine = MockEngine(answer)
    httpConfig { install(keepSessionOnRefusedRefresh(Clock.System)) }
    install(Auth) {
        sessionManager = sessions
        codeVerifierCache = MemoryCodeVerifierCache()
        this.retryDelay = retryDelay
        autoLoadFromStorage = false
        autoSetupPlatform = false
    }
    installOthers()
}

internal fun session(expiresAt: Instant, lifetime: Duration = 1.hours): UserSession = UserSession(
    accessToken = OLD_TOKEN,
    refreshToken = "refresh-token",
    expiresIn = lifetime.inWholeSeconds,
    tokenType = "bearer",
    user = UserInfo(id = OWNER_ID, aud = "authenticated", email = "user@example.com"),
    expiresAt = expiresAt,
)

internal fun sessionJson(userId: String, accessToken: String = NEW_TOKEN): String =
    """{"access_token":"$accessToken","refresh_token":"next-refresh-token","expires_in":3600,""" +
        """"token_type":"bearer","user":{"id":"$userId","aud":"authenticated"}}"""
