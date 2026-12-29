package com.emm.justchill.core.backup

import com.emm.justchill.core.domain.shared.backup.DeleteAnswer
import com.emm.justchill.core.domain.shared.error.DomainException
import io.github.jan.supabase.auth.exception.SessionRequiredException
import io.github.jan.supabase.auth.exception.TokenExpiredException
import io.github.jan.supabase.storage.StorageRestException

internal fun Exception.toDeleteAnswer(): DeleteAnswer {
    val origin: Throwable = (this as? DomainException)?.cause ?: this
    val isRefusal: Boolean = origin.stoppedTheRequestBeforeItLeft() || origin.cameBeforeTheCopyWasDeleted()
    return if (isRefusal) DeleteAnswer.Refused else DeleteAnswer.NeverCame
}

private fun Throwable.stoppedTheRequestBeforeItLeft(): Boolean =
    this is TokenExpiredException || this is SessionRequiredException

private fun Throwable.cameBeforeTheCopyWasDeleted(): Boolean = this is StorageRestException &&
    response.status.value.isRefusalStatus() &&
    statusCode.isRefusalStatus() &&
    code != CODE_OF_THE_FILE_STORE

private fun Int.isRefusalStatus(): Boolean = this in CLIENT_ERRORS && this != REQUEST_TIMEOUT

private val CLIENT_ERRORS: IntRange = 400..499

private const val REQUEST_TIMEOUT: Int = 408

private const val CODE_OF_THE_FILE_STORE: String = "S3Error"
