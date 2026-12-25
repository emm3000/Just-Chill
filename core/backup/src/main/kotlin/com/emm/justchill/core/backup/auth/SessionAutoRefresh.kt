package com.emm.justchill.core.backup.auth

import com.emm.justchill.core.backup.shared.ioDispatcher
import io.github.jan.supabase.annotations.SupabaseInternal
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import kotlin.time.Clock
import kotlin.time.Instant

// Stands in for supabase-kt's own lifecycle callbacks, which drop the session to Initializing when
// the app leaves the screen: the edge the backup starts on, and it needs that session (ADR 009).
@OptIn(SupabaseInternal::class)
class SessionAutoRefresh(private val auth: Auth, private val clock: Clock) {

    init {
        require(!auth.config.enableLifecycleCallbacks) {
            "supabase-kt's lifecycle callbacks are on, so the session would be dropped in the background"
        }
    }

    suspend fun follow(isInForeground: Flow<Boolean>) {
        auth.awaitInitialization()
        isInForeground.collect { inForeground ->
            if (inForeground) resume() else auth.stopAutoRefreshForCurrentSession()
        }
    }

    // A scheduled refresh does not prove a live token: its delay does not count the time the device slept.
    private suspend fun resume() {
        val isExpired: Boolean = hasExpiredSession()
        if (auth.isAutoRefreshRunning && !isExpired) return
        if (isExpired || auth.sessionStatus.value is SessionStatus.RefreshFailure) {
            auth.setSessionStatus(SessionStatus.Initializing)
        }
        val isSessionStored: Boolean = withContext(ioDispatcher) { auth.loadFromStorage() }
        if (!isSessionStored && auth.sessionStatus.value is SessionStatus.Initializing) {
            auth.setSessionStatus(SessionStatus.NotAuthenticated())
        }
    }

    private fun hasExpiredSession(): Boolean {
        val expiresAt: Instant = auth.currentSessionOrNull()?.expiresAt ?: return false
        return expiresAt <= clock.now()
    }
}
