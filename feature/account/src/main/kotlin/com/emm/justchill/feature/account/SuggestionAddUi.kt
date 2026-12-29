package com.emm.justchill.feature.account

import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.presentation.account.AccountSuggestion
import com.emm.justchill.core.presentation.error.toUserMessage

data class SuggestionAddUi(
    val adding: Set<AccountSuggestion> = emptySet(),
    val failure: String? = null,
    val failureCount: Int = 0,
) {

    val isAllAdded: Boolean get() = adding.isEmpty() && failure == null

    fun started(suggestion: AccountSuggestion): SuggestionAddUi = copy(adding = adding + suggestion, failure = null)

    fun ended(suggestion: AccountSuggestion): SuggestionAddUi = copy(adding = adding - suggestion)

    fun failed(suggestion: AccountSuggestion, error: DomainException): SuggestionAddUi {
        if (error.toEditorProblem() == AccountEditorProblem.NameTaken) return ended(suggestion)
        return ended(suggestion).copy(failure = error.toUserMessage(), failureCount = failureCount + 1)
    }
}
