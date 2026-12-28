package com.emm.justchill.feature.loan.personloans

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.ui.atoms.ButtonPair
import com.emm.justchill.core.ui.atoms.ButtonState
import com.emm.justchill.core.ui.atoms.MainButton
import com.emm.justchill.core.ui.atoms.NeutralButton
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing

@Composable
internal fun PersonActions(
    direction: LoanDirection,
    canAskForMoney: Boolean,
    onAskForMoney: () -> Unit,
    onNotePayment: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (direction) {
        LoanDirection.Lent -> ButtonPair(
            first = {
                MainButton(
                    label = "Pedirle la plata",
                    onClick = onAskForMoney,
                    state = if (canAskForMoney) ButtonState.Enabled else ButtonState.Disabled,
                )
            },
            second = { NeutralButton(label = "Me pagó", onClick = onNotePayment) },
            modifier = modifier,
        )

        LoanDirection.Borrowed -> MainButton(
            label = "Ya le pagué",
            onClick = onNotePayment,
            modifier = modifier.fillMaxWidth(),
        )
    }
}

@PreviewAtom
@Composable
private fun PersonActionsPreview() {
    EmmTheme {
        Column(modifier = Modifier.background(LocalEmmColors.current.bg).padding(LocalEmmSpacing.current.s5)) {
            PersonActions(LoanDirection.Lent, canAskForMoney = true, onAskForMoney = {}, onNotePayment = {})
            PersonActions(LoanDirection.Borrowed, canAskForMoney = false, onAskForMoney = {}, onNotePayment = {})
        }
    }
}
