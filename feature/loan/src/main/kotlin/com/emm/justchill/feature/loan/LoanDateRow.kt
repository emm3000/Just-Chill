package com.emm.justchill.feature.loan

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.ui.atoms.LabeledAction
import com.emm.justchill.core.ui.atoms.PropertyRow
import com.emm.justchill.core.ui.atoms.PropertyValue
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors

@Composable
internal fun LoanDateRow(label: String, onClick: () -> Unit) {
    PropertyRow(
        icon = Icons.Outlined.CalendarToday,
        label = "Fecha",
        action = LabeledAction(label = "Cambiar fecha", onClick = onClick),
    ) {
        PropertyValue(text = label)
    }
}

@PreviewAtom
@Composable
private fun LoanDateRowPreview() {
    EmmTheme {
        Box(modifier = Modifier.background(LocalEmmColors.current.bg)) {
            LoanDateRow(label = "22 de agosto de 2026", onClick = {})
        }
    }
}
