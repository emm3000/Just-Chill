package com.emm.justchill.core.session

import com.emm.justchill.core.domain.shared.logging.DiagnosticsLogger

internal class RecordingDiagnosticsLogger : DiagnosticsLogger {

    val reports: MutableList<Report> = mutableListOf()

    override fun warn(message: String, throwable: Throwable?) {
        reports += Report(message, throwable)
    }

    class Report(val message: String, val cause: Throwable?)
}
