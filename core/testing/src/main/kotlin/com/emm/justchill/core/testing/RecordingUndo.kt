package com.emm.justchill.core.testing

import com.emm.justchill.core.domain.shared.Undo
import com.emm.justchill.core.domain.shared.error.DomainException

class RecordingUndo(private val entity: String) : Undo {

    var refusal: DomainException? = null

    var hasRun: Boolean = false
        private set

    override suspend fun invoke() {
        refusal?.let { throw it }
        if (hasRun) throw DomainException.UndoRefused(entity)
        hasRun = true
    }
}
