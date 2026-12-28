package com.emm.justchill.feature.profile.cloud

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.domain.shared.backup.BackupFailureReason
import com.emm.justchill.core.ui.atoms.NoticeBlock
import com.emm.justchill.core.ui.atoms.NoticeBlockAction
import com.emm.justchill.core.ui.atoms.NoticeBlockTone
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month

@Composable
internal fun CloudCopyNotice(
    status: CloudCopyStatus,
    onAction: (CloudCopyAction) -> Unit,
    modifier: Modifier = Modifier,
    isLookingForCopies: Boolean = false,
) {
    val tone: NoticeBlockTone = when (status.severity()) {
        CloudCopySeverity.Normal -> return
        CloudCopySeverity.Warning -> NoticeBlockTone.Warning
        CloudCopySeverity.Danger -> NoticeBlockTone.Danger
    }
    val text: CloudCopyText = status.toNoticeText()

    NoticeBlock(
        title = text.title,
        text = text.detail,
        tone = tone,
        modifier = modifier,
        action = status.action()?.let { action: CloudCopyAction ->
            NoticeBlockAction(label = action.label, isBusy = isLookingForCopies, onClick = { onAction(action) })
        },
    )
}

@PreviewAtom
@Composable
private fun CloudCopyNoticePreview() {
    val moment = CopyMoment(
        takenAt = LocalDateTime(2026, Month.DECEMBER, 15, 9, 12),
        today = LocalDate(2026, Month.DECEMBER, 27),
    )
    val statuses: List<CloudCopyStatus> = listOf(
        CloudCopyStatus.ConsentPending,
        CloudCopyStatus.Stale(moment),
        CloudCopyStatus.Failed(BackupFailureReason.Network, EarlierCopy.NoRecord),
    )
    EmmTheme {
        val spacing: EmmSpacing = LocalEmmSpacing.current
        Column(
            verticalArrangement = Arrangement.spacedBy(spacing.s4),
            modifier = Modifier.background(LocalEmmColors.current.bg).padding(spacing.s5),
        ) {
            statuses.forEach { status: CloudCopyStatus -> CloudCopyNotice(status = status, onAction = {}) }
        }
    }
}
