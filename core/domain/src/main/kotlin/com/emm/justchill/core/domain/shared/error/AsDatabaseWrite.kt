package com.emm.justchill.core.domain.shared.error

internal suspend fun <T> asDatabaseWrite(write: suspend () -> T): T = try {
    write()
} catch (e: DomainException.DatabaseReadError) {
    throw DomainException.DatabaseError(e, e.isDefect)
}
