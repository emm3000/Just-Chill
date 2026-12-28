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
import com.emm.justchill.core.ui.atoms.EmmTextField
import com.emm.justchill.core.ui.atoms.MainButton
import com.emm.justchill.core.ui.atoms.QuietButton
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.sheets.SheetTitle
import com.emm.justchill.core.ui.sheets.rememberFocusOnceTheWindowHasIt
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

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
            isBeingChanged = isBeingChanged,
            onTextChange = { typed -> onIntent(PersonLoansIntent.PaymentRequestTextChanged(typed)) },
            modifier = inTheColumn.weight(1f, fill = false).padding(top = spacing.s4),
        )
        MainButton(
            label = "Enviar por…",
            onClick = { onIntent(PersonLoansIntent.PaymentRequestSendClicked) },
            state = if (text.isBlank()) ButtonState.Disabled else ButtonState.Enabled,
            leading = { Icon(imageVector = Icons.Rounded.Share, contentDescription = null) },
            modifier = inTheColumn.padding(top = spacing.s4),
        )
        RequestActions(isBeingChanged = isBeingChanged, onIntent = onIntent)
    }
}

@Composable
private fun RequestText(
    text: String,
    isBeingChanged: Boolean,
    onTextChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (isBeingChanged) {
        EmmTextField(
            label = "Mensaje",
            value = text,
            onValueChange = onTextChange,
            isMultiline = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = modifier.focusRequester(rememberFocusOnceTheWindowHasIt()),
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
private fun RequestActions(isBeingChanged: Boolean, onIntent: (PersonLoansIntent) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxWidth().padding(vertical = LocalEmmSpacing.current.s1),
    ) {
        if (!isBeingChanged) {
            QuietButton(
                label = "Cambiar el texto",
                onClick = { onIntent(PersonLoansIntent.PaymentRequestChangeClicked) },
            )
        }
        QuietButton(label = "Copiar", onClick = { onIntent(PersonLoansIntent.PaymentRequestCopyClicked) })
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
