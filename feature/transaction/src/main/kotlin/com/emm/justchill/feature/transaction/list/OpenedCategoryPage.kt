package com.emm.justchill.feature.transaction.list

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.presentation.format.format
import com.emm.justchill.core.presentation.format.formatNeutral
import com.emm.justchill.core.ui.atoms.BackBtn
import com.emm.justchill.core.ui.atoms.JcTopBar
import com.emm.justchill.core.ui.atoms.PageHeader
import com.emm.justchill.core.ui.atoms.PropertyRow
import com.emm.justchill.core.ui.atoms.PropertyValue
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing

@Composable
internal fun OpenedCategoryPage(
    state: SeeTransactionsUiState,
    category: CategoryGroup,
    onBack: () -> Unit,
    onItemClick: (String) -> Unit,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val listState: LazyListState = rememberLazyListState()

    Column(modifier = Modifier.fillMaxSize().background(LocalEmmColors.current.bg)) {
        JcTopBar(
            title = if (state.isFilterActive) "Resultados" else state.monthTitle,
            left = { BackBtn(onClick = onBack) },
            column = spacing.s6,
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = listState,
            contentPadding = PaddingValues(bottom = spacing.s4),
        ) {
            item(key = "category-title", contentType = "category-title") {
                PageHeader(title = category.name, column = spacing.s6)
            }
            item(key = "category-subtotal", contentType = "category-subtotal") { CategorySubtotal(category) }
            if (state.isCappedAtNewestResults) {
                item(key = "newest-results", contentType = "newest-results") { NewestResultsLine() }
            }
            dayGroupItems(
                days = category.days,
                isCrossMonth = state.isFilterActive,
                onItemClick = onItemClick,
                isCategoryShown = false,
            )
        }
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
