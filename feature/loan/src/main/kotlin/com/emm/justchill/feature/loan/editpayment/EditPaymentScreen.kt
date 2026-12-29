package com.emm.justchill.feature.loan.editpayment

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.presentation.editor.EditorWrite
import com.emm.justchill.core.presentation.format.balanceFormatted
import com.emm.justchill.core.ui.atoms.ButtonState
import com.emm.justchill.core.ui.atoms.EmptyState
import com.emm.justchill.core.ui.atoms.FailedState
import com.emm.justchill.core.ui.atoms.IconPlate
import com.emm.justchill.core.ui.atoms.ListRow
import com.emm.justchill.core.ui.atoms.LoadingState
import com.emm.justchill.core.ui.atoms.NeutralButton
import com.emm.justchill.core.ui.atoms.RowEnd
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
import com.emm.justchill.feature.loan.icon
import com.emm.justchill.feature.loan.label
import com.emm.justchill.feature.loan.labels
import kotlinx.datetime.LocalDate

@Composable
internal fun EditPaymentScreen(
    state: EditPaymentUiState,
    onIntent: (EditPaymentIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val page: EditPaymentPage = state.page
    val onBack: () -> Unit = { onIntent(EditPaymentIntent.BackClicked) }

    Column(modifier = modifier.fillMaxSize().background(LocalEmmColors.current.bg)) {
        EditorHeader(
            title = state.editing?.loan?.paymentTitle() ?: "Pago",
            onBack = onBack,
            deleteButton = state.editing?.let { editing: EditPaymentPage.Editing ->
                {
                    DeleteButton(
                        spokenLabel = "Borrar pago",
                        isEnabled = !editing.writing.isRunning,
                        onDelete = { onIntent(EditPaymentIntent.DeleteClicked) },
                    )
                }
            },
        )
        when (page) {
            EditPaymentPage.Loading -> LoadingState(modifier = Modifier.weight(1f))

            is EditPaymentPage.Unreadable -> FailedState(
                title = "No pudimos leer este pago",
                isRetrying = page.isRetrying,
                onRetry = { onIntent(EditPaymentIntent.RetryClicked) },
                modifier = Modifier.weight(1f),
            )

            EditPaymentPage.Gone -> EmptyState(
                title = "Este pago ya no está",
                text = "Lo borraste, o trajiste una copia que no lo tenía.",
                action = { NeutralButton(label = "Volver", onClick = onBack) },
                modifier = Modifier.weight(1f),
            )

            is EditPaymentPage.Editing -> {
                PaymentOnPage(page, state.today, onIntent, modifier = Modifier.weight(1f))
                EditorFoot(
                    message = page.footMessage(state.today),
                    messageCount = page.writing.failureCount,
                    saving = page.saving(),
                    onSave = { onIntent(EditPaymentIntent.SaveClicked) },
                    onDiscard = { onIntent(EditPaymentIntent.EditsDiscarded) },
                    modifier = Modifier.padding(bottom = LocalEmmSpacing.current.s2),
                )
            }
        }
    }

    if (page is EditPaymentPage.Editing) {
        BackHandler(enabled = page.hasChanges || page.writing.isRunning, onBack = onBack)
        OpenPaymentSheet(page = page, today = state.today, onIntent = onIntent)
    }
}

@Composable
private fun PaymentOnPage(
    page: EditPaymentPage.Editing,
    today: LocalDate,
    onIntent: (EditPaymentIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scroll: ScrollState = rememberScrollState()
    val onOpen: (EditPaymentSheet) -> Unit = { sheet -> onIntent(EditPaymentIntent.SheetRequested(sheet)) }

    Column(modifier = modifier.scrollThumb(scroll).verticalScroll(scroll)) {
        EditedAmount(text = page.amount.balanceFormatted(), onClick = { onOpen(EditPaymentSheet.Amount) })
        ListRow(
            title = listOf(page.loan).labels(today).getValue(page.loan.id),
            labelAbove = "De qué deuda",
            end = RowEnd.Bare,
            lead = { IconPlate(icon = Icons.Rounded.Handshake) },
        )
        EditorRow(
            label = "Cómo",
            value = page.method.label,
            lead = { IconPlate(icon = page.method.icon) },
            onOpen = { onOpen(EditPaymentSheet.Method) },
        )
        DayRow(date = page.date, today = today, onOpen = { onOpen(EditPaymentSheet.Day) })
        NoteRow(note = page.note, onOpen = { onOpen(EditPaymentSheet.Note) })
    }
}

private fun EditPaymentPage.Editing.saving(): ButtonState? = when {
    !isShowingChanges -> null
    writing.isRunning(EditorWrite.Save) -> ButtonState.Busy
    canSave -> ButtonState.Enabled
    else -> ButtonState.Disabled
}

@PreviewAtom
@Composable
private fun EditPaymentScreenPreview() {
    EmmTheme {
        EditPaymentScreen(
            state = EditPaymentUiState(today = previewToday, page = populatedEditPaymentPage()),
            onIntent = {},
        )
    }
}
