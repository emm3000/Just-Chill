package com.emm.justchill.feature.transaction.split

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.presentation.mvi.UiEffect

sealed interface SplitSpendEffect : UiEffect {

    data class SplitDone(val ownShare: Money, val loanCount: Int) : SplitSpendEffect

    data object SpendGone : SplitSpendEffect
}
