package com.emm.justchill.core.backup

import com.emm.justchill.core.domain.shared.backup.DeleteAnswer
import com.emm.justchill.core.domain.shared.error.DomainException
import io.github.jan.supabase.auth.exception.SessionRequiredException
import io.github.jan.supabase.auth.exception.TokenExpiredException
import io.github.jan.supabase.exceptions.HttpRequestException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.request.HttpRequestBuilder
import org.junit.Test
import java.io.IOException
import kotlin.test.assertEquals

class DeleteAnswersTest {

    @Test
    fun `an error the storage server answered with is a refusal`() {
        listOf(400, 401, 403, 404, 409, 429, 500).forEach { status: Int ->
            assertEquals(DeleteAnswer.Refused, restException(status, "refused").toDeleteAnswer(), "HTTP $status")
        }
    }

    @Test
    fun `an error of a gateway says that the storage server's answer never came`() {
        listOf(408, 502, 503, 504, 520, 521, 522, 523, 524).forEach { status: Int ->
            assertEquals(DeleteAnswer.NeverCame, restException(status, "gateway").toDeleteAnswer(), "HTTP $status")
        }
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
