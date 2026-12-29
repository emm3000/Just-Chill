package com.emm.justchill.feature.transaction.edit

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.ui.atoms.EmptyState
import com.emm.justchill.core.ui.atoms.FailedState
import com.emm.justchill.core.ui.atoms.HeaderExit
import com.emm.justchill.core.ui.atoms.LoadingState
import com.emm.justchill.core.ui.atoms.NeutralButton
import com.emm.justchill.core.ui.atoms.QuietButton
import com.emm.justchill.core.ui.atoms.QuietButtonTone
import com.emm.justchill.core.ui.atoms.ScreenHeader
import com.emm.justchill.core.ui.navigation.rememberTapsWhenResumed
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.feature.transaction.NewCategoryRequest
import com.emm.justchill.feature.transaction.edit.components.EditorActions
import com.emm.justchill.feature.transaction.edit.components.EditorSheet
import com.emm.justchill.feature.transaction.edit.components.MovementAmount
import com.emm.justchill.feature.transaction.edit.components.MovementRows
import com.emm.justchill.feature.transaction.scrollThumb
import com.emm.justchill.feature.transaction.split.SplitOfferBlock
import kotlinx.datetime.LocalDate

@Composable
internal fun EditTransactionScreen(
    state: EditTransactionUiState,
    onIntent: (EditTransactionIntent) -> Unit,
    onSplit: () -> Unit,
    onAddNewCategory: (NewCategoryRequest) -> Boolean,
    onAddNewAccount: () -> Boolean,
    modifier: Modifier = Modifier,
) {
    val page: EditTransactionPage = state.page
    val onBack: () -> Unit = { onIntent(EditTransactionIntent.BackClicked) }

    Column(modifier = modifier.fillMaxSize().background(LocalEmmColors.current.bg)) {
        EditorHeader(page = page, onBack = onBack, onDelete = { onIntent(EditTransactionIntent.DeleteClicked) })
        when (page) {
            EditTransactionPage.Loading -> LoadingState(modifier = Modifier.weight(1f))

            is EditTransactionPage.Unreadable -> FailedState(
                title = "No pudimos leer este movimiento",
                isRetrying = page.isRetrying,
                onRetry = { onIntent(EditTransactionIntent.RetryClicked) },
                modifier = Modifier.weight(1f),
            )

            EditTransactionPage.Gone -> EmptyState(
                title = "Este movimiento ya no está",
                text = "Lo borraste, o trajiste una copia que no lo tenía.",
                action = { NeutralButton(label = "Volver", onClick = onBack) },
                modifier = Modifier.weight(1f),
            )

            is EditTransactionPage.Editing -> {
                MovementOnPage(page, state.today, onIntent, onSplit, modifier = Modifier.weight(1f))
                EditorActions(
                    page = page,
                    onIntent = onIntent,
                    modifier = Modifier.padding(bottom = LocalEmmSpacing.current.s2),
                )
            }
        }
    }

    if (page is EditTransactionPage.Editing) {
        BackHandler(enabled = page.hasChanges || page.writing.isRunning, onBack = onBack)
        EditorSheet(
            page = page,
            today = state.today,
            onIntent = onIntent,
            onAddNewCategory = onAddNewCategory,
            onAddNewAccount = onAddNewAccount,
        )
    }
}

@Composable
private fun MovementOnPage(
    page: EditTransactionPage.Editing,
    today: LocalDate,
    onIntent: (EditTransactionIntent) -> Unit,
    onSplit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val scroll: ScrollState = rememberScrollState()
    val onSheetTap: (EditTransactionIntent.SheetRequested) -> Unit = rememberTapsWhenResumed(onIntent)
    val onOpen: (EditTransactionSheet) -> Unit = { sheet -> onSheetTap(EditTransactionIntent.SheetRequested(sheet)) }

    Column(modifier = modifier.scrollThumb(scroll).verticalScroll(scroll)) {
        MovementAmount(
            amount = page.amount,
            type = page.type,
            onClick = { onOpen(EditTransactionSheet.Amount) },
        )
        MovementRows(page = page, today = today, onOpen = onOpen)
        SplitOfferBlock(
            offer = page.splitOffer,
            onSplit = onSplit,
            modifier = Modifier.padding(horizontal = spacing.s5, vertical = spacing.s4),
        )
    }
}

@Composable
private fun EditorHeader(page: EditTransactionPage, onBack: () -> Unit, onDelete: () -> Unit) {
    val editing: EditTransactionPage.Editing? = page as? EditTransactionPage.Editing

    ScreenHeader(
        title = page.headerTitle(),
        exit = HeaderExit.Back(onBack),
        actionsArtwork = LocalEmmSpacing.current.s4,
        actions = editing?.let { shown: EditTransactionPage.Editing ->
            { DeleteButton(page = shown, onDelete = onDelete) }
        },
    )
}

@Composable
private fun DeleteButton(page: EditTransactionPage.Editing, onDelete: () -> Unit) {
    val spokenLabel: String = page.type.deleteLabel

    QuietButton(
        label = "Borrar",
        onClick = onDelete,
        tone = QuietButtonTone.Danger,
        isEnabled = !page.writing.isRunning,
        modifier = Modifier.semantics { contentDescription = spokenLabel },
    )
}

private fun EditTransactionPage.headerTitle(): String {
    val type: TransactionType? = (this as? EditTransactionPage.Editing)?.type
    return when (type) {
        TransactionType.Spend -> "Gasto"
        TransactionType.Income -> "Ingreso"
        null -> "Movimiento"
    }
}

@PreviewAtom
@Composable
private fun EditTransactionScreenPreview() {
    EmmTheme {
        EditTransactionScreen(
            state = EditTransactionUiState(today = previewToday, page = populatedEditorPage()),
            onIntent = {},
            onSplit = {},
            onAddNewCategory = { true },
            onAddNewAccount = { true },
        )
    }
}
