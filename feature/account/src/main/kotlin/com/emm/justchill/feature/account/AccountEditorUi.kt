package com.emm.justchill.feature.account

import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.AccountType

internal const val ACCOUNT_NAME_MAX_LENGTH: Int = 30

data class AccountEditorUi(
    val stored: Account? = null,
    val name: String = stored?.name.orEmpty(),
    val type: AccountType = stored?.type ?: AccountType.Bank,
    val task: AccountEditorTask = AccountEditorTask.None,
    val problem: AccountEditorProblem? = null,
    val failureCount: Int = 0,
) {

    val isBusy: Boolean get() = task != AccountEditorTask.None

    val hasSomethingToSave: Boolean
        get() = stored == null || name.trim() != stored.name.trim() || type != stored.type

    fun withTypedName(typed: String): AccountEditorUi {
        val fits: Boolean = isShortEnoughAfter(name, typed)
        return if (fits) copy(name = typed, problem = null) else withProblem(AccountEditorProblem.NameTooLong)
    }

    fun canChangeName(from: String, to: String): Boolean = !isBusy && isShortEnoughAfter(from, to)

    fun withProblem(problem: AccountEditorProblem): AccountEditorUi =
        copy(task = AccountEditorTask.None, problem = problem, failureCount = failureCount + 1)
}

private fun isShortEnoughAfter(current: String, typed: String): Boolean =
    typed.length <= ACCOUNT_NAME_MAX_LENGTH || typed.length <= current.length
