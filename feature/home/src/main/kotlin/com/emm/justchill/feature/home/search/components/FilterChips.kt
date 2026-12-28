package com.emm.justchill.feature.home.search.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.domain.transaction.TransactionFilter
import com.emm.justchill.core.presentation.category.SelectableCategory
import com.emm.justchill.core.ui.atoms.EmmChip
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.feature.home.search.amountsChipLabel
import com.emm.justchill.feature.home.search.categoriesChipLabel
import com.emm.justchill.feature.home.search.hasAmounts

@Composable
internal fun FilterChips(
    filter: TransactionFilter,
    chosenCategories: List<SelectableCategory>,
    onCategories: () -> Unit,
    onAmounts: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(spacing.s2),
        verticalArrangement = Arrangement.spacedBy(spacing.s2),
        modifier = modifier.padding(start = spacing.s5, top = spacing.s3, end = spacing.s5),
    ) {
        FilterChip(
            name = "Categoría",
            label = categoriesChipLabel(chosenCategories),
            isOn = chosenCategories.isNotEmpty(),
            onClick = onCategories,
        )
        FilterChip(name = "Monto", label = filter.amountsChipLabel(), isOn = filter.hasAmounts, onClick = onAmounts)
    }
}

@Composable
private fun FilterChip(name: String, label: String, isOn: Boolean, onClick: () -> Unit) {
    EmmChip(
        label = label,
        onClick = onClick,
        isSelected = isOn,
        hasListArrow = !isOn,
        spokenLabel = if (isOn) "$name: $label" else name,
    )
}
