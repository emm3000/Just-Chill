package com.emm.justchill.feature.category.editcategory

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.domain.category.CategoryUpdate
import com.emm.justchill.core.ui.atoms.EmptyState
import com.emm.justchill.core.ui.atoms.EmptyStateLook
import com.emm.justchill.core.ui.atoms.FailedState
import com.emm.justchill.core.ui.atoms.HeaderExit
import com.emm.justchill.core.ui.atoms.LoadingState
import com.emm.justchill.core.ui.atoms.NeutralButton
import com.emm.justchill.core.ui.atoms.QuietButton
import com.emm.justchill.core.ui.atoms.QuietButtonTone
import com.emm.justchill.core.ui.atoms.ScreenHeader
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.feature.category.form.CategoryFormChange
import com.emm.justchill.feature.category.form.CategoryFormPage
import com.emm.justchill.feature.category.form.CategoryFormSave
import com.emm.justchill.feature.category.form.CategoryFormUi
import com.emm.justchill.feature.category.form.LeaveUnsavedSheet

@Composable
fun EditCategoryScreen(
    state: EditCategoryUiState,
    onIntent: (EditCategoryIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val onBack: () -> Unit = { onIntent(EditCategoryIntent.BackClicked) }

    when (val page: EditCategoryPage = state.page) {
        EditCategoryPage.Loading -> PageWithoutForm(onBack, modifier) { LoadingState(modifier = Modifier.weight(1f)) }

        is EditCategoryPage.Unreadable -> PageWithoutForm(onBack, modifier) {
            FailedState(
                title = "No pudimos leer esta categoría",
                isRetrying = page.isRetrying,
                onRetry = { onIntent(EditCategoryIntent.RetryClicked) },
                modifier = Modifier.weight(1f),
            )
        }

        EditCategoryPage.Gone -> PageWithoutForm(onBack, modifier) {
            EmptyState(
                title = "Esta categoría ya no está",
                text = "La borraste, o trajiste una copia que no la tenía.",
                look = EmptyStateLook.Page,
                action = { NeutralButton(label = "Ver mis categorías", onClick = onBack) },
                modifier = Modifier.weight(1f),
            )
        }

        is EditCategoryPage.Editing -> {
            EditingForm(page = page, onIntent = onIntent, modifier = modifier)
            EditingSheet(page = page, onIntent = onIntent)
        }
    }
}

@Composable
private fun PageWithoutForm(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier = modifier.fillMaxSize().background(LocalEmmColors.current.bg)) {
        ScreenHeader(title = "Categoría", exit = HeaderExit.Back(onBack))
        content()
    }
}

@Composable
private fun EditingForm(
    page: EditCategoryPage.Editing,
    onIntent: (EditCategoryIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val form: CategoryFormUi = page.form

    CategoryFormPage(
        title = form.start.name,
        form = form,
        save = CategoryFormSave(
            label = if (form.isNamed) "Guardar cambios" else "Escribe un nombre",
            canSave = form.isNamed && form.hasChanges,
            onSave = { name: String -> onIntent(EditCategoryIntent.SaveClicked(name)) },
        ),
        namePlaceholder = form.start.name,
        isUnderASheet = page.sheet != null,
        onChange = { change: CategoryFormChange -> onIntent(EditCategoryIntent.FormChanged(change)) },
        onBack = { name: String -> onIntent(EditCategoryIntent.FormBackClicked(name)) },
        underSave = {
            QuietButton(
                label = "Borrar categoría",
                onClick = { onIntent(EditCategoryIntent.DeleteClicked) },
                tone = QuietButtonTone.Danger,
                isEnabled = !form.saving.isRunning,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        modifier = modifier,
    )
}

@Composable
private fun EditingSheet(page: EditCategoryPage.Editing, onIntent: (EditCategoryIntent) -> Unit) {
    val name: String = page.form.start.name
    val onDismiss: () -> Unit = { onIntent(EditCategoryIntent.SheetDismissed) }

    when (val sheet: EditCategorySheet? = page.sheet) {
        null -> Unit

        EditCategorySheet.LeaveUnsaved -> LeaveUnsavedSheet(
            text = "Se pierde lo que cambiaste en «$name».",
            onLeave = { onIntent(EditCategoryIntent.LeaveConfirmed) },
            onStay = onDismiss,
        )

        is EditCategorySheet.Delete -> DeleteCategorySheet(
            name = name,
            movementCount = page.movementCount,
            attempt = sheet.attempt,
            onDelete = { onIntent(EditCategoryIntent.DeleteConfirmed) },
            onDismiss = onDismiss,
        )
    }
}

@PreviewAtom
@Composable
private fun EditCategoryScreenPreview() {
    EmmTheme {
        EditCategoryScreen(
            state = EditCategoryUiState(
                page = EditCategoryPage.Editing(
                    form = CategoryFormUi(start = CategoryUpdate(name = "Comida", icon = "food", color = "orange")),
                    movementCount = 142,
                ),
            ),
            onIntent = {},
        )
    }
}

@PreviewAtom
@Composable
private fun EditCategoryScreenGonePreview() {
    EmmTheme { EditCategoryScreen(state = EditCategoryUiState(page = EditCategoryPage.Gone), onIntent = {}) }
}
