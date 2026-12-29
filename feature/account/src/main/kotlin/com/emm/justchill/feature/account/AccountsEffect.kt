package com.emm.justchill.feature.account

import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.presentation.mvi.UiEffect

sealed interface AccountsEffect : UiEffect {

    data class AccountAdded(val accountId: AccountId) : AccountsEffect
}
