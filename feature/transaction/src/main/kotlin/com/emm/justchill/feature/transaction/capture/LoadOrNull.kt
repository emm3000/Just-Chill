package com.emm.justchill.feature.transaction.capture

import com.emm.justchill.core.domain.shared.error.DomainException

internal suspend fun <T> loadOrNull(block: suspend () -> T): T? = try {
    block()
} catch (_: DomainException.DatabaseReadError) {
    null
}
