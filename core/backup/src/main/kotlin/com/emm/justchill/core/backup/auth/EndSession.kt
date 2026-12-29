package com.emm.justchill.core.backup.auth

import com.emm.justchill.core.backup.shared.ioDispatcher
import com.emm.justchill.core.domain.shared.error.DomainException
import io.github.jan.supabase.annotations.SupabaseInternal
import io.github.jan.supabase.auth.Auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.job
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val SESSION_FORGOTTEN: String = "The session ended while the request was running"

internal suspend fun Auth.forgetSession(): Unit = withContext(NonCancellable) {
    clearSession()
    endWorkThatCanSaveASession()
    clearSession()
}

@OptIn(SupabaseInternal::class)
internal suspend fun <T> Auth.untilSessionIsForgotten(call: suspend () -> T): T = coroutineScope {
    val running: Deferred<T> = async(ioDispatcher, CoroutineStart.LAZY) { call() }
    authScope.launch(start = CoroutineStart.UNDISPATCHED) {
        try {
            running.join()
        } finally {
            withContext(NonCancellable) { running.cancelAndJoin() }
        }
    }
    try {
        running.await()
    } catch (e: CancellationException) {
        ensureActive()
        throw DomainException.Unauthorized(SESSION_FORGOTTEN, e)
    }
}

@OptIn(SupabaseInternal::class)
private suspend fun Auth.endWorkThatCanSaveASession() {
    do {
        val writers: List<Job> = authScope.coroutineContext.job.children.toList()
        writers.forEach { it.cancel() }
        writers.joinAll()
    } while (writers.isNotEmpty())
}
