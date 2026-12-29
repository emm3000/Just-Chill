package com.emm.justchill.core.testing

import com.emm.justchill.core.domain.shared.error.DomainException
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

fun unfinishedRead(): Flow<Nothing> = flow { awaitCancellation() }

fun failedRead(): Flow<Nothing> = flow { throw unreadableDatabase() }

fun <T> readThatFailsAfter(first: T): Flow<T> {
    var isDelivered: Boolean = false
    return flow {
        if (!isDelivered) {
            isDelivered = true
            emit(first)
        }
        throw unreadableDatabase()
    }
}

private fun unreadableDatabase(): DomainException =
    DomainException.DatabaseReadError(IllegalStateException("disk I/O error"), isDefect = true)
