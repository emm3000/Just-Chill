package com.emm.justchill.feature.profile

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

@Composable
internal fun BackupNotice(
    state: ProfileUiState,
    onReviewClick: () -> Unit,
    onBackUpNowClick: () -> Unit,
    onIdentityClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tone: NoticeBlockTone = when (state.backupSeverity) {
        BackupRowSeverity.Normal -> return
        BackupRowSeverity.Warning -> NoticeBlockTone.Warning
        BackupRowSeverity.Danger -> NoticeBlockTone.Danger
    }
    NoticeBlock(
        title = state.backupText.title,
        text = state.backupText.detail,
        tone = tone,
        modifier = modifier,
        action = state.backupRow.noticeAction(
            onReview = onReviewClick,
            onBackUpNow = onBackUpNowClick,
            onIdentity = onIdentityClick,
        ),
    )
}

private fun BackupRowUi.noticeAction(
    onReview: () -> Unit,
    onBackUpNow: () -> Unit,
    onIdentity: () -> Unit,
): NoticeBlockAction = when (this) {
    BackupRowUi.DisclosurePending -> NoticeBlockAction(label = "Revisar", isBusy = false, onClick = onReview)

    is BackupRowUi.Failed -> if (reason == BackupFailureReason.Unauthorized) {
        NoticeBlockAction(label = "Ver tu cuenta", isBusy = false, onClick = onIdentity)
    } else {
        NoticeBlockAction(label = "Reintentar", isBusy = false, onClick = onBackUpNow)
    }

    BackupRowUi.BackingUp,
    BackupRowUi.NeedsAccount,
    BackupRowUi.Never,
    BackupRowUi.Unreadable,
    is BackupRowUi.Stale,
    is BackupRowUi.UpToDate,
    -> NoticeBlockAction(label = "Hacer una copia", isBusy = false, onClick = onBackUpNow)
}

@PreviewAtom
@Composable
private fun BackupNoticePreview() {
    val rows: List<BackupRowUi> = listOf(
        BackupRowUi.DisclosurePending,
        BackupRowUi.Stale(12),
        BackupRowUi.Failed(BackupFailureReason.Network, LastSnapshot.None),
    )
    EmmTheme {
        val spacing: EmmSpacing = LocalEmmSpacing.current
        Column(
            verticalArrangement = Arrangement.spacedBy(spacing.s4),
            modifier = Modifier.background(LocalEmmColors.current.bg).padding(spacing.s5),
        ) {
            rows.forEach { row: BackupRowUi ->
                BackupNotice(
                    state = ProfileUiState(
                        session = SessionUiState.SignedIn("qa@example.com"),
                        backupRow = row,
                        isCloudBackupAvailable = true,
                    ),
                    onReviewClick = {},
                    onBackUpNowClick = {},
                    onIdentityClick = {},
                )
            }
        }
    }
}
