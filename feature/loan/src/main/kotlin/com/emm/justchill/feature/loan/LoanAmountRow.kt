package com.emm.justchill.feature.loan

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.presentation.format.formatCentsForDisplay
import com.emm.justchill.core.presentation.format.formatNeutral
import com.emm.justchill.core.ui.atoms.AmountTone
import com.emm.justchill.core.ui.atoms.FieldError
import com.emm.justchill.core.ui.atoms.LabeledAction
import com.emm.justchill.core.ui.atoms.PropertyRow
import com.emm.justchill.core.ui.atoms.PropertyValue
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing

@Composable
internal fun LoanAmountRow(amountDigits: String, error: String?, onClick: () -> Unit) {
    val tone: AmountTone = if (amountDigits.isEmpty()) AmountTone.Mute else AmountTone.Neutral

    Column {
        PropertyRow(
            icon = Icons.Outlined.Payments,
            label = "Monto",
            action = LabeledAction(label = "Cambiar monto", onClick = onClick),
        ) {
            PropertyValue(text = formatNeutral(formatCentsForDisplay(amountDigits)), tone = tone)
        }
        FieldError(message = error, modifier = Modifier.padding(horizontal = LocalEmmSpacing.current.s4))
    }
}

@PreviewAtom
@Composable
private fun LoanAmountRowPreview() {
    EmmTheme {
        Column(modifier = Modifier.background(LocalEmmColors.current.bg)) {
            LoanAmountRow(amountDigits = "", error = null, onClick = {})
            LoanAmountRow(amountDigits = "120000", error = "El abono supera lo que falta", onClick = {})
        }
    }
}
