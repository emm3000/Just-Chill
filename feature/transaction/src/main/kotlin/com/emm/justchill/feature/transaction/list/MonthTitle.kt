package com.emm.justchill.feature.transaction.list

import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import com.emm.justchill.core.ui.atoms.LabeledAction
import com.emm.justchill.core.ui.atoms.PageHeader
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing

@Composable
internal fun MonthTitle(
    state: SeeTransactionsUiState,
    onIntent: (SeeTransactionsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pickMonth = LabeledAction(
        label = "Cambiar de mes",
        onClick = { onIntent(SeeTransactionsIntent.ScreenChromeIntent.OnMonthPickerRequested) },
    )

    PageHeader(
        title = state.monthTitle,
        titleAction = pickMonth.takeIf { state.canChangeMonth },
        column = LocalEmmSpacing.current.s6,
        modifier = modifier.background(LocalEmmColors.current.bg).hidesRowsBehindFromTaps(),
        actions = { SearchAndFilterActions(state.isCategoryOrAmountFilterActive, onIntent) },
    )
}

private fun Modifier.hidesRowsBehindFromTaps(): Modifier = pointerInput(Unit) {}
