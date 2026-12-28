package com.emm.justchill.core.ui.atoms

import androidx.compose.runtime.Immutable

sealed interface RowEnd {

    @Immutable
    data class Amount(val text: String, val tone: AmountTone = AmountTone.Neutral, val spokenText: String = text) :
        RowEnd

    data object Chevron : RowEnd
}
