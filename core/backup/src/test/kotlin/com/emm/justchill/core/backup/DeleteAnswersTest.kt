package com.emm.justchill.core.backup

import com.emm.justchill.core.domain.shared.backup.DeleteAnswer
import com.emm.justchill.core.domain.shared.error.DomainException
import io.github.jan.supabase.auth.exception.SessionRequiredException
import io.github.jan.supabase.auth.exception.TokenExpiredException
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.RestException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.request.HttpRequestBuilder
import org.junit.Test
import java.io.IOException
import kotlin.test.assertEquals

class DeleteAnswersTest {

    @Test
    fun `a client error of the storage server is a refusal`() {
        listOf(400, 401, 403, 404, 409, 423, 429).forEach { status: Int ->
            assertEquals(DeleteAnswer.Refused, restException(status, "refused").toDeleteAnswer(), "HTTP $status")
        }
    }

    @Test
    fun `no server error proves that the copy is still there`() {
        (500..599).forEach { status: Int ->
            assertEquals(DeleteAnswer.NeverCame, restException(status, "failed").toDeleteAnswer(), "HTTP $status")
        }
    }

    @Test
    fun `a request that timed out on the server proves nothing`() {
        assertEquals(DeleteAnswer.NeverCame, restException(status = 408, error = "timeout").toDeleteAnswer())
    }

    @Test
    fun `a server error the storage server sends inside an HTTP 400 proves nothing`() {
        listOf(408, 500, 503, 504, 544).forEach { status: Int ->
            val hidden: RestException = restException(status = 400, error = "failed", statusInTheBody = status)

            assertEquals(DeleteAnswer.NeverCame, hidden.toDeleteAnswer(), "$status in the body")
        }
    }

    @Test
    fun `an error of the file store comes after the copy left the listing`() {
        val afterTheCommit: RestException =
            restException(status = 400, error = "AccessDenied", statusInTheBody = 403, code = "S3Error")

        assertEquals(DeleteAnswer.NeverCame, afterTheCommit.toDeleteAnswer())
    }

    @Test
    fun `a connection cut or a timeout is an answer that never came`() {
        val cut = HttpRequestException(message = "connection reset", request = HttpRequestBuilder())
        val timedOut = HttpRequestTimeoutException(url = "https://example.supabase.co", timeoutMillis = 120_000L)
        val cutInTheBody = IOException("unexpected end of stream")

        listOf(cut, timedOut, cutInTheBody).forEach { failure: Exception ->
            assertEquals(DeleteAnswer.NeverCame, failure.toDeleteAnswer(), "$failure")
        }
    }

    @Test
    fun `a request that never left deleted nothing`() {
        val noSession = SessionRequiredException(url = "https://example.supabase.co/storage/v1/object/backups")
        val expired = DomainException.NetworkUnavailable(TokenExpiredException())

        listOf(noSession, expired).forEach { failure: Exception ->
            assertEquals(DeleteAnswer.Refused, failure.toDeleteAnswer(), "$failure")
        }
    }
}
