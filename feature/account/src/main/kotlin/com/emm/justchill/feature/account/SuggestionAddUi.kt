package com.emm.justchill.feature.account

import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.presentation.account.AccountSuggestion

data class SuggestionAddUi(
    val adding: Set<AccountSuggestion> = emptySet(),
    val tapped: Set<AccountSuggestion> = emptySet(),
    val unread: Set<AccountSuggestion> = emptySet(),
    val hasFailed: Boolean = false,
    val failureCount: Int = 0,
) {

    val isAllAdded: Boolean get() = adding.isEmpty() && !hasFailed

    fun started(suggestion: AccountSuggestion): SuggestionAddUi =
        copy(adding = adding + suggestion, tapped = tapped + suggestion, hasFailed = false)

    fun ended(suggestion: AccountSuggestion): SuggestionAddUi =
        copy(adding = adding - suggestion, unread = unread + suggestion)

    fun read(): SuggestionAddUi = copy(unread = emptySet())

    fun settled(): SuggestionAddUi = copy(tapped = adding)

    fun failed(suggestion: AccountSuggestion, error: DomainException): SuggestionAddUi {
        if (error.toEditorProblem() == AccountEditorProblem.NameTaken) return ended(suggestion)
        return copy(adding = adding - suggestion, hasFailed = true, failureCount = failureCount + 1)
    }
}
