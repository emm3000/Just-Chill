package com.emm.justchill.feature.category.editcategory

import androidx.compose.runtime.Composable
import com.emm.justchill.core.ui.atoms.AskSheet
import com.emm.justchill.core.ui.atoms.AskSheetTone
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.feature.category.form.WriteAttempt
import com.emm.justchill.feature.category.movementCountText

@Composable
internal fun DeleteCategorySheet(
    name: String,
    movementCount: Int?,
    attempt: WriteAttempt,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    AskSheet(
        title = "¿Borrar «$name»?",
        text = whatDeletingLoses(movementCount),
        confirmLabel = "Borrar categoría",
        onConfirm = onDelete,
        dismissLabel = "Cancelar",
        onDismiss = onDismiss,
        tone = AskSheetTone.Danger,
        isInFlight = attempt.isRunning,
        failure = if (attempt.failure == null) null else "No se borró. Prueba otra vez",
        failureCount = attempt.failureCount,
    )
}

private fun whatDeletingLoses(movementCount: Int?): String = when (movementCount) {
    null -> {
        "No pudimos contar sus movimientos. Los que tenga se quedan sin categoría y sus montos no cambian. " +
            "No se puede deshacer."
    }

    0 -> "Ningún movimiento la usa. No se puede deshacer."

    1 -> "1 movimiento se queda sin categoría. Su monto no cambia. No se puede deshacer."

    else -> {
        "${movementCountText(movementCount)} se quedan sin categoría. Sus montos no cambian. No se puede deshacer."
    }
}

@PreviewAtom
@Composable
private fun DeleteCategorySheetPreview() {
    EmmTheme {
        DeleteCategorySheet(
            name = "Comida",
            movementCount = 142,
            attempt = WriteAttempt(),
            onDelete = {},
            onDismiss = {},
        )
    }
}
