package com.emm.justchill.feature.loan.editloan

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.presentation.editor.EditorWrite
import com.emm.justchill.core.presentation.format.balanceFormatted
import com.emm.justchill.core.ui.atoms.ButtonState
import com.emm.justchill.core.ui.atoms.EmptyState
import com.emm.justchill.core.ui.atoms.FailedState
import com.emm.justchill.core.ui.atoms.IconPlate
import com.emm.justchill.core.ui.atoms.LoadingState
import com.emm.justchill.core.ui.atoms.NeutralButton
import com.emm.justchill.core.ui.atoms.PersonTile
import com.emm.justchill.core.ui.atoms.scrollThumb
import com.emm.justchill.core.ui.editor.EditedAmount
import com.emm.justchill.core.ui.editor.EditorFoot
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.feature.loan.editor.DayRow
import com.emm.justchill.feature.loan.editor.DeleteButton
import com.emm.justchill.feature.loan.editor.EditorHeader
import com.emm.justchill.feature.loan.editor.EditorRow
import com.emm.justchill.feature.loan.editor.NoteRow
import com.emm.justchill.feature.loan.percentLabel
import kotlinx.datetime.LocalDate

@Composable
internal fun EditLoanScreen(state: EditLoanUiState, onIntent: (EditLoanIntent) -> Unit, modifier: Modifier = Modifier) {
    val page: EditLoanPage = state.page
    val onBack: () -> Unit = { onIntent(EditLoanIntent.BackClicked) }

    Column(modifier = modifier.fillMaxSize().background(LocalEmmColors.current.bg)) {
        EditorHeader(
            title = "Deuda",
            onBack = onBack,
            deleteButton = state.editing?.let { editing: EditLoanPage.Editing ->
                {
                    DeleteButton(
                        spokenLabel = "Borrar deuda",
                        isEnabled = !editing.writing.isRunning,
                        onDelete = { onIntent(EditLoanIntent.DeleteClicked) },
                    )
                }
            },
        )
        when (page) {
            EditLoanPage.Loading -> LoadingState(modifier = Modifier.weight(1f))

            is EditLoanPage.Unreadable -> FailedState(
                title = "No pudimos leer esta deuda",
                isRetrying = page.isRetrying,
                onRetry = { onIntent(EditLoanIntent.RetryClicked) },
                modifier = Modifier.weight(1f),
            )

            EditLoanPage.Gone -> EmptyState(
                title = "Esta deuda ya no está",
                text = "La borraste, o trajiste una copia que no la tenía.",
                action = { NeutralButton(label = "Volver", onClick = onBack) },
                modifier = Modifier.weight(1f),
            )

            is EditLoanPage.Editing -> {
                LoanOnPage(page, state.today, onIntent, modifier = Modifier.weight(1f))
                EditorFoot(
                    message = page.footMessage(),
                    messageCount = page.writing.failureCount,
                    saving = page.saving(),
                    onSave = { onIntent(EditLoanIntent.SaveClicked) },
                    onDiscard = { onIntent(EditLoanIntent.EditsDiscarded) },
                    modifier = Modifier.padding(bottom = LocalEmmSpacing.current.s2),
                )
            }
        }
    }

    if (page is EditLoanPage.Editing) {
        BackHandler(enabled = page.hasChanges || page.writing.isRunning, onBack = onBack)
        OpenLoanSheet(page = page, today = state.today, onIntent = onIntent)
    }
}

@Composable
private fun LoanOnPage(
    page: EditLoanPage.Editing,
    today: LocalDate,
    onIntent: (EditLoanIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scroll: ScrollState = rememberScrollState()
    val onOpen: (EditLoanSheet) -> Unit = { sheet -> onIntent(EditLoanIntent.SheetRequested(sheet)) }

    Column(modifier = modifier.scrollThumb(scroll).verticalScroll(scroll)) {
        EditedAmount(text = page.amount.balanceFormatted(), onClick = { onOpen(EditLoanSheet.Amount) })
        EditorRow(
            label = page.stored.direction.personLabel,
            value = page.personName,
            lead = { PersonTile(name = page.personName) },
            onOpen = { onOpen(EditLoanSheet.Person) },
        )
        DayRow(date = page.date, today = today, onOpen = { onOpen(EditLoanSheet.Day) })
        NoteRow(note = page.note, onOpen = { onOpen(EditLoanSheet.Note) })
        EditorRow(
            label = "Interés",
            value = page.interest.percentLabel ?: "Sin interés",
            lead = { IconPlate(icon = Icons.Rounded.Percent) },
            onOpen = { onOpen(EditLoanSheet.Interest) },
        )
    }
}

private fun EditLoanPage.Editing.saving(): ButtonState? = when {
    !isShowingChanges -> null
    writing.isRunning(EditorWrite.Save) -> ButtonState.Busy
    canSave -> ButtonState.Enabled
    else -> ButtonState.Disabled
}

@PreviewAtom
@Composable
private fun EditLoanScreenPreview() {
    EmmTheme {
        EditLoanScreen(state = EditLoanUiState(today = previewToday, page = populatedEditLoanPage()), onIntent = {})
    }
}
