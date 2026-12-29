package com.emm.justchill.core.backup

import com.emm.justchill.core.domain.shared.backup.DeleteAnswer
import com.emm.justchill.core.domain.shared.error.DomainException
import io.github.jan.supabase.auth.exception.SessionRequiredException
import io.github.jan.supabase.auth.exception.TokenExpiredException
import io.github.jan.supabase.exceptions.RestException

internal fun Exception.toDeleteAnswer(): DeleteAnswer {
    val origin: Throwable = (this as? DomainException)?.cause ?: this
    val isRefusal: Boolean = origin.stoppedTheRequestBeforeItLeft() || origin.isAnswerOfTheStorageServer()
    return if (isRefusal) DeleteAnswer.Refused else DeleteAnswer.NeverCame
}

private fun Throwable.stoppedTheRequestBeforeItLeft(): Boolean =
    this is TokenExpiredException || this is SessionRequiredException

private fun Throwable.isAnswerOfTheStorageServer(): Boolean =
    this is RestException && response.status.value !in STATUSES_OF_A_GATEWAY_WITHOUT_AN_ANSWER

private val STATUSES_OF_A_GATEWAY_WITHOUT_AN_ANSWER: Set<Int> = setOf(408, 502, 503, 504) + (520..524)
