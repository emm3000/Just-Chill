package com.emm.justchill.feature.transaction.edit.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.ui.atoms.ButtonState
import com.emm.justchill.core.ui.atoms.FailureLine
import com.emm.justchill.core.ui.atoms.MainButton
import com.emm.justchill.core.ui.atoms.QuietButton
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.feature.transaction.edit.EditTransactionIntent
import com.emm.justchill.feature.transaction.edit.EditTransactionPage
import com.emm.justchill.feature.transaction.edit.MovementEdits
import com.emm.justchill.feature.transaction.edit.MovementWrite
import com.emm.justchill.feature.transaction.edit.message
import com.emm.justchill.feature.transaction.edit.populatedEditorPage

@Composable
internal fun EditorActions(
    page: EditTransactionPage.Editing,
    onIntent: (EditTransactionIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val failure: String? = page.writing.failure?.message

    Column(modifier = modifier.fillMaxWidth().padding(horizontal = spacing.s5).padding(top = spacing.s2)) {
        FailureLine(
            message = failure,
            failureCount = page.writing.failureCount,
            modifier = Modifier.padding(bottom = if (failure == null) spacing.s0 else spacing.s2),
        )
        if (page.isShowingChanges) {
            MainButton(
                label = "Guardar cambios",
                onClick = { onIntent(EditTransactionIntent.SaveClicked) },
                state = page.saveState(),
            )
            QuietButton(
                label = "Dejar como estaba",
                onClick = { onIntent(EditTransactionIntent.EditsDiscarded) },
                isEnabled = !page.writing.isRunning,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

private fun EditTransactionPage.Editing.saveState(): ButtonState = when {
    writing.isRunning(MovementWrite.Save) -> ButtonState.Busy
    canSave -> ButtonState.Enabled
    else -> ButtonState.Disabled
}

@PreviewAtom
@Composable
private fun EditorActionsPreview() {
    EmmTheme { EditorActions(page = populatedEditorPage().copy(edits = MovementEdits(note = "Menú")), onIntent = {}) }
}
