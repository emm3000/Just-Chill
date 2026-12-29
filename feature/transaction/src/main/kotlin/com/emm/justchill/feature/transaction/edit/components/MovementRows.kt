package com.emm.justchill.feature.transaction.edit.components

import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.dropUnlessResumed
import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.presentation.category.CategoryIcon
import com.emm.justchill.core.presentation.category.SelectableCategory
import com.emm.justchill.core.presentation.format.writtenDay
import com.emm.justchill.core.ui.atoms.CategoryTile
import com.emm.justchill.core.ui.atoms.IconPlate
import com.emm.justchill.core.ui.atoms.LabeledAction
import com.emm.justchill.core.ui.atoms.ListRow
import com.emm.justchill.core.ui.atoms.RowEnd
import com.emm.justchill.core.ui.category.icon
import com.emm.justchill.core.ui.category.resolvedIcon
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.feature.transaction.accountoptions.icon
import com.emm.justchill.feature.transaction.edit.EditTransactionPage
import com.emm.justchill.feature.transaction.edit.EditTransactionSheet
import com.emm.justchill.feature.transaction.edit.populatedEditorPage
import com.emm.justchill.feature.transaction.edit.previewToday
import kotlinx.datetime.LocalDate

@Composable
internal fun MovementRows(
    page: EditTransactionPage.Editing,
    today: LocalDate,
    onOpen: (EditTransactionSheet) -> Unit,
    modifier: Modifier = Modifier,
) {
    val account: Account? = page.account

    Column(modifier = modifier) {
        CategoryRow(category = page.category, type = page.type, onOpen = { onOpen(EditTransactionSheet.Category) })
        PlainRow(
            label = page.type.accountLabel,
            value = account?.name ?: "Sin cuenta",
            icon = account?.type?.icon ?: Icons.Rounded.Payments,
            onOpen = { onOpen(EditTransactionSheet.Account) },
        )
        PlainRow(
            label = "Cuándo",
            value = page.date.writtenDay(today),
            icon = Icons.Rounded.CalendarToday,
            onOpen = { onOpen(EditTransactionSheet.Day) },
        )
        PlainRow(
            label = "Nota",
            value = page.note.ifBlank { "Sin nota" },
            icon = Icons.Rounded.EditNote,
            onOpen = { onOpen(EditTransactionSheet.Note) },
        )
    }
}

@Composable
private fun CategoryRow(category: SelectableCategory?, type: TransactionType, onOpen: () -> Unit) {
    ListRow(
        title = category?.name ?: "Sin categoría",
        labelAbove = type.categoryLabel,
        end = RowEnd.Chevron,
        lead = {
            CategoryTile(
                icon = category?.resolvedIcon ?: CategoryIcon.Wallet.icon,
                colorId = category?.colorId,
            )
        },
        action = LabeledAction(label = "Cambiar", onClick = dropUnlessResumed { onOpen() }),
    )
}

@Composable
private fun PlainRow(label: String, value: String, icon: ImageVector, onOpen: () -> Unit) {
    ListRow(
        title = value,
        labelAbove = label,
        end = RowEnd.Chevron,
        lead = { IconPlate(icon = icon) },
        action = LabeledAction(label = "Cambiar", onClick = dropUnlessResumed { onOpen() }),
    )
}

private val TransactionType.categoryLabel: String
    get() = when (this) {
        TransactionType.Spend -> "En qué"
        TransactionType.Income -> "De dónde vino"
    }

private val TransactionType.accountLabel: String
    get() = when (this) {
        TransactionType.Spend -> "Con qué"
        TransactionType.Income -> "Dónde entró"
    }

@PreviewAtom
@Composable
private fun MovementRowsPreview() {
    EmmTheme { MovementRows(page = populatedEditorPage(), today = previewToday, onOpen = {}) }
}
