package com.emm.justchill.feature.home.search.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.emm.justchill.core.ui.atoms.EmmSheet
import com.emm.justchill.core.ui.atoms.EmmTextField
import com.emm.justchill.core.ui.sheets.SheetTitle
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.feature.home.components.HalvesOrStack
import com.emm.justchill.feature.home.search.SearchIntent
import com.emm.justchill.feature.home.search.SearchIntent.SheetIntent
import com.emm.justchill.feature.home.search.TypedAmountRange

@Composable
internal fun AmountsSheet(range: TypedAmountRange, onIntent: (SearchIntent) -> Unit) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val onClose: () -> Unit = { onIntent(SheetIntent.SheetClosed) }

    EmmSheet(onDismissRequest = onClose) {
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
                    value = range.smallest.text,
                    onValueChange = { text: String -> onIntent(SheetIntent.SmallestAmountTyped(text)) },
                    placeholder = "Sin mínimo",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                    visualTransformation = CurrencyBeforeAmount,
                    modifier = Modifier.focusRequester(rememberFocusOnFirstOpen()),
                )
                EmmTextField(
                    label = "Hasta",
                    value = range.largest.text,
                    onValueChange = { text: String -> onIntent(SheetIntent.LargestAmountTyped(text)) },
                    placeholder = "Sin máximo",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { onClose() }),
                    visualTransformation = CurrencyBeforeAmount,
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
