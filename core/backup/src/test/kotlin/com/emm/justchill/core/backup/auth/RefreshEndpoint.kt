package com.emm.justchill.core.backup.auth

import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

internal typealias RefreshAnswer = suspend MockRequestHandleScope.(attempt: Int) -> HttpResponseData

internal class RefreshEndpoint {

    val attempts: MutableStateFlow<Int> = MutableStateFlow(0)

    suspend fun reply(scope: MockRequestHandleScope, answer: RefreshAnswer): HttpResponseData {
        attempts.update { it + 1 }
        return scope.answer(attempts.value)
    }
}

internal fun HttpRequestData.isRefresh(): Boolean = url.parameters["grant_type"] == "refresh_token"
