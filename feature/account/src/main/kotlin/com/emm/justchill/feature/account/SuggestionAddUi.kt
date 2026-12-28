package com.emm.justchill.feature.account

import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.presentation.error.toUserMessage

data class SuggestionAddUi(val isAdding: Boolean = false, val failure: String? = null, val failureCount: Int = 0) {

    fun afterFailure(error: DomainException): SuggestionAddUi {
        if (error.toEditorProblem() == AccountEditorProblem.NameTaken) return copy(isAdding = false)
        return copy(isAdding = false, failure = error.toUserMessage(), failureCount = failureCount + 1)
    }
}
