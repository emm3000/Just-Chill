package com.emm.justchill.feature.transaction.list

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.presentation.format.compactSoles
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmType
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmRadii
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType
import kotlinx.datetime.LocalDate

private const val AUTO_SIZE_MIN_DIVISOR: Int = 2

@Composable
internal fun CalendarCell(
    date: LocalDate?,
    month: CalendarMonth,
    isMonthNamed: Boolean,
    onOpen: (CalendarDayKey) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (date == null) {
        Box(modifier)
        return
    }
    val isToday: Boolean = date == month.today
    val day: CalendarDay? = month.days[date]
    when {
        day != null -> DayWithMovements(
            day = day,
            isToday = isToday,
            spokenSummary = day.spokenSummary(isMonthNamed),
            onClick = { onOpen(day.key) },
            modifier = modifier,
        )

        month.isStillToCome(date) -> DayStillToCome(date, modifier)

        else -> DayWithNothing(date, isToday, modifier)
    }
}

@Composable
private fun DayWithMovements(
    day: CalendarDay,
    isToday: Boolean,
    spokenSummary: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors: EmmColors = LocalEmmColors.current
    val interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }

    CellColumn(
        modifier = modifier
            .clip(LocalEmmRadii.current.rS)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                onClickLabel = "Ver movimientos",
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = spokenSummary },
    ) {
        DayNumber(date = day.movements.date, color = colors.textPrimary, isToday = isToday)
        day.spend?.let { spend: Money -> CellAmount(text = spend.compactSoles(), color = colors.textPrimary) }
        day.income?.let { income: Money -> CellAmount(text = "+${income.compactSoles()}", color = colors.success) }
    }
}

@Composable
private fun DayWithNothing(date: LocalDate, isToday: Boolean, modifier: Modifier = Modifier) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current

    CellColumn(modifier = modifier.clearAndSetSemantics {}) {
        DayNumber(date = date, color = colors.textSecondary, isToday = isToday)
        Box(
            Modifier
                .padding(top = spacing.s1)
                .size(spacing.s1)
                .background(colors.textSecondary, CircleShape),
        )
    }
}

@Composable
private fun DayStillToCome(date: LocalDate, modifier: Modifier = Modifier) {
    CellColumn(modifier = modifier.clearAndSetSemantics {}) {
        DayNumber(date = date, color = LocalEmmColors.current.textSecondary, isToday = false)
    }
}

@Composable
private fun CellColumn(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.heightIn(min = spacing.s16).padding(vertical = spacing.s1),
        content = content,
    )
}

@Composable
private fun DayNumber(date: LocalDate, color: Color, isToday: Boolean) {
    Text(
        text = date.day.toString(),
        style = LocalEmmType.current.labelL,
        color = color,
        textDecoration = if (isToday) TextDecoration.Underline else TextDecoration.None,
    )
}

@Composable
private fun CellAmount(text: String, color: Color) {
    val type: EmmType = LocalEmmType.current

    Text(
        text = text,
        style = type.amountS.copy(fontSize = type.caption.fontSize, lineHeight = type.caption.lineHeight),
        color = color,
        textAlign = TextAlign.Center,
        maxLines = 1,
        softWrap = false,
        autoSize = TextAutoSize.StepBased(
            minFontSize = type.caption.fontSize / AUTO_SIZE_MIN_DIVISOR,
            maxFontSize = type.caption.fontSize,
        ),
        modifier = Modifier.fillMaxWidth().padding(horizontal = LocalEmmSpacing.current.hairline * 2),
    )
}
