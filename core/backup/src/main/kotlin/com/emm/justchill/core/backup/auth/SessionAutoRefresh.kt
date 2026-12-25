package com.emm.justchill.core.backup.auth

import com.emm.justchill.core.backup.shared.ioDispatcher
import io.github.jan.supabase.annotations.SupabaseInternal
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.status.SessionSource
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.auth.user.UserSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import kotlin.time.Clock
import kotlin.time.Instant

@OptIn(SupabaseInternal::class)
class SessionAutoRefresh(private val auth: Auth, private val clock: Clock) {

    init {
        require(!auth.config.autoLoadFromStorage && !auth.config.autoSetupPlatform) {
            "supabase-kt still loads the session or follows the app lifecycle, so two owners would move the session"
        }
    }

    suspend fun follow(isInForeground: Flow<Boolean>) {
        loadSession()
        auth.awaitInitialization()
        isInForeground.collect { inForeground ->
            if (inForeground) resume() else auth.stopAutoRefreshForCurrentSession()
        }
    }

    private suspend fun resume() {
        val isExpired: Boolean = hasExpiredSession()
        if (auth.isAutoRefreshRunning && !isExpired) return
        if (isExpired || auth.sessionStatus.value is SessionStatus.RefreshFailure) {
            auth.setSessionStatus(SessionStatus.Initializing)
        }
        loadSession()
    }

    private suspend fun loadSession() {
        signInWhileTheTokenIsLive()
        val isSessionStored: Boolean = withContext(ioDispatcher) { auth.loadFromStorage() }
        if (!isSessionStored && auth.sessionStatus.value is SessionStatus.Initializing) {
            auth.setSessionStatus(SessionStatus.NotAuthenticated())
        }
    }

    private suspend fun signInWhileTheTokenIsLive() {
        if (auth.sessionStatus.value !is SessionStatus.Initializing) return
        val stored: UserSession = withContext(ioDispatcher) { auth.sessionManager.storedSessionOrNull() } ?: return
        if (stored.expiresAt > clock.now() && auth.sessionStatus.value is SessionStatus.Initializing) {
            auth.setSessionStatus(SessionStatus.Authenticated(stored, SessionSource.Storage))
        }
    }

    private fun hasExpiredSession(): Boolean {
        val expiresAt: Instant = auth.currentSessionOrNull()?.expiresAt ?: return false
        return expiresAt <= clock.now()
    }
}
