package com.emm.justchill.core.backup.auth

import com.emm.justchill.core.backup.shared.ioDispatcher
import io.github.jan.supabase.annotations.SupabaseInternal
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.status.SessionSource
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.auth.user.UserSession
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.time.Clock
import kotlin.time.Instant

@OptIn(SupabaseInternal::class)
class SessionAutoRefresh(private val auth: Auth, private val clock: Clock) {

    private val refreshes: SessionRefreshes = requireNotNull(auth.supabaseClient.sessionRefreshesOrNull()) {
        "keepSessionOnRefusedRefresh is not installed, so nothing can hold back a refresh"
    }

    init {
        require(!auth.config.autoLoadFromStorage && !auth.config.autoSetupPlatform) {
            "supabase-kt still loads the session or follows the app lifecycle, so two owners would move the session"
        }
    }

    suspend fun follow(isInForeground: Flow<Boolean>) {
        refreshes.follower = currentCoroutineContext().job
        moveWith(isInForeground)
    }

    private suspend fun moveWith(isInForeground: Flow<Boolean>): Unit = coroutineScope {
        var refusedRequests: Job? = null
        isInForeground.onStart { emit(true) }.onEach(::moveAtOnce).conflate().collectLatest { inForeground ->
            refusedRequests?.cancel()
            if (inForeground) {
                refreshUnlessSent()
                refusedRequests = launch { refreshForRefusedRequests() }
            } else {
                refreshes.hold { showWithoutRefreshing(storedSession()) }
            }
        }
        refusedRequests?.cancel()
    }

    private fun moveAtOnce(inForeground: Boolean) {
        refreshes.isInFront = inForeground
        if (inForeground) showLoadingUntilRefreshed() else auth.stopAutoRefreshForCurrentSession()
    }

    private suspend fun refreshForRefusedRequests(): Unit = refreshes.requests.collect {
        if (hasExpiredSession() || !auth.isAutoRefreshRunning) refreshUnlessSent()
    }

    private suspend fun refreshUnlessSent(): Unit = refreshes.hold { lastTokenSent ->
        val isStoredTokenSent: Boolean = storedSession()?.refreshToken == lastTokenSent
        if (!isStoredTokenSent || !auth.isAutoRefreshRunning) loadUntilStoredSessionSettles()
    }

    private suspend fun loadUntilStoredSessionSettles() {
        do {
            val stored: UserSession? = storedSession()
            auth.stopAutoRefreshForCurrentSession()
            showLoadingUntilRefreshed()
            showWithoutRefreshing(stored)
            withContext(ioDispatcher) {
                auth.loadFromStorage()
                if (!refreshes.isInFront) auth.stopAutoRefreshForCurrentSession()
            }
        } while (storedSession() != stored)
    }

    private fun showLoadingUntilRefreshed() {
        val hasStoppedAfterFailing: Boolean =
            auth.sessionStatus.value is SessionStatus.RefreshFailure && !auth.isAutoRefreshRunning
        if (hasStoppedAfterFailing || hasExpiredSession()) auth.setSessionStatus(SessionStatus.Initializing)
    }

    private fun showWithoutRefreshing(stored: UserSession?) {
        if (auth.sessionStatus.value !is SessionStatus.Initializing) return
        if (stored == null) {
            auth.setSessionStatus(SessionStatus.NotAuthenticated())
        } else if (stored.expiresAt > clock.now()) {
            auth.setSessionStatus(SessionStatus.Authenticated(stored, SessionSource.Storage))
        }
    }

    private suspend fun storedSession(): UserSession? =
        withContext(ioDispatcher) { auth.sessionManager.storedSessionOrNull() }

    private fun hasExpiredSession(): Boolean {
        val expiresAt: Instant = auth.currentSessionOrNull()?.expiresAt ?: return false
        return expiresAt <= clock.now()
    }
}
