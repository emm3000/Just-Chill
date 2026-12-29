package com.emm.justchill.feature.loan

import androidx.compose.foundation.layout.padding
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
import com.emm.justchill.core.ui.atoms.TypedText
import com.emm.justchill.core.ui.atoms.rememberTypedText
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.sheets.SheetTitle
import com.emm.justchill.core.ui.sheets.rememberFocusOnceTheWindowHasIt
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmSpacing

private const val ABOVE_THE_LIMIT: String = "El interés llega hasta 100%"

@Composable
internal fun InterestSheet(
    recordId: String,
    interest: TypedInterest,
    isSaving: Boolean,
    onInterestChange: (String) -> Unit,
    onRefuse: (String) -> Unit,
    onClose: (String) -> Unit,
    rewriteCount: Int = 0,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val percent: TypedText = rememberTypedText(
        recordId = recordId,
        startingText = interest.text,
        onTextChange = onInterestChange,
        canChange = { from: String, to: String -> !isSaving && canChangeInterest(from, to) },
        onRefuse = onRefuse,
        rewriteCount = rewriteCount,
    )
    val closeWithThePercent: () -> Unit = { onClose(percent.text) }

    EmmSheet(onDismissRequest = closeWithThePercent) {
        SheetTitle(text = "Interés")
        EmmTextField(
            label = "Porcentaje sobre el monto",
            typed = percent,
            placeholder = "ej. 10",
            error = ABOVE_THE_LIMIT.takeIf { interest.isLastEditRefused },
            failureCount = interest.refusalCount,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
            onKeyboardAction = { closeWithThePercent() },
            modifier = Modifier
                .padding(horizontal = spacing.s5)
                .focusRequester(rememberFocusOnceTheWindowHasIt()),
        )
        MainButton(
            label = "Listo",
            onClick = closeWithThePercent,
            ground = MainButtonGround.TextPrimary,
            modifier = Modifier.padding(horizontal = spacing.s5).padding(top = spacing.s3, bottom = spacing.s4),
        )
    }
}

@PreviewAtom
@Composable
private fun InterestSheetPreview() {
    EmmTheme {
        InterestSheet(
            recordId = "",
            interest = TypedInterest("10"),
            isSaving = false,
            onInterestChange = {},
            onRefuse = {},
            onClose = {},
        )
    }
}
