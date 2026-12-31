package com.emm.justchill.core.backup

import android.app.PendingIntent
import com.emm.justchill.core.backup.drive.DrivePermission
import com.google.android.gms.auth.api.identity.AuthorizationClient
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.tasks.Tasks
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.assertNull
import kotlin.test.assertSame

@RunWith(RobolectricTestRunner::class)
class DrivePermissionAccessTest {

    private val google: AuthorizationClient = mockk()
    private val access = DrivePermissionAccess(DrivePermission(google))

    @Test
    fun `a permission already given needs no screen`() = runTest {
        googleAnswers(token = "token", screen = null)

        assertNull(access.screenIfPermissionIsMissing())
    }

    @Test
    fun `a permission that is missing brings the screen of Google`() = runTest {
        val screen: PendingIntent = mockk()
        googleAnswers(token = null, screen = screen)

        assertSame(screen, access.screenIfPermissionIsMissing())
    }

    private fun googleAnswers(token: String?, screen: PendingIntent?) {
        every { google.authorize(any()) } returns
            Tasks.forResult(AuthorizationResult(null, token, null, emptyList(), null, screen, null))
    }
}
