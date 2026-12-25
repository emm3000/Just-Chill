package com.emm.justchill.core.backup.auth

import io.github.jan.supabase.auth.SessionManager
import io.github.jan.supabase.auth.user.UserSession
import kotlinx.coroutines.CancellationException

@Suppress("TooGenericExceptionCaught", "SwallowedException")
internal suspend fun SessionManager.storedSessionOrNull(): UserSession? = try {
    loadSession()
} catch (e: CancellationException) {
    throw e
} catch (unreadableAsSupabaseTreatsIt: Exception) {
    null
}
