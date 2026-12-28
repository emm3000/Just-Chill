package com.emm.justchill.feature.loan.addpayment

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.domain.loan.PaymentMethod
import com.emm.justchill.core.ui.atoms.EmmSheet
import com.emm.justchill.core.ui.atoms.IconPlate
import com.emm.justchill.core.ui.atoms.LabeledAction
import com.emm.justchill.core.ui.atoms.ListRow
import com.emm.justchill.core.ui.atoms.RowEnd
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.sheets.SheetTitle
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.feature.loan.label

@Composable
internal fun PaymentMethodSheet(
    selected: PaymentMethod,
    onSelect: (PaymentMethod) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    EmmSheet(onDismissRequest = onDismiss, modifier = modifier) {
        SheetTitle(text = "¿Cómo se pagó?")
        Column(modifier = Modifier.selectableGroup().padding(bottom = LocalEmmSpacing.current.s4)) {
            PaymentMethod.entries.forEach { method: PaymentMethod ->
                ListRow(
                    title = method.label,
                    end = RowEnd.Check(isSelected = method == selected),
                    lead = { IconPlate(icon = method.icon) },
                    action = LabeledAction(label = "Elegir") {
                        onSelect(method)
                        onDismiss()
                    },
                )
            }
        }
    }
}

@PreviewAtom
@Composable
private fun PaymentMethodSheetPreview() {
    EmmTheme {
        PaymentMethodSheet(selected = PaymentMethod.Cash, onSelect = {}, onDismiss = {})
    }
}
