package com.emm.justchill.core.backup

import io.github.jan.supabase.exceptions.RestException
import io.ktor.client.statement.HttpResponse
import io.ktor.http.HttpStatusCode
import io.mockk.every
import io.mockk.mockk

internal fun restException(status: Int, error: String): RestException =
    object : RestException(error = error, description = null, response = responseWith(status)) {}

internal fun responseWith(status: Int): HttpResponse {
    val response = mockk<HttpResponse>(relaxed = true)
    every { response.status } returns HttpStatusCode(status, "test")
    return response
}
