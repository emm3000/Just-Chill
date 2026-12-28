package com.emm.justchill.core.backup

import com.emm.justchill.core.domain.shared.logging.DiagnosticsLogger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

private val TRIGGER_RETRY_DELAY: Duration = 5.seconds

@Suppress("TooGenericExceptionCaught")
internal fun CoroutineScope.launchResilientTrigger(
    name: String,
    logger: DiagnosticsLogger,
    block: suspend () -> Unit,
) {
    launch {
        while (isActive) {
            try {
                block()
                logger.warn("backup trigger '$name' completed unexpectedly; not restarting")
                return@launch
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logger.warn("backup trigger '$name' failed; restarting in $TRIGGER_RETRY_DELAY", e)
                delay(TRIGGER_RETRY_DELAY)
            }
        }
    }
}
