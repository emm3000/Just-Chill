package com.emm.justchill.core.backup.auth

import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

class SessionEnds {

    private val lock = Any()
    private val running: MutableSet<Job> = mutableSetOf()
    private var underWay: Int = 0
    private var started: Int = 0

    val endsSoFar: Int
        get() = synchronized(lock) { started }

    suspend fun runUnlessEndedSince(endsBefore: Int, work: suspend () -> Unit): Unit = coroutineScope {
        val job: Job = launch(start = CoroutineStart.LAZY) { work() }
        if (isRegistered(job, endsBefore)) job.join() else job.cancel()
        synchronized(lock) { running -= job }
    }

    internal suspend fun <T> cancelWorkDuring(end: suspend () -> T): T {
        val cut: List<Job> = synchronized(lock) {
            started++
            underWay++
            running.toList()
        }
        cut.forEach { it.cancel() }
        return try {
            end()
        } finally {
            synchronized(lock) { underWay-- }
        }
    }

    private fun isRegistered(job: Job, endsBefore: Int): Boolean =
        synchronized(lock) { underWay == 0 && started == endsBefore && running.add(job) }
}
