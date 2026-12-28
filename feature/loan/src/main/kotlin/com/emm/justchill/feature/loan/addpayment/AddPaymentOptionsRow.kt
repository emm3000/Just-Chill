package com.emm.justchill.feature.loan.addpayment

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.domain.loan.PaymentMethod
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.feature.loan.PadOption
import com.emm.justchill.feature.loan.PadOptionsRow
import com.emm.justchill.feature.loan.dayOption
import com.emm.justchill.feature.loan.icon
import com.emm.justchill.feature.loan.label
import com.emm.justchill.feature.loan.noteOption

@Composable
internal fun AddPaymentOptionsRow(
    state: AddPaymentUiState,
    onRequestSheet: (AddPaymentSheet) -> Unit,
    modifier: Modifier = Modifier,
) {
    PadOptionsRow(
        options = listOf(
            methodOption(state.method, onClick = { onRequestSheet(AddPaymentSheet.Method) }),
            dayOption(state.dateLabel, onClick = { onRequestSheet(AddPaymentSheet.Day) }),
            noteOption(state.note, onClick = { onRequestSheet(AddPaymentSheet.Note) }),
        ),
        modifier = modifier,
    )
}

private fun methodOption(method: PaymentMethod, onClick: () -> Unit): PadOption = PadOption(
    label = method.label,
    spokenLabel = "Cómo: ${method.label}",
    spokenAction = "Cambiar cómo se pagó",
    icon = method.icon,
    onClick = onClick,
)

@PreviewAtom
@Composable
private fun AddPaymentOptionsRowPreview() {
    EmmTheme {
        AddPaymentOptionsRow(state = populatedAddPaymentState(), onRequestSheet = {})
    }
}
