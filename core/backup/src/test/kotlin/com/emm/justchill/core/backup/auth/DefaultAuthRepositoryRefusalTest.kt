package com.emm.justchill.core.backup.auth

import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.minimalConfig
import io.github.jan.supabase.createSupabaseClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class DefaultAuthRepositoryRefusalTest {

    @Test
    fun `an address not confirmed yet has its own failure`() = runTest {
        assertEquals(
            ValidationCode.EmailNotConfirmed,
            signInRefusedBy(400, "email_not_confirmed", "Email not confirmed"),
        )
    }

    @Test
    fun `a pair the server does not know is a mismatch`() = runTest {
        assertEquals(
            ValidationCode.CredentialsMismatch,
            signInRefusedBy(400, "invalid_credentials", "Invalid login credentials"),
        )
    }

    @Test
    fun `a banned account answers like a pair that does not match`() = runTest {
        assertEquals(ValidationCode.CredentialsMismatch, signInRefusedBy(400, "user_banned", "User is banned"))
    }

    @Test
    fun `too many requests are not a wrong password`() = runTest {
        assertEquals(
            ValidationCode.TooManyAttempts,
            signInRefusedBy(429, "over_request_rate_limit", "Request rate limit reached"),
        )
    }

    @Test
    fun `the code decides whatever the message says`() = runTest {
        assertEquals(
            ValidationCode.EmailNotConfirmed,
            signInRefusedBy(400, "email_not_confirmed", "Invalid login credentials"),
        )
    }

    @Test
    fun `a refusal with no mapping is only a rejection`() = runTest {
        listOf(
            refusal(422, "email_provider_disabled", "Email logins are disabled"),
            refusal(500, "unexpected_failure", "Unexpected failure"),
            refusal(400, "a_code_from_a_newer_server", "Something new"),
        ).forEach { answer: Refusal ->
            val rejected: DomainException.RemoteRejected = assertFailsWith<DomainException.RemoteRejected> {
                repositoryAnswering(answer).signIn(EMAIL, PASSWORD)
            }
            assertEquals(answer.status, rejected.statusCode)
        }
    }

    @Test
    fun `a Google token refused with no error code is only a rejection`() = runTest {
        val badToken = Refusal(400, """{"error":"invalid request","error_description":"Bad ID token"}""")

        val rejected: DomainException.RemoteRejected = assertFailsWith<DomainException.RemoteRejected> {
            repositoryAnswering(badToken).signInWithGoogle(idToken = "id-token", rawNonce = "nonce")
        }

        assertEquals(400, rejected.statusCode)
    }

    @Test
    fun `an address that has an account is refused like any other sign-up`() = runTest {
        listOf("user_already_exists", "email_exists").forEach { code: String ->
            assertFailsWith<DomainException.RemoteRejected> {
                repositoryAnswering(refusal(422, code, "User already registered")).signUp(EMAIL, PASSWORD)
            }
        }
    }

    @Test
    fun `a confirmation email asked for too soon is only a rejection`() = runTest {
        val tooSoon: Refusal = refusal(
            429,
            "over_email_send_rate_limit",
            "For security purposes, you can only request this after 42 seconds.",
        )

        assertFailsWith<DomainException.RemoteRejected> {
            repositoryAnswering(tooSoon).resendConfirmationEmail(EMAIL)
        }
    }

    private suspend fun signInRefusedBy(status: Int, code: String, message: String): ValidationCode =
        assertFailsWith<DomainException.ValidationError> {
            repositoryAnswering(refusal(status, code, message)).signIn(EMAIL, PASSWORD)
        }.code

    private suspend fun repositoryAnswering(refusal: Refusal): DefaultAuthRepository {
        val client: SupabaseClient = createSupabaseClient(
            supabaseUrl = "https://project.supabase.co",
            supabaseKey = "test-anon-key",
        ) {
            httpEngine = MockEngine {
                respond(refusal.body, HttpStatusCode.fromValue(refusal.status), JSON_CONTENT)
            }
            install(Auth) { minimalConfig() }
        }
        return DefaultAuthRepository(client.settled(), SessionBoundWork())
    }

    private fun refusal(status: Int, code: String, message: String): Refusal =
        Refusal(status, """{"code":$status,"error_code":"$code","msg":"$message"}""")

    private class Refusal(val status: Int, val body: String)

    private companion object {
        const val EMAIL: String = "user@example.com"
        const val PASSWORD: String = "long-enough"
    }
}
