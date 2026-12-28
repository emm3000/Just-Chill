package com.emm.justchill.feature.home.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.presentation.format.compactSoles
import com.emm.justchill.core.ui.atoms.FocusRingStroke
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmRadii
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType
import com.emm.justchill.feature.home.MonthDayUi
import com.emm.justchill.feature.home.spokenDay
import kotlinx.datetime.LocalDate

@Composable
internal fun CalendarDay(date: LocalDate, noted: MonthDayUi?, today: LocalDate, onPick: () -> Unit) {
    val spoken: String = date.spokenDay(noted, today)

    if (noted == null) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize().semantics { contentDescription = spoken },
        ) {
            DayNumber(date = date, ink = LocalEmmColors.current.textSecondary)
        }
        return
    }

    NotedDay(date = date, spend = noted.spend, spoken = spoken, onPick = onPick)
}

@Composable
private fun NotedDay(date: LocalDate, spend: Money?, spoken: String, onPick: () -> Unit) {
    val colors: EmmColors = LocalEmmColors.current
    val shape: Shape = LocalEmmRadii.current.rTile
    val interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
    val isFocused: Boolean by interactionSource.collectIsFocusedAsState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClickLabel = "Ir a este día",
                role = Role.Button,
                onClick = onPick,
            )
            .semantics { contentDescription = spoken }
            .padding(LocalEmmSpacing.current.s1 / 2),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .clip(shape)
                .background(colors.surface1)
                .border(FocusRingStroke, if (isFocused) colors.accentInk else Color.Transparent, shape)
                .indication(interactionSource, ripple(color = colors.textPrimary)),
        ) {
            DayNumber(date = date, ink = colors.textPrimary)
            if (spend != null) DaySpend(spend)
        }
    }
}

@Composable
private fun DayNumber(date: LocalDate, ink: Color) {
    Text(
        text = date.day.toString(),
        style = LocalEmmType.current.titleM,
        color = ink,
        modifier = Modifier.semantics { hideFromAccessibility() },
    )
}

@Composable
private fun DaySpend(spend: Money) {
    Text(
        text = spend.compactSoles(),
        style = LocalEmmType.current.labelM,
        color = LocalEmmColors.current.textSecondary,
        maxLines = 1,
        softWrap = false,
        modifier = Modifier.semantics { hideFromAccessibility() },
    )
}
