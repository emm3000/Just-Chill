package com.emm.justchill.feature.report.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.emm.justchill.core.ui.atoms.MonthChevron
import com.emm.justchill.core.ui.atoms.MonthChevronDirection
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.edgeGiveback

@Composable
fun MonthSteps(
    isCurrentMonth: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToday: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(start = spacing.s4 - spacing.edgeGiveback(spacing.s5), end = spacing.s4),
    ) {
        MonthChevron(direction = MonthChevronDirection.Previous, onClick = onPrevious)
        MonthChevron(direction = MonthChevronDirection.Next, onClick = onNext)
        Spacer(modifier = Modifier.weight(1f))
        if (!isCurrentMonth) {
            TodayPill(onClick = onToday)
        }
    }
}

@PreviewAtom
@Composable
private fun MonthStepsPreview() {
    EmmTheme {
        MonthSteps(
            isCurrentMonth = false,
            onPrevious = {},
            onNext = {},
            onToday = {},
            modifier = Modifier.background(LocalEmmColors.current.bg),
        )
    }
}
