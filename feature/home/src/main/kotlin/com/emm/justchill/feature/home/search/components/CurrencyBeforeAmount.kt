package com.emm.justchill.feature.home.search.components

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import com.emm.justchill.core.presentation.format.CURRENCY_PREFIX

internal object CurrencyBeforeAmount : VisualTransformation {

    override fun filter(text: AnnotatedString): TransformedText {
        if (text.isEmpty()) return TransformedText(text, OffsetMapping.Identity)

        return TransformedText(AnnotatedString(CURRENCY_PREFIX) + text, AfterCurrency(text.length))
    }
}

private class AfterCurrency(private val typedLength: Int) : OffsetMapping {

    override fun originalToTransformed(offset: Int): Int = offset + CURRENCY_PREFIX.length

    override fun transformedToOriginal(offset: Int): Int = (offset - CURRENCY_PREFIX.length).coerceIn(0, typedLength)
}
