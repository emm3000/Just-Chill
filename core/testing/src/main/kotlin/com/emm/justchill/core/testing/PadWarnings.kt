package com.emm.justchill.core.testing

import com.emm.justchill.core.domain.shared.logging.DiagnosticsLogger

class PadWarnings : DiagnosticsLogger {

    val causes: MutableList<Throwable?> = mutableListOf()

    override fun warn(message: String, throwable: Throwable?) {
        causes += throwable
    }
}
