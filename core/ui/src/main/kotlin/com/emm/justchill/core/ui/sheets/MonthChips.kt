package com.emm.justchill.core.ui.sheets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.presentation.format.monthChipLabel
import com.emm.justchill.core.presentation.format.monthYearLabel
import com.emm.justchill.core.ui.atoms.EmmChip
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmSpacing

@Composable
fun MonthChips(
    months: List<YearMonth>,
    chosen: YearMonth,
    currentMonth: YearMonth,
    onPick: (YearMonth) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val monthBeforeChosen: Int = (months.indexOf(chosen) - 1).coerceAtLeast(0)

    LazyRow(
        state = rememberLazyListState(initialFirstVisibleItemIndex = monthBeforeChosen),
        horizontalArrangement = Arrangement.spacedBy(spacing.s2),
        contentPadding = PaddingValues(horizontal = spacing.s5, vertical = spacing.s1),
        modifier = modifier,
    ) {
        items(items = months, key = YearMonth::startInclusiveDay) { month: YearMonth ->
            EmmChip(
                label = month.monthChipLabel(currentMonth),
                onClick = { onPick(month) },
                isSelected = month == chosen,
                spokenLabel = month.monthYearLabel(),
            )
        }
    }
}
