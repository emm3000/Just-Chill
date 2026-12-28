package com.emm.justchill.feature.loan.personloans

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.ui.atoms.IconPlate
import com.emm.justchill.core.ui.atoms.LabeledAction
import com.emm.justchill.core.ui.atoms.ListRow
import com.emm.justchill.core.ui.atoms.RowEnd
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors

@Composable
internal fun OtherDirectionRow(row: OtherDirectionUi, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    ListRow(
        title = row.title,
        secondLine = row.dateLine,
        isSecondLineWhole = true,
        end = if (row.remaining == null) RowEnd.Chevron else RowEnd.Amount(row.remaining),
        lead = { IconPlate(icon = Icons.Rounded.SwapHoriz) },
        action = LabeledAction(label = "Ver esas deudas", onClick = onOpen),
        modifier = modifier,
    )
}

@PreviewAtom
@Composable
private fun OtherDirectionRowPreview() {
    EmmTheme {
        Column(modifier = Modifier.background(LocalEmmColors.current.bg)) {
            OtherDirectionRow(
                row = OtherDirectionUi("También le debes", "Desde el 14 de diciembre", "S/\u00A040.00"),
                onOpen = {},
            )
            OtherDirectionRow(
                row = OtherDirectionUi("Lo que le debías", "Terminaste de pagarle el 3 de noviembre", null),
                onOpen = {},
            )
        }
    }
}
