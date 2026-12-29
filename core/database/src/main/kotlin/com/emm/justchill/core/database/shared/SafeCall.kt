package com.emm.justchill.core.database.shared

import com.emm.justchill.core.domain.shared.error.DomainException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlin.coroutines.cancellation.CancellationException

suspend fun <T> safeDbRead(block: suspend () -> T): T = safely(DomainException::DatabaseReadError, block)

suspend fun <T> safeDbWrite(block: suspend () -> T): T = safely(DomainException::DatabaseError, block)

fun <T> Flow<T>.catchAsDomainException(): Flow<T> = catch { e ->
    when {
        e is CancellationException -> throw e
        e is DomainException -> throw e
        e.isSqliteException() -> throw DomainException.DatabaseReadError(e, e.isSqliteDefect())
        else -> throw DomainException.Unknown(e)
    }
}

@Suppress("TooGenericExceptionCaught")
private suspend fun <T> safely(sqliteFailure: (Throwable, Boolean) -> DomainException, block: suspend () -> T): T =
    try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: DomainException) {
        throw e
    } catch (e: Exception) {
        if (e.isSqliteException()) throw sqliteFailure(e, e.isSqliteDefect())
        throw DomainException.Unknown(e)
    }
