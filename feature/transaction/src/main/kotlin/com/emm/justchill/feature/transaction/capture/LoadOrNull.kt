package com.emm.justchill.feature.transaction.capture

import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.logging.DiagnosticsLogger

internal suspend fun <T> loadOrNull(logger: DiagnosticsLogger, warning: String, block: suspend () -> T): T? = try {
    block()
} catch (e: DomainException) {
    logger.warn(warning, e)
    null
}
