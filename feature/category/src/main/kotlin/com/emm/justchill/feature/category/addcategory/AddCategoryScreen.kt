package com.emm.justchill.feature.category.addcategory

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.category.CategoryUpdate
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.presentation.format.balanceFormatted
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.feature.category.form.CategoryFormChange
import com.emm.justchill.feature.category.form.CategoryFormPage
import com.emm.justchill.feature.category.form.CategoryFormSave
import com.emm.justchill.feature.category.form.CategoryFormUi
import com.emm.justchill.feature.category.form.LeaveUnsavedSheet

@Composable
fun AddCategoryScreen(
    state: AddCategoryUiState,
    onIntent: (AddCategoryIntent) -> Unit,
    modifier: Modifier = Modifier,
    amountToSave: Money? = null,
) {
    val form: CategoryFormUi = state.form

    CategoryFormPage(
        title = "Categoría nueva",
        form = form,
        save = CategoryFormSave(
            label = form.createLabel(amountToSave),
            canSave = form.isNamed,
            onSave = { name: String -> onIntent(AddCategoryIntent.SaveClicked(name)) },
        ),
        namePlaceholder = state.categoryType.exampleName(),
        isUnderASheet = state.isLeaveAsked,
        onChange = { change: CategoryFormChange -> onIntent(AddCategoryIntent.FormChanged(change)) },
        onBack = { name: String -> onIntent(AddCategoryIntent.BackClicked(name)) },
        isNameFocusedAtFirst = true,
        modifier = modifier,
    )

    if (state.isLeaveAsked) {
        LeaveUnsavedSheet(
            text = "La categoría no se crea y se pierde lo que elegiste.",
            onLeave = { onIntent(AddCategoryIntent.LeaveConfirmed) },
            onStay = { onIntent(AddCategoryIntent.LeaveDismissed) },
        )
    }
}

private fun CategoryFormUi.createLabel(amountToSave: Money?): String = when {
    !isNamed -> "Escribe un nombre"
    amountToSave == null -> "Crear «${name.trim()}»"
    else -> "Crear y guardar ${amountToSave.balanceFormatted()}"
}

private fun CategoryType.exampleName(): String = when (this) {
    CategoryType.Spend -> "ej. Comida"
    CategoryType.Income -> "ej. Sueldo"
}

@PreviewAtom
@Composable
private fun AddCategoryScreenPreview() {
    EmmTheme {
        AddCategoryScreen(
            state = AddCategoryUiState(
                categoryType = CategoryType.Spend,
                form = CategoryFormUi(start = CategoryUpdate(name = "Mascotas", icon = "pets", color = "teal")),
            ),
            onIntent = {},
        )
    }
}
