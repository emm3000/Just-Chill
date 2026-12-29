package com.emm.justchill.feature.home.search.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.insert
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.emm.justchill.core.presentation.format.CURRENCY_PREFIX
import com.emm.justchill.core.ui.atoms.EmmSheet
import com.emm.justchill.core.ui.atoms.EmmTextField
import com.emm.justchill.core.ui.atoms.HalvesOrStack
import com.emm.justchill.core.ui.atoms.TypedText
import com.emm.justchill.core.ui.atoms.rememberTypedText
import com.emm.justchill.core.ui.sheets.SheetTitle
import com.emm.justchill.core.ui.sheets.rememberFocusOnceTheSheetIsUp
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.feature.home.search.SearchIntent
import com.emm.justchill.feature.home.search.SearchIntent.SheetIntent
import com.emm.justchill.feature.home.search.TypedAmountRange
import com.emm.justchill.feature.home.search.canBeAmount

private const val SMALLEST_AMOUNT: String = "smallestAmount"
private const val LARGEST_AMOUNT: String = "largestAmount"

private val currencyBeforeAmount: OutputTransformation = OutputTransformation {
    if (asCharSequence().isNotBlank()) insert(0, CURRENCY_PREFIX)
}

@Composable
internal fun AmountsSheet(range: TypedAmountRange, onIntent: (SearchIntent) -> Unit) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val smallest: TypedText = rememberTypedText(
        recordId = SMALLEST_AMOUNT,
        startingText = range.smallest.text,
        onTextChange = { text: String -> onIntent(SheetIntent.SmallestAmountTyped(text)) },
        canChange = ::canBeAmount,
        drawnText = CURRENCY_PREFIX,
    )
    val largest: TypedText = rememberTypedText(
        recordId = LARGEST_AMOUNT,
        startingText = range.largest.text,
        onTextChange = { text: String -> onIntent(SheetIntent.LargestAmountTyped(text)) },
        canChange = ::canBeAmount,
        drawnText = CURRENCY_PREFIX,
    )
    val onClose: () -> Unit = { onIntent(SheetIntent.AmountsClosed(smallest.text, largest.text)) }

    EmmSheet(onDismissRequest = onClose) {
        val focusOnceUp: FocusRequester = rememberFocusOnceTheSheetIsUp()
        SheetTitle(text = "Monto")
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.s5),
        ) {
            HalvesOrStack(columnGap = spacing.s2, rowGap = spacing.s4) {
                EmmTextField(
                    label = "Desde",
                    typed = smallest,
                    placeholder = "Sin\u00A0mínimo",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                    outputTransformation = currencyBeforeAmount,
                    modifier = Modifier.focusRequester(focusOnceUp),
                )
                EmmTextField(
                    label = "Hasta",
                    typed = largest,
                    placeholder = "Sin\u00A0máximo",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                    onKeyboardAction = { onClose() },
                    outputTransformation = currencyBeforeAmount,
                )
            }
        }
        SheetFoot(
            canClear = !range.isEmpty,
            onClear = { onIntent(SheetIntent.AmountsCleared) },
            onDone = onClose,
        )
    }
}
