package com.emm.justchill.feature.category

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.ui.atoms.AnnouncedFieldError
import com.emm.justchill.core.ui.atoms.DialogAction
import com.emm.justchill.core.ui.atoms.EmmDialog
import com.emm.justchill.core.ui.atoms.IconBtnTone
import com.emm.justchill.core.ui.atoms.UnderlineTextField
import com.emm.justchill.core.ui.atoms.inFlightDialogProperties
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

@Composable
internal fun EditCategoryDialog(
    edit: CategoryEditUi,
    onNameChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
) {
    EmmDialog(
        title = "Editar categoría",
        confirmLabel = "Guardar",
        onConfirm = onConfirm,
        dismissLabel = "Cancelar",
        onDismiss = onDismiss,
        properties = inFlightDialogProperties(edit.isSaving),
        actionsEnabled = !edit.isSaving,
        destructiveAction = {
            DialogAction(
                label = "Borrar categoría",
                onClick = onDelete,
                tone = IconBtnTone.Danger,
                enabled = !edit.isSaving,
            )
        },
    ) {
        EditCategoryFields(edit = edit, onNameChange = onNameChange)
        Spacer(Modifier.height(LocalEmmSpacing.current.s3))
    }
}

@Composable
internal fun EditCategoryFields(edit: CategoryEditUi, onNameChange: (String) -> Unit) {
    Column {
        Text(text = "Nombre", style = LocalEmmType.current.bodyM, color = LocalEmmColors.current.textSecondary)
        UnderlineTextField(value = edit.name, onValueChange = onNameChange, placeholder = "ejm. Supermercado")
        AnnouncedFieldError(message = edit.failureMessage, failureCount = edit.failureCount)
    }
}

private val previewEdit: CategoryEditUi =
    CategoryEditUi(category = Category(CategoryId("1"), "Comida", "restaurant", "red", CategoryType.Spend))

@Preview
@Composable
private fun EditCategoryDialogPreview() {
    EmmTheme {
        EditCategoryDialog(edit = previewEdit, onNameChange = {}, onConfirm = {}, onDismiss = {}, onDelete = {})
    }
}

@Preview
@Composable
private fun EditCategoryDialogFailedPreview() {
    EmmTheme {
        EditCategoryDialog(
            edit = previewEdit.withFailure("Hubo un problema guardando tu data"),
            onNameChange = {},
            onConfirm = {},
            onDismiss = {},
            onDelete = {},
        )
    }
}
