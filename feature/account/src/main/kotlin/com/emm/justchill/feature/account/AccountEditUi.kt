package com.emm.justchill.feature.account

import com.emm.justchill.core.domain.account.Account

data class AccountEditUi(
    val account: Account,
    val name: String = account.name,
    val isSaving: Boolean = false,
    val failureMessage: String? = null,
    val failureCount: Int = 0,
) {
    fun withFailure(message: String): AccountEditUi =
        copy(isSaving = false, failureMessage = message, failureCount = failureCount + 1)
}
