package com.emm.justchill.core.ui.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import com.emm.justchill.core.presentation.format.SpanishDateFormat
import com.emm.justchill.core.ui.atoms.FocusRingStroke
import com.emm.justchill.core.ui.atoms.TileSize
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmRadii
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber

@Composable
internal fun DayCell(date: LocalDate, today: LocalDate, isChosen: Boolean, onClick: () -> Unit) {
    val colors: EmmColors = LocalEmmColors.current
    val shape: Shape = LocalEmmRadii.current.rTile
    val interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
    val isFocused: Boolean by interactionSource.collectIsFocusedAsState()
    val isStillToCome: Boolean = date > today
    val ink: Color = colors.dayInk(isChosen, isStillToCome)

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .height(LocalEmmSpacing.current.s12)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = !isStillToCome,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics {
                contentDescription = date.spoken(today)
                selected = isChosen
            },
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(TileSize)
                .clip(shape)
                .background(colors.dayGround(isChosen, isStillToCome))
                .border(FocusRingStroke, if (isFocused) colors.accentInk else Color.Transparent, shape)
                .indication(interactionSource, ripple(color = ink)),
        ) {
            Text(
                text = date.day.toString(),
                style = LocalEmmType.current.titleM,
                color = ink,
                modifier = Modifier.semantics { hideFromAccessibility() },
            )
        }
    }
}

private fun EmmColors.dayGround(isChosen: Boolean, isStillToCome: Boolean): Color = when {
    isChosen -> textPrimary
    isStillToCome -> Color.Transparent
    else -> surface1
}

private fun EmmColors.dayInk(isChosen: Boolean, isStillToCome: Boolean): Color = when {
    isChosen -> bg
    isStillToCome -> textSecondary
    else -> textPrimary
}

private fun LocalDate.spoken(today: LocalDate): String {
    val weekday: String = SpanishDateFormat.fullWeekday(dayOfWeek.isoDayNumber)
    val words: String = "$weekday $day de ${SpanishDateFormat.fullMonth(month)}"
    return if (this == today) "Hoy, $words" else words
}
