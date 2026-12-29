package com.emm.justchill.shell

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.AccessibilityManager
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.emm.justchill.core.ui.atoms.LabeledAction
import com.emm.justchill.core.ui.atoms.Notice
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

private const val UNDO: String = "Deshacer"
private const val DISMISS: String = "Descartar"
private const val UNDO_FAILED: String = "No se pudo deshacer. Prueba otra vez"

@Composable
internal fun UndoNoticeHost(holder: UndoNoticeHolder, modifier: Modifier = Modifier) {
    val shown: UndoNoticeState? by holder.state.collectAsStateWithLifecycle()
    val accessibility: AccessibilityManager? = LocalAccessibilityManager.current
    val isTalkBackOn: Boolean = rememberIsTalkBackOn()

    LifecycleResumeEffect(holder, accessibility, isTalkBackOn) {
        holder.keepFor(if (isTalkBackOn) Duration.INFINITE else accessibility.noticeTime())
        onPauseOrDispose { }
    }

    shown?.let { current -> key(current.notice) { UndoNoticeBody(current, holder, modifier) } }
}

@Composable
private fun UndoNoticeBody(shown: UndoNoticeState, holder: UndoNoticeHolder, modifier: Modifier = Modifier) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val dismiss = CustomAccessibilityAction(DISMISS) {
        holder.end()
        true
    }

    Notice(
        message = if (shown.progress == UndoProgress.Failed) UNDO_FAILED else shown.notice.text,
        action = LabeledAction(label = UNDO, onClick = { holder.undo(shown.notice) }),
        modifier = modifier
            .padding(start = spacing.s3, end = spacing.s3, bottom = spacing.s3)
            .semantics(mergeDescendants = true) {
                liveRegion = LiveRegionMode.Polite
                customActions = listOf(dismiss)
            },
    )
}

private fun AccessibilityManager?.noticeTime(): Duration {
    if (this == null) return NOTICE_TIME
    return calculateRecommendedTimeoutMillis(
        originalTimeoutMillis = NOTICE_TIME.inWholeMilliseconds,
        containsText = true,
        containsControls = true,
    ).milliseconds
}
