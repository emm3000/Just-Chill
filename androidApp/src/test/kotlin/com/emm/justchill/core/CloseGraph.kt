package com.emm.justchill.core

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.annotations.SupabaseInternal
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.job
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.koin.core.Koin
import kotlin.coroutines.ContinuationInterceptor
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

private val AUTH_STARTUP_TIMEOUT: Duration = 5.seconds

@OptIn(SupabaseInternal::class)
internal fun Koin.closeGraph() {
    val authJob: Job = get<SupabaseClient>().auth.authScope.coroutineContext.job
    authJob.cancel()
    runBlocking {
        withTimeout(AUTH_STARTUP_TIMEOUT) {
            var pending: List<Job> = authJob.offMainChildren()
            while (pending.isNotEmpty()) {
                pending.joinAll()
                pending = authJob.offMainChildren()
            }
        }
    }
    close()
}

private fun Job.offMainChildren(): List<Job> = children
    .filter { (it as? CoroutineScope)?.coroutineContext?.get(ContinuationInterceptor) !== Dispatchers.Main }
    .toList()
