package com.emm.justchill.feature.transaction.split

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.presentation.mvi.UiEffect

sealed interface SplitSpendEffect : UiEffect {

    data class SplitSaved(val original: Money, val lent: Money) : SplitSpendEffect

    data object SpendGone : SplitSpendEffect

    data object NavigateBack : SplitSpendEffect
}
