package com.emm.justchill.feature.loan.addloan

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.emm.justchill.core.ui.atoms.EmmSheet
import com.emm.justchill.core.ui.atoms.EmmTextField
import com.emm.justchill.core.ui.atoms.MainButton
import com.emm.justchill.core.ui.atoms.MainButtonGround
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.sheets.SheetTitle
import com.emm.justchill.core.ui.sheets.rememberFocusOnceTheWindowHasIt
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmSpacing

private const val ABOVE_THE_LIMIT: String = "El interés llega hasta 100%"

@Composable
internal fun InterestSheet(interest: TypedInterest, onInterestChange: (String) -> Unit, onDismiss: () -> Unit) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    EmmSheet(onDismissRequest = onDismiss) {
        SheetTitle(text = "Interés")
        EmmTextField(
            label = "Porcentaje sobre el monto",
            value = interest.text,
            onValueChange = onInterestChange,
            placeholder = "ej. 10",
            error = ABOVE_THE_LIMIT.takeIf { interest.isLastEditRefused },
            failureCount = interest.refusalCount,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onDismiss() }),
            modifier = Modifier
                .padding(horizontal = spacing.s5)
                .focusRequester(rememberFocusOnceTheWindowHasIt()),
        )
        MainButton(
            label = "Listo",
            onClick = onDismiss,
            ground = MainButtonGround.TextPrimary,
            modifier = Modifier.padding(horizontal = spacing.s5).padding(top = spacing.s3, bottom = spacing.s4),
        )
    }
}

@PreviewAtom
@Composable
private fun InterestSheetPreview() {
    EmmTheme {
        InterestSheet(interest = TypedInterest("10"), onInterestChange = {}, onDismiss = {})
    }
}
