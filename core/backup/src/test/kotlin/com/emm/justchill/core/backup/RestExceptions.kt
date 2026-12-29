package com.emm.justchill.core.backup

import io.github.jan.supabase.exceptions.RestException
import io.github.jan.supabase.storage.StorageRestException
import io.ktor.client.statement.HttpResponse
import io.ktor.http.HttpStatusCode
import io.mockk.every
import io.mockk.mockk

internal fun restException(
    status: Int,
    error: String,
    statusInTheBody: Int = status,
    code: String = error,
): RestException = StorageRestException(
    error = error,
    description = "",
    response = responseWith(status),
    statusCode = statusInTheBody,
    code = code,
)

internal fun responseWith(status: Int): HttpResponse {
    val response: HttpResponse = mockk<HttpResponse>(relaxed = true)
    every { response.status } returns HttpStatusCode(status, "test")
    return response
}
