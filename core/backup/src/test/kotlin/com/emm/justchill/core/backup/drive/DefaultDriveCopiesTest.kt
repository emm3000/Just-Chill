package com.emm.justchill.core.backup.drive

import android.app.PendingIntent
import com.emm.justchill.core.domain.shared.backup.DriveCopies
import com.emm.justchill.core.domain.shared.backup.DriveCopy
import com.emm.justchill.core.domain.shared.error.DomainException
import com.google.android.gms.auth.api.identity.AuthorizationClient
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.Tasks
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DefaultDriveCopiesTest {

    @get:Rule
    val drive = LocalDrive()

    private val google: AuthorizationClient = mockk {
        every { authorize(any()) } returnsMany listOf("first-token", "second-token").map(::accessWith)
        every { clearToken(any()) } returns Tasks.forResult(null)
    }
    private val copies: DriveCopies by lazy {
        DefaultDriveCopies(DriveRequests(DrivePermission(google), drive.address))
    }

    @Test
    fun `a copy is saved in the hidden folder of the app, whole and with its name`() = runTest {
        drive.answers("""{"id":"1"}""")

        copies.save(name = "phone-20261230T120000Z.json.gz", content = byteArrayOf(31, -117, 13, 10, 0))

        val request: DriveRequest = drive.requests.single()
        assertEquals("POST /upload/drive/v3/files?uploadType=multipart&fields=id", request.line)
        assertEquals("Bearer first-token", request.token)
        assertEquals("multipart/related; boundary=justchill-copy", request.contentType)
        assertEquals(
            listOf(
                "--justchill-copy",
                "Content-Type: application/json; charset=UTF-8",
                "",
                """{"name":"phone-20261230T120000Z.json.gz","parents":["appDataFolder"]}""",
                "--justchill-copy",
                "Content-Type: application/gzip",
                "",
                "\u001f\u008b\r\n\u0000",
                "--justchill-copy--",
                "",
            ).joinToString("\r\n"),
            request.body,
        )
    }

    @Test
    fun `the copies are listed from the hidden folder of the app`() = runTest {
        drive.answers("""{"kind":"drive#fileList","files":[{"id":"1","name":"a.json.gz"}]}""")

        assertEquals(listOf(DriveCopy(id = "1", name = "a.json.gz")), copies.all())
        assertEquals(
            "GET /drive/v3/files?spaces=appDataFolder&pageSize=1000&fields=nextPageToken,files(id,name)",
            drive.requests.single().line,
        )
    }

    @Test
    fun `a list longer than one page comes back whole`() = runTest {
        drive.answers("""{"nextPageToken":"two&=","files":[{"id":"1","name":"a"}]}""")
        drive.answers("""{"nextPageToken":"three","files":[]}""")
        drive.answers("""{"files":[{"id":"2","name":"b"}]}""")

        assertEquals(listOf(DriveCopy("1", "a"), DriveCopy("2", "b")), copies.all())
        assertEquals(
            listOf(null, "two%26%3D", "three"),
            drive.requests.map { request -> request.line.substringAfter("&pageToken=", "").ifEmpty { null } },
        )
    }

    @Test
    fun `a copy is read as it was saved`() = runTest {
        drive.answers("compressed ledger")

        assertEquals("compressed ledger", copies.read(DriveCopy("7", "a")).decodeToString())
        assertEquals("GET /drive/v3/files/7?alt=media", drive.requests.single().line)
    }

    @Test
    fun `only the chosen copy is deleted`() = runTest {
        drive.answers("", status = 204)

        copies.delete(DriveCopy("7", "a"))

        assertEquals("DELETE /drive/v3/files/7", drive.requests.single().line)
    }

    @Test
    fun `with no connection it fails for lack of network`() = runTest {
        drive.after()

        assertFailsWith<DomainException.NoNetwork> { copies.all() }
    }

    @Test
    fun `an account with no space left is full`() = runTest {
        drive.answers(refusal(reason = "storageQuotaExceeded"), status = 403)

        assertFailsWith<DomainException.DriveFull> { copies.save("a", byteArrayOf(1)) }
    }

    @Test
    fun `any other refusal is unknown`() = runTest {
        drive.answers(refusal(reason = "userRateLimitExceeded"), status = 403)

        assertFailsWith<DomainException.Unknown> { copies.all() }
    }

    @Test
    fun `a list that cannot be read is unknown`() = runTest {
        drive.answers("<html>")

        assertFailsWith<DomainException.Unknown> { copies.all() }
    }

    @Test
    fun `an expired token is forgotten and asked for once more`() = runTest {
        drive.answers(refusal(reason = "authError"), status = 401)
        drive.answers("compressed ledger")

        assertEquals("compressed ledger", copies.read(DriveCopy("7", "a")).decodeToString())
        assertEquals(listOf("Bearer first-token", "Bearer second-token"), drive.requests.map { it.token })
        verify(exactly = 1) { google.clearToken(match { request -> request.token == "first-token" }) }
    }

    @Test
    fun `a copy refused for an expired token is sent again whole`() = runTest {
        drive.answers(refusal(reason = "authError"), status = 401)
        drive.answers("""{"id":"1"}""")

        copies.save("a", "compressed ledger".toByteArray())

        val [refused: DriveRequest, accepted: DriveRequest] = drive.requests
        assertTrue("compressed ledger" in accepted.body)
        assertEquals(refused.body, accepted.body)
    }

    @Test
    fun `a new token that is refused too means that the access is lost`() = runTest {
        drive.answers(refusal(reason = "authError"), status = 401)
        drive.answers(refusal(reason = "authError"), status = 401)

        assertFailsWith<DomainException.DriveAccessLost> { copies.all() }
        assertEquals(2, drive.requests.size)
    }

    @Test
    fun `a permission that needs a screen means that the access is lost`() = runTest {
        every { google.authorize(any()) } returns
            Tasks.forResult(AuthorizationResult(null, null, null, emptyList(), null, mockk<PendingIntent>(), null))

        assertFailsWith<DomainException.DriveAccessLost> { copies.all() }
        assertEquals(0, drive.requests.size)
    }

    @Test
    fun `a failure never quotes the token nor the copy`() = runTest {
        drive.answers("""{"error":"first-token my ledger"}""", status = 500)

        val failure: Exception = assertFailsWith<DomainException> { copies.save("a", "my ledger".toByteArray()) }

        assertFalse(Regex("first-token|my ledger") in failure.stackTraceToString())
    }

    private fun accessWith(token: String): Task<AuthorizationResult> =
        Tasks.forResult(AuthorizationResult(null, token, null, emptyList(), null, null, null))

    private fun refusal(reason: String): String = """{"error":{"errors":[{"reason":"$reason"}]}}"""
}
