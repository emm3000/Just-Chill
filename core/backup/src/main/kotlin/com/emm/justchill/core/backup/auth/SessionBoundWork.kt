package com.emm.justchill.core.backup.auth

import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

class SessionBoundWork {

    private val lock = Any()
    private val running: MutableSet<Job> = mutableSetOf()
    private var underWay: Int = 0
    private var current: Int = 0

    val sessionNumber: Int
        get() = synchronized(lock) { current }

    suspend fun runWithin(session: Int, work: suspend () -> Unit): Unit = coroutineScope {
        val job: Job = launch(start = CoroutineStart.LAZY) { work() }
        if (registerUnlessEnded(job, session)) job.join() else job.cancel()
        synchronized(lock) { running -= job }
    }

    internal suspend fun <T> cancelDuring(end: suspend () -> T): T {
        val cut: List<Job> = synchronized(lock) {
            current++
            underWay++
            running.toList()
        }
        cut.forEach { it.cancel() }
        return try {
            end()
        } finally {
            synchronized(lock) {
                current++
                underWay--
            }
        }
    }

    private fun registerUnlessEnded(job: Job, session: Int): Boolean =
        synchronized(lock) { underWay == 0 && current == session && running.add(job) }
}
