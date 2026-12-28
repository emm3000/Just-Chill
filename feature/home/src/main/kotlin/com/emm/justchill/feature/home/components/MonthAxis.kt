package com.emm.justchill.feature.home.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.presentation.format.SpanishDateFormat
import com.emm.justchill.core.presentation.format.monthLabel
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmRadii
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType
import com.emm.justchill.feature.home.LineReference
import kotlinx.datetime.LocalDate

@Composable
internal fun MonthAxis(month: YearMonth, reference: LineReference, limitName: String?, modifier: Modifier = Modifier) {
    val dates: List<LocalDate> = month.dates()

    FlowRow(
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth().padding(horizontal = LocalEmmSpacing.current.s5),
    ) {
        AxisText(text = SpanishDateFormat.dayShortMonth(dates.first()))
        if (reference is LineReference.MonthBefore && reference.hasLine) {
            ReferenceKey(name = reference.month.monthLabel()) { MonthBeforeSample() }
        }
        if (limitName != null) ReferenceKey(name = limitName) { LimitSample() }
        AxisText(text = SpanishDateFormat.dayShortMonth(dates.last()))
    }
}

@Composable
private fun ReferenceKey(name: String, modifier: Modifier = Modifier, sample: @Composable () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(LocalEmmSpacing.current.s2),
        modifier = modifier,
    ) {
        sample()
        AxisText(text = name)
    }
}

@Composable
private fun MonthBeforeSample() {
    Box(
        modifier = Modifier
            .size(width = LocalEmmSpacing.current.s4, height = ReferenceThickness)
            .clip(LocalEmmRadii.current.rFull)
            .background(LocalEmmColors.current.borderFocus),
    )
}

@Composable
private fun LimitSample() {
    val ink: Color = LocalEmmColors.current.textSecondary
    Canvas(modifier = Modifier.size(width = LocalEmmSpacing.current.s6, height = LimitThickness)) {
        drawLimit(y = size.height / 2, color = ink)
    }
}

@Composable
private fun AxisText(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = LocalEmmType.current.caption,
        color = LocalEmmColors.current.textSecondary,
        maxLines = 1,
        softWrap = false,
        modifier = modifier,
    )
}
