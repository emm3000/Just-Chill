package com.emm.justchill.feature.transaction.capture

import com.emm.justchill.core.domain.shared.logging.DiagnosticsLogger

internal class PadWarnings : DiagnosticsLogger {

    val causes: MutableList<Throwable?> = mutableListOf()

    override fun warn(message: String, throwable: Throwable?) {
        causes += throwable
    }
}
