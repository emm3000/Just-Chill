package com.emm.justchill.core.backup.auth

import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

internal typealias RefreshAnswer = suspend MockRequestHandleScope.(attempt: Int) -> HttpResponseData

internal class RefreshEndpoint {

    val attempts: MutableStateFlow<Int> = MutableStateFlow(0)
    val inFlight: MutableStateFlow<Int> = MutableStateFlow(0)
    val mostInFlight: MutableStateFlow<Int> = MutableStateFlow(0)

    suspend fun reply(scope: MockRequestHandleScope, answer: RefreshAnswer): HttpResponseData {
        inFlight.update { it + 1 }
        mostInFlight.update { maxOf(it, inFlight.value) }
        attempts.update { it + 1 }
        return try {
            scope.answer(attempts.value)
        } finally {
            inFlight.update { it - 1 }
        }
    }
}

internal fun HttpRequestData.isRefresh(): Boolean = url.parameters["grant_type"] == "refresh_token"
