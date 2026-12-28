package com.emm.justchill.feature.transaction.edit.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.ui.atoms.ButtonState
import com.emm.justchill.core.ui.editor.EditorFoot
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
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
    EditorFoot(
        message = page.writing.failure?.message,
        messageCount = page.writing.failureCount,
        saving = if (page.isShowingChanges) page.saveState() else null,
        onSave = { onIntent(EditTransactionIntent.SaveClicked) },
        onDiscard = { onIntent(EditTransactionIntent.EditsDiscarded) },
        modifier = modifier,
    )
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
