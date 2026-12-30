package com.emm.justchill.feature.profile

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import com.emm.justchill.core.ui.atoms.IconPlate
import com.emm.justchill.core.ui.atoms.LabeledAction
import com.emm.justchill.core.ui.atoms.ListRow
import com.emm.justchill.core.ui.atoms.RowEnd

@Composable
internal fun SettingsRow(
    icon: ImageVector,
    title: String,
    secondLine: String?,
    action: LabeledAction?,
    end: RowEnd = if (action == null) RowEnd.Bare else RowEnd.Chevron,
) {
    ListRow(
        title = title,
        secondLine = secondLine,
        isSecondLineWhole = true,
        end = end,
        lead = { IconPlate(icon = icon) },
        action = action,
    )
}
