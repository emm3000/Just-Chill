package com.emm.justchill.core.backup

import com.emm.justchill.core.domain.loan.LoanDirection
import kotlinx.serialization.Serializable

internal const val BACKUP_BORROWED_LOANS_SINCE_VERSION: Int = 6

@Serializable
enum class LoanDirectionDto { Lent, Borrowed }

fun LoanDirection.toDto(): LoanDirectionDto = when (this) {
    LoanDirection.Lent -> LoanDirectionDto.Lent
    LoanDirection.Borrowed -> LoanDirectionDto.Borrowed
}

fun LoanDirectionDto.toEntity(): LoanDirection = when (this) {
    LoanDirectionDto.Lent -> LoanDirection.Lent
    LoanDirectionDto.Borrowed -> LoanDirection.Borrowed
}
