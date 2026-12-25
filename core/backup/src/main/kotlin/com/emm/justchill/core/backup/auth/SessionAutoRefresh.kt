package com.emm.justchill.core.backup.auth

import com.emm.justchill.core.backup.shared.ioDispatcher
import io.github.jan.supabase.annotations.SupabaseInternal
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import kotlin.time.Clock
import kotlin.time.Instant

// Stands in for supabase-kt's own startup. Its lifecycle callbacks drop the session when the app leaves
// the screen, the edge the backup starts on (ADR 009), and its first load can end long after startup by
// marking a session that is being refreshed as signed out.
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

    // A scheduled refresh does not prove a live token: its delay does not count the time the device slept.
    private suspend fun resume() {
        val isExpired: Boolean = hasExpiredSession()
        if (auth.isAutoRefreshRunning && !isExpired) return
        if (isExpired || auth.sessionStatus.value is SessionStatus.RefreshFailure) {
            auth.setSessionStatus(SessionStatus.Initializing)
        }
        loadSession()
    }

    private suspend fun loadSession() {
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
