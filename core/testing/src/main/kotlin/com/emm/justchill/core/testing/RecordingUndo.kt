package com.emm.justchill.core.testing

import com.emm.justchill.core.domain.shared.Undo
import com.emm.justchill.core.domain.shared.error.DomainException

class RecordingUndo : Undo {

    var refusal: DomainException? = null

    var runs: Int = 0
        private set

    override suspend fun invoke() {
        refusal?.let { throw it }
        runs++
    }
}
