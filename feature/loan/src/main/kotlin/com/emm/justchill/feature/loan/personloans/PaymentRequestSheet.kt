package com.emm.justchill.feature.loan.personloans

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.emm.justchill.core.ui.atoms.Block
import com.emm.justchill.core.ui.atoms.ButtonState
import com.emm.justchill.core.ui.atoms.EmmSheet
import com.emm.justchill.core.ui.atoms.EmmSheetScope
import com.emm.justchill.core.ui.atoms.EmmTextField
import com.emm.justchill.core.ui.atoms.MainButton
import com.emm.justchill.core.ui.atoms.QuietButton
import com.emm.justchill.core.ui.atoms.TypedText
import com.emm.justchill.core.ui.atoms.rememberTypedText
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.sheets.SheetTitle
import com.emm.justchill.core.ui.sheets.rememberFocusOnceTheSheetIsUp
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

private const val PAYMENT_REQUEST: String = "paymentRequest"

@Composable
internal fun PaymentRequestSheet(
    personName: String,
    text: String,
    isBeingChanged: Boolean,
    onIntent: (PersonLoansIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val inTheColumn: Modifier = Modifier.padding(horizontal = spacing.s5)
    val typedMessage: TypedText? = if (isBeingChanged) {
        rememberTypedText(
            recordId = PAYMENT_REQUEST,
            startingText = text,
            onTextChange = { typed: String -> onIntent(PersonLoansIntent.PaymentRequestTextChanged(typed)) },
        )
    } else {
        null
    }

    EmmSheet(onDismissRequest = { onIntent(PersonLoansIntent.PaymentRequestDismissed) }, modifier = modifier) {
        SheetTitle(text = "Pídele la plata a $personName")
        Text(
            text = "Tú eliges por dónde mandarlo. Nada sale sin que lo envíes.",
            style = LocalEmmType.current.bodyL,
            color = LocalEmmColors.current.textSecondary,
            modifier = inTheColumn,
        )
        RequestText(
            text = text,
            typedMessage = typedMessage,
            modifier = inTheColumn.weight(1f, fill = false).padding(top = spacing.s4),
        )
        MainButton(
            label = "Enviar por…",
            onClick = { onIntent(PersonLoansIntent.PaymentRequestSendClicked(typedMessage?.text)) },
            state = if (text.isBlank()) ButtonState.Disabled else ButtonState.Enabled,
            leading = { Icon(imageVector = Icons.Rounded.Share, contentDescription = null) },
            modifier = inTheColumn.padding(top = spacing.s4),
        )
        RequestActions(typedMessage = typedMessage, onIntent = onIntent)
    }
}

@Composable
private fun EmmSheetScope.RequestText(text: String, typedMessage: TypedText?, modifier: Modifier = Modifier) {
    if (typedMessage != null) {
        EmmTextField(
            label = "Mensaje",
            typed = typedMessage,
            isMultiline = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = modifier.focusRequester(rememberFocusOnceTheSheetIsUp()),
        )
    } else {
        Block(modifier = modifier) {
            Text(
                text = text,
                style = LocalEmmType.current.bodyL,
                color = LocalEmmColors.current.textPrimary,
                modifier = Modifier.verticalScroll(rememberScrollState()),
            )
        }
    }
}

@Composable
private fun RequestActions(typedMessage: TypedText?, onIntent: (PersonLoansIntent) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxWidth().padding(vertical = LocalEmmSpacing.current.s1),
    ) {
        if (typedMessage == null) {
            QuietButton(
                label = "Cambiar el texto",
                onClick = { onIntent(PersonLoansIntent.PaymentRequestChangeClicked) },
            )
        }
        QuietButton(
            label = "Copiar",
            onClick = { onIntent(PersonLoansIntent.PaymentRequestCopyClicked(typedMessage?.text)) },
        )
    }
}

@PreviewAtom
@Composable
private fun PaymentRequestSheetPreview() {
    EmmTheme {
        PaymentRequestSheet(
            personName = "Ana Torres",
            text = "Hola, Ana Torres. ¿Me puedes pagar los S/\u00A0245.00 cuando tengas? ¡Gracias!",
            isBeingChanged = false,
            onIntent = {},
        )
    }
}
