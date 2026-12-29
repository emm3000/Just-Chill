package com.emm.justchill.core.presentation.mvi

import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.logging.DiagnosticsLogger

private const val DEFECT_CAUGHT: String = "a ViewModel caught a defect"

object DefectReports {

    @Volatile
    private var logger: DiagnosticsLogger? = null

    fun sendTo(logger: DiagnosticsLogger?) {
        this.logger = logger
    }

    @Suppress("TooGenericExceptionCaught", "SwallowedException")
    internal fun report(defect: DomainException) {
        try {
            logger?.warn(DEFECT_CAUGHT, defect)
        } catch (_: Exception) {
            return
        }
    }
}
