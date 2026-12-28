package com.emm.justchill.feature.transaction.capture

data class AccountAdd(val progress: AccountAddProgress = AccountAddProgress.Idle, val failureCount: Int = 0) {

    fun started(): AccountAdd = copy(progress = AccountAddProgress.Adding)

    fun finished(): AccountAdd = copy(progress = AccountAddProgress.Idle)

    fun failed(): AccountAdd = AccountAdd(AccountAddProgress.Failed, failureCount + 1)

    fun withoutFailure(): AccountAdd = if (progress == AccountAddProgress.Failed) finished() else this
}
