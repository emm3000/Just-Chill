package com.emm.justchill.feature.transaction.list

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.presentation.format.format
import com.emm.justchill.core.presentation.format.formatNeutral
import com.emm.justchill.core.ui.atoms.PropertyRow
import com.emm.justchill.core.ui.atoms.PropertyValue
import com.emm.justchill.core.ui.theme.LocalEmmSpacing

@Composable
internal fun OpenedCategoryPage(
    state: SeeTransactionsUiState,
    category: CategoryGroup,
    onBack: () -> Unit,
    onItemClick: (String) -> Unit,
) {
    OpenedGroupPage(
        state = state,
        title = category.name,
        onBack = onBack,
        totals = { CategorySubtotal(category) },
    ) {
        dayGroupItems(
            days = category.days,
            isCrossMonth = state.isFilterActive,
            onItemClick = onItemClick,
            isTagBesideNote = false,
        )
    }
}

@Composable
private fun CategorySubtotal(category: CategoryGroup) {
    val column: Dp = LocalEmmSpacing.current.s6
    val value: String = formatNeutral(category.subtotal.format())

    when (category.key.type) {
        TransactionType.Income -> PropertyRow(icon = Icons.Outlined.ArrowDownward, label = "Entró", column = column) {
            PropertyValue(text = value)
        }

        TransactionType.Spend -> PropertyRow(icon = Icons.Outlined.ArrowUpward, label = "Gastado", column = column) {
            PropertyValue(text = value)
        }
    }
}
