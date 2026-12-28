package com.emm.justchill.feature.home.limitpad.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.emm.justchill.core.ui.atoms.rememberFailureToldOncePerCount
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmType
import com.emm.justchill.feature.home.limitpad.LimitAttempt
import com.emm.justchill.feature.home.limitpad.LimitRead
import com.emm.justchill.feature.home.limitpad.note

@Composable
internal fun LimitNoteLine(
    read: LimitRead.Answered,
    attempt: LimitAttempt,
    attemptCount: Int,
    modifier: Modifier = Modifier,
) {
    val text: String = read.note(attempt)
    val toldText: String? = rememberFailureToldOncePerCount(text, attemptCount)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                if (attempt.answersATap) liveRegion = LiveRegionMode.Polite
                if (toldText != null) contentDescription = toldText
            },
    ) {
        Text(
            text = text,
            style = LocalEmmType.current.bodyM,
            color = LocalEmmColors.current.noteInk(attempt),
            modifier = Modifier.semantics { hideFromAccessibility() },
        )
    }
}

private val LimitAttempt.answersATap: Boolean
    get() = when (this) {
        LimitAttempt.Refused, is LimitAttempt.Failed -> true
        LimitAttempt.None, is LimitAttempt.Running -> false
    }

private fun EmmColors.noteInk(attempt: LimitAttempt): Color = when (attempt) {
    LimitAttempt.None, is LimitAttempt.Running -> textSecondary
    LimitAttempt.Refused -> warning
    is LimitAttempt.Failed -> danger
}
