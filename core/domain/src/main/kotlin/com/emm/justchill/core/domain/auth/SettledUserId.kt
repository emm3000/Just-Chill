package com.emm.justchill.core.domain.auth

import com.emm.justchill.core.domain.shared.error.DomainException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeout
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

private val SESSION_RESOLVE_TIMEOUT: Duration = 10.seconds

internal suspend fun AuthRepository.settledUserId(): String {
    val status: SessionStatus = try {
        withTimeout(SESSION_RESOLVE_TIMEOUT) {
            sessionStatus.first { it !is SessionStatus.Initializing }
        }
    } catch (e: TimeoutCancellationException) {
        throw DomainException.NetworkUnavailable(e)
    }
    return (status as? SessionStatus.Authenticated)?.user?.userId
        ?: throw DomainException.Unauthorized("No authenticated session")
}
