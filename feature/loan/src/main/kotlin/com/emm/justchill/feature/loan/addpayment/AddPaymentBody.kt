package com.emm.justchill.feature.loan.addpayment

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.ui.atoms.ButtonState
import com.emm.justchill.core.ui.atoms.Keypad
import com.emm.justchill.core.ui.atoms.MainButton
import com.emm.justchill.core.ui.atoms.ShortestKeypadHeight
import com.emm.justchill.core.ui.atoms.TypedAmountLine
import com.emm.justchill.core.ui.chips.ChipTextMeasurer
import com.emm.justchill.core.ui.chips.rememberChipTextMeasurer
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType
import com.emm.justchill.feature.loan.padLineHeight

private const val LINES_OF_DESTINATIONS: Int = 2

@Composable
internal fun AddPaymentBody(
    state: AddPaymentUiState,
    onIntent: (AddPaymentIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Column(modifier = modifier.padding(horizontal = spacing.s5)) {
        PaymentPad(state = state, onIntent = onIntent, modifier = Modifier.weight(1f))
        PaymentAttemptLine(state = state)
        MainButton(
            label = "Guardar el pago",
            onClick = { onIntent(AddPaymentIntent.OnSaveClicked) },
            state = state.saveButton,
            modifier = Modifier.padding(top = spacing.s1, bottom = spacing.s2),
        )
    }
}

private val AddPaymentUiState.saveButton: ButtonState
    get() = when {
        isSaving -> ButtonState.Busy
        savablePayment == null -> ButtonState.Disabled
        else -> ButtonState.Enabled
    }

@Composable
private fun PaymentPad(state: AddPaymentUiState, onIntent: (AddPaymentIntent) -> Unit, modifier: Modifier = Modifier) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val density: Density = LocalDensity.current

    BoxWithConstraints(modifier = modifier) {
        val room: AddPaymentRoom = addPaymentRoom(state)

        Column(modifier = Modifier.fillMaxSize()) {
            TypedAmountLine(
                typed = state.typed,
                modifier = Modifier.heightIn(max = with(density) { room.amountMaxHeight.toDp() }),
            )
            PaymentOutlookLine(outlook = state.outlook, direction = state.direction)
            AddPaymentOptionsRow(
                state = state,
                onRequestSheet = { sheet -> onIntent(AddPaymentIntent.OnSheetRequested(sheet)) },
                modifier = Modifier.padding(vertical = spacing.s1),
            )
            PaymentDestinations(
                destinations = state.payment?.destinationWords(state.today).orEmpty(),
                modifier = Modifier.weight(1f),
            )
            if (state.balance != Money.Zero) {
                PaymentShortcuts(
                    balance = state.balance,
                    half = state.half,
                    onWholeBalance = { onIntent(AddPaymentIntent.OnWholeBalancePicked) },
                    onHalf = { onIntent(AddPaymentIntent.OnHalfPicked) },
                    modifier = Modifier.padding(vertical = spacing.s1),
                )
            }
            Keypad(
                onKey = { key -> onIntent(AddPaymentIntent.OnKeyPressed(key)) },
                isEnabled = !state.isSaving,
                modifier = Modifier.heightIn(max = with(density) { room.keypadMaxHeight.toDp() }),
            )
        }
    }
}

@Composable
private fun BoxWithConstraintsScope.addPaymentRoom(state: AddPaymentUiState): AddPaymentRoom {
    val text: ChipTextMeasurer = rememberChipTextMeasurer()
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val outlookHeight: Dp = padLineHeight()
    val destinationLine: TextUnit = LocalEmmType.current.bodyM.lineHeight

    return with(LocalDensity.current) {
        val chipRows: Int = text.heightOf(state.dateLabel, constraints.maxWidth, drawingSize = null) * 2
        val gaps: Int = spacing.s1.roundToPx() * 4
        val destinations: Int = destinationLine.roundToPx() * LINES_OF_DESTINATIONS
        AddPaymentRoom(
            spareHeight = constraints.maxHeight - outlookHeight.roundToPx() - chipRows - gaps - destinations,
            amountMinHeight = spacing.s10.roundToPx(),
            keypadMinHeight = ShortestKeypadHeight.roundToPx(),
        )
    }
}

@PreviewAtom
@Composable
private fun AddPaymentBodyPreview() {
    EmmTheme {
        AddPaymentBody(state = populatedAddPaymentState(), onIntent = {})
    }
}
