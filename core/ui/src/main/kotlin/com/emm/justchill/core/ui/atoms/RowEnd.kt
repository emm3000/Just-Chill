package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

sealed interface RowEnd {

    @Immutable
    data class Amount(val text: String, val tone: AmountTone = AmountTone.Neutral, val spokenText: String = text) :
        RowEnd

    data object Chevron : RowEnd

    @Immutable
    data class Check(val isSelected: Boolean) : RowEnd

    @Immutable
    class Controls(val edgeGiveback: Dp = 0.dp, val content: @Composable RowScope.() -> Unit) : RowEnd

    data object Bare : RowEnd
}
