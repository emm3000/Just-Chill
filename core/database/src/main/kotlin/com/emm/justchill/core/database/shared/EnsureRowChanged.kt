package com.emm.justchill.core.database.shared

import com.emm.justchill.core.domain.shared.error.DomainException

internal fun ensureRowChanged(changedRows: Long, entity: String) {
    if (changedRows == 0L) throw DomainException.NotFound(entity)
}
