package com.emm.justchill.feature.report.components

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.presentation.format.monthYearLabel
import com.emm.justchill.core.ui.atoms.EmmSheet
import com.emm.justchill.core.ui.sheets.MonthChips
import com.emm.justchill.core.ui.sheets.SheetTitle
import com.emm.justchill.core.ui.theme.LocalEmmSpacing

@Composable
internal fun ReportMonthSheet(
    months: List<YearMonth>,
    chosen: YearMonth,
    currentMonth: YearMonth,
    onPick: (YearMonth) -> Unit,
    onDismiss: () -> Unit,
) {
    EmmSheet(onDismissRequest = onDismiss) {
        SheetTitle(text = chosen.monthYearLabel())
        MonthChips(
            months = months,
            chosen = chosen,
            currentMonth = currentMonth,
            onPick = { month: YearMonth ->
                onPick(month)
                onDismiss()
            },
            modifier = Modifier.padding(bottom = LocalEmmSpacing.current.s4),
        )
    }
}
