package com.emm.justchill.feature.account

import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode
import com.emm.justchill.core.presentation.error.toUserMessage

sealed interface AccountEditorProblem {

    data object NameMissing : AccountEditorProblem

    data object NameTaken : AccountEditorProblem

    data object NameTooLong : AccountEditorProblem

    data class WriteFailed(val message: String) : AccountEditorProblem
}

internal fun DomainException.toEditorProblem(): AccountEditorProblem =
    when ((this as? DomainException.ValidationError)?.code) {
        ValidationCode.NameRequired -> AccountEditorProblem.NameMissing
        ValidationCode.AccountNameTaken -> AccountEditorProblem.NameTaken
        else -> AccountEditorProblem.WriteFailed(toUserMessage())
    }
