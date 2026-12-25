package com.emm.justchill.core.backup.auth

import com.emm.justchill.core.domain.auth.AuthUser
import com.emm.justchill.core.domain.auth.SessionStatus
import io.github.jan.supabase.auth.status.RefreshFailureCause
import io.github.jan.supabase.auth.user.UserInfo
import io.github.jan.supabase.auth.user.UserSession
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.io.IOException
import kotlin.test.assertEquals
import kotlin.test.assertIs
import io.github.jan.supabase.auth.status.SessionStatus as SupabaseSessionStatus

class SessionStatusMapperTest {

    private val nothingStored: suspend () -> UserSession? = { null }

    private val refreshFailure: SupabaseSessionStatus =
        SupabaseSessionStatus.RefreshFailure(RefreshFailureCause.NetworkError(IOException("offline")))

    @Test
    fun `Initializing maps to domain Initializing`() = runTest {
        val result: SessionStatus = SupabaseSessionStatus.Initializing.toDomain(nothingStored)
        assertIs<SessionStatus.Initializing>(result)
    }

    @Test
    fun `NotAuthenticated maps to domain NotAuthenticated`() = runTest {
        val result: SessionStatus = SupabaseSessionStatus.NotAuthenticated(isSignOut = false).toDomain(nothingStored)
        assertIs<SessionStatus.NotAuthenticated>(result)
    }

    @Test
    fun `NotAuthenticated with isSignOut true maps to domain NotAuthenticated`() = runTest {
        val result: SessionStatus = SupabaseSessionStatus.NotAuthenticated(isSignOut = true).toDomain(nothingStored)
        assertIs<SessionStatus.NotAuthenticated>(result)
    }

    @Test
    fun `Authenticated with UserInfo maps to domain Authenticated with correct AuthUser`() = runTest {
        val userInfo: UserInfo = buildUserInfo(id = "uid-123", email = "test@example.com")
        val session: UserSession = buildSession(userInfo)
        val result: SessionStatus = SupabaseSessionStatus.Authenticated(session = session).toDomain(nothingStored)

        assertIs<SessionStatus.Authenticated>(result)
        assertEquals(AuthUser(userId = "uid-123", email = "test@example.com"), result.user)
    }

    @Test
    fun `Authenticated with null user maps to NotAuthenticated`() = runTest {
        val session: UserSession = buildSession(user = null)
        val result: SessionStatus = SupabaseSessionStatus.Authenticated(session = session).toDomain(nothingStored)
        assertIs<SessionStatus.NotAuthenticated>(result)
    }

    @Test
    fun `RefreshFailure maps to the account of the stored session`() = runTest {
        val storedSession: UserSession = buildSession(buildUserInfo(id = "uid-123", email = "test@example.com"))

        val result: SessionStatus = refreshFailure.toDomain { storedSession }

        assertEquals(SessionStatus.Authenticated(AuthUser(userId = "uid-123", email = "test@example.com")), result)
    }

    @Test
    fun `RefreshFailure with nothing stored maps to NotAuthenticated`() = runTest {
        val result: SessionStatus = refreshFailure.toDomain { null }

        assertEquals(SessionStatus.NotAuthenticated, result)
    }

    private fun buildUserInfo(id: String, email: String?): UserInfo {
        val info: UserInfo = mockk<UserInfo>()
        every { info.id } returns id
        every { info.email } returns email
        return info
    }

    private fun buildSession(user: UserInfo?): UserSession {
        val session: UserSession = mockk<UserSession>()
        every { session.user } returns user
        return session
    }
}
