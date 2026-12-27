package com.emm.justchill.core.backup.auth

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.annotations.SupabaseInternal
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.Job
import kotlinx.coroutines.job
import kotlinx.coroutines.joinAll

internal suspend fun <T> SupabaseClient.endSession(end: suspend () -> T): T {
    val refreshes: SessionRefreshes = sessionRefreshesOrNull() ?: return end()
    return runCatching {
        refreshes.sessionBoundWork.cancelDuring {
            refreshes.holdToEndSession {
                auth.endSessionWrites(refreshes.follower)
                end().also { auth.endSessionWrites(refreshes.follower) }
            }
        }
    }.onFailure { refreshes.request() }.getOrThrow()
}

@OptIn(SupabaseInternal::class)
private suspend fun Auth.endSessionWrites(follower: Job?) {
    do {
        stopAutoRefreshForCurrentSession()
        val writers: List<Job> = authScope.coroutineContext.job.children.filter { it != follower }.toList()
        writers.forEach { it.cancel() }
        writers.joinAll()
    } while (writers.isNotEmpty())
}
