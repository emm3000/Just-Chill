package com.emm.justchill.feature.transaction.capture

import kotlinx.coroutines.CancellationException

// Broad on purpose: a missing row beats a crashed screen.
@Suppress("TooGenericExceptionCaught")
internal suspend fun <T> loadOrNull(block: suspend () -> T): T? = try {
    block()
} catch (e: CancellationException) {
    throw e
} catch (_: Exception) {
    null
}
