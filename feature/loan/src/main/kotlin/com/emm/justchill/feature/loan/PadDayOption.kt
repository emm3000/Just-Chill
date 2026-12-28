package com.emm.justchill.feature.loan

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday

internal fun dayOption(dateLabel: String, onClick: () -> Unit): PadOption = PadOption(
    label = dateLabel,
    spokenLabel = "Cuándo: ${dateLabel.replaceFirstChar(Char::lowercase)}",
    spokenAction = "Cambiar el día",
    icon = Icons.Rounded.CalendarToday,
    onClick = onClick,
)
