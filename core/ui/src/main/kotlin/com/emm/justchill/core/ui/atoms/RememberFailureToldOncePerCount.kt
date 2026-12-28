package com.emm.justchill.core.ui.atoms

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay

private const val LONGER_THAN_AN_ACCESSIBILITY_PASS_MS: Long = 300

@Composable
internal fun rememberFailureToldOncePerCount(message: String?, failureCount: Int): String? {
    var toldMessage: String? by remember { mutableStateOf(message) }
    var toldCount: Int by remember { mutableIntStateOf(failureCount) }

    LaunchedEffect(message, failureCount) {
        if (failureCount != toldCount) {
            toldMessage = null
            delay(LONGER_THAN_AN_ACCESSIBILITY_PASS_MS)
            toldCount = failureCount
        }
        toldMessage = message
    }
    return toldMessage
}
