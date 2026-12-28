package com.emm.justchill.feature.profile

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.emm.justchill.core.presentation.theme.ThemeChoice
import com.emm.justchill.core.ui.atoms.EmmSheet
import com.emm.justchill.core.ui.atoms.LabeledAction
import com.emm.justchill.core.ui.atoms.RowEnd
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.sheets.SheetTitle
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmSpacing

@Composable
internal fun ThemeSheet(chosen: ThemeChoice, onChoose: (ThemeChoice) -> Unit, onDismiss: () -> Unit) {
    EmmSheet(onDismissRequest = onDismiss) {
        SheetTitle(text = "Tema")
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .selectableGroup()
                .padding(bottom = LocalEmmSpacing.current.s4),
        ) {
            ThemeChoice.entries.forEach { choice: ThemeChoice ->
                SettingsRow(
                    icon = choice.icon(),
                    title = choice.label(),
                    secondLine = choice.explanation(),
                    action = LabeledAction(label = "Elegir", onClick = { onChoose(choice) }),
                    end = RowEnd.Check(isSelected = choice == chosen),
                )
            }
        }
    }
}

private fun ThemeChoice.icon(): ImageVector = when (this) {
    ThemeChoice.Dark -> Icons.Rounded.DarkMode
    ThemeChoice.Light -> Icons.Rounded.LightMode
    ThemeChoice.Phone -> Icons.Rounded.Contrast
}

@PreviewAtom
@Composable
private fun ThemeSheetPreview() {
    EmmTheme {
        ThemeSheet(chosen = ThemeChoice.Dark, onChoose = {}, onDismiss = {})
    }
}
