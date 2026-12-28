package com.emm.justchill.feature.profile.choose

import androidx.compose.runtime.Composable
import com.emm.justchill.core.ui.atoms.AskSheet
import com.emm.justchill.core.ui.atoms.AskSheetTone
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.feature.profile.cloud.CopyMoment
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month

@Composable
internal fun RefusedCopySheet(
    refused: RefusedCopy,
    onTryAgain: () -> Unit,
    onUpdateApp: () -> Unit,
    onDismiss: () -> Unit,
) {
    val wayOut: RefusedCopyWayOut = refused.wayOut()
    AskSheet(
        title = refused.reason.title(),
        text = refused.explanation(),
        confirmLabel = wayOut.label,
        onConfirm = when (wayOut) {
            RefusedCopyWayOut.ChooseAnother,
            RefusedCopyWayOut.BackToTheList,
            -> onDismiss

            RefusedCopyWayOut.UpdateApp -> onUpdateApp

            RefusedCopyWayOut.TryAgain -> onTryAgain
        },
        dismissLabel = "Cancelar",
        onDismiss = onDismiss,
        tone = AskSheetTone.Main,
    )
}

@PreviewAtom
@Composable
private fun RefusedCopySheetPreview() {
    val before = CopyMoment(
        takenAt = LocalDateTime(2026, Month.DECEMBER, 24, 13, 18),
        today = todayInPreview,
    )
    EmmTheme {
        RefusedCopySheet(
            refused = RefusedCopy(copiesInPreview.first(), CopyRefusal.Damaged, before, hasOthers = true),
            onTryAgain = {},
            onUpdateApp = {},
            onDismiss = {},
        )
    }
}
