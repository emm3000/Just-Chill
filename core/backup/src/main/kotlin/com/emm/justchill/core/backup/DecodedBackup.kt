package com.emm.justchill.core.backup

import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.shared.backup.LocalSnapshot

data class DecodedBackup(val declaredVersion: Int, val payload: ExportPayloadDto, val rowsInFile: Int)

internal fun DecodedBackup.toLocalSnapshot(): LocalSnapshot {
    val hasRecurring: Boolean = declaredVersion >= BACKUP_RECURRING_SINCE_VERSION
    val hasMonthlyLimits: Boolean = declaredVersion >= BACKUP_MONTHLY_LIMITS_SINCE_VERSION
    return LocalSnapshot(
        accounts = payload.accounts.map(AccountDto::toEntity),
        categories = payload.categories.mapNotNull(CategoryDto::toEntityOrNull),
        transactions = payload.transactions.mapNotNull(TransactionDto::toEntityOrNull),
        recurringMovements = payload.recurringMovements.mapNotNull(RecurringMovementDto::toEntityOrNull)
            .takeIf { hasRecurring },
        loanDirections = loanDirectionsCarriedBy(declaredVersion),
        loans = payload.loans.mapNotNull(LoanDto::toEntityOrNull),
        loanPayments = payload.loanPayments.mapNotNull(LoanPaymentDto::toEntityOrNull),
        monthlyLimits = payload.monthlyLimits.mapNotNull(MonthlyLimitDto::toEntityOrNull)
            .takeIf { hasMonthlyLimits },
    )
}

private fun loanDirectionsCarriedBy(version: Int): Set<LoanDirection> = when {
    version >= BACKUP_BORROWED_LOANS_SINCE_VERSION -> setOf(LoanDirection.Lent, LoanDirection.Borrowed)
    version >= BACKUP_LOANS_SINCE_VERSION -> setOf(LoanDirection.Lent)
    else -> emptySet()
}
