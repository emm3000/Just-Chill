package com.emm.justchill.core.backup.drive

import android.app.PendingIntent
import com.emm.justchill.core.domain.shared.error.DomainException
import com.google.android.gms.auth.api.identity.AuthorizationClient
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.Status
import com.google.android.gms.tasks.Tasks
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertSame

class DrivePermissionTest {

    private val google: AuthorizationClient = mockk()
    private val permission = DrivePermission(google)

    @Test
    fun `it asks for the hidden folder of the app and nothing else`() = runTest {
        googleAnswers(token = "token")

        permission.ask()

        verify { google.authorize(match { request -> request.scopes() == listOf(HIDDEN_FOLDER) }) }
    }

    @Test
    fun `a permission already given answers with the token`() = runTest {
        googleAnswers(token = "token")

        assertEquals("token", assertIs<DriveAccess.Granted>(permission.ask()).token)
    }

    @Test
    fun `a permission not given answers with the screen of Google`() = runTest {
        val screen: PendingIntent = mockk()
        googleAnswers(screen = screen)

        assertSame(screen, assertIs<DriveAccess.NeedsScreen>(permission.ask()).screen)
    }

    @Test
    fun `asking with no connection fails for lack of network`() = runTest {
        googleFails(CommonStatusCodes.NETWORK_ERROR)

        assertFailsWith<DomainException.NoNetwork> { permission.ask() }
    }

    @Test
    fun `a phone that cannot ask fails as unknown`() = runTest {
        googleFails(CommonStatusCodes.API_NOT_CONNECTED)

        assertFailsWith<DomainException.Unknown> { permission.ask() }
    }

    private fun googleAnswers(token: String? = null, screen: PendingIntent? = null) {
        every { google.authorize(any()) } returns
            Tasks.forResult(AuthorizationResult(null, token, null, emptyList(), null, screen, null))
    }

    private fun googleFails(code: Int) {
        every { google.authorize(any()) } returns Tasks.forException(ApiException(Status(code)))
    }

    private fun AuthorizationRequest.scopes(): List<String> = requestedScopes.map { scope -> scope.scopeUri }

    private companion object {
        const val HIDDEN_FOLDER: String = "https://www.googleapis.com/auth/drive.appdata"
    }
}
