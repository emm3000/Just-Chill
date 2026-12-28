package com.emm.justchill.core.backup

import com.emm.justchill.core.backup.shared.ioDispatcher
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.shared.backup.BackupRepository
import com.emm.justchill.core.domain.shared.backup.ImportStats
import com.emm.justchill.core.domain.shared.backup.LocalSnapshot
import com.emm.justchill.core.domain.shared.backup.SnapshotStore
import com.emm.justchill.core.domain.shared.error.DomainException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val exportJson = Json {
    prettyPrint = true
    encodeDefaults = true
}

class DefaultBackupRepository(private val store: SnapshotStore) : BackupRepository {

    override suspend fun exportToJson(exportedAt: Long, appVersion: String): String {
        val payload: ExportPayloadDto = store.export().toPayload(exportedAt, appVersion)
        return encodeAsDomainException { exportJson.encodeToString(payload) }
    }

    override suspend fun importFromJson(json: String): ImportStats {
        val snapshot: LocalSnapshot = withContext(ioDispatcher) { decodeBackupPayload(json).toLocalSnapshot() }
        return store.restore(snapshot)
    }

    override suspend fun latestLocalChangeAt(): Long? = store.latestLocalChangeAt()

    override fun observeLatestLocalChangeAt(): Flow<Long?> = store.observeLatestLocalChangeAt()
}

private fun LocalSnapshot.toPayload(exportedAt: Long, appVersion: String): ExportPayloadDto {
    val exportedCategories: List<CategoryDto> = categories.map { category -> category.toDto() }
    val liveCategoryIds: Set<String> = exportedCategories.mapTo(mutableSetOf()) { it.categoryId }

    val exportedTransactions: List<TransactionDto> = transactions.map { transaction ->
        val dto: TransactionDto = transaction.toDto()
        if (dto.categoryId != null && dto.categoryId !in liveCategoryIds) dto.copy(categoryId = null) else dto
    }

    val exportedRecurring: List<RecurringMovementDto> = recurringMovements.orEmpty().map { template ->
        val dto: RecurringMovementDto = template.toDto()
        if (dto.categoryId != null && dto.categoryId !in liveCategoryIds) dto.copy(categoryId = null) else dto
    }

    val exportedLoans: List<LoanDto> = loans.map { loan -> loan.toDto() }
    val liveLoanIds: Set<String> = exportedLoans.mapTo(mutableSetOf()) { it.loanId }

    return ExportPayloadDto(
        exportedAt = exportedAt,
        appVersion = appVersion,
        accounts = accounts.map { account -> account.toDto() },
        categories = exportedCategories,
        transactions = exportedTransactions,
        recurringMovements = exportedRecurring,
        loans = exportedLoans,
        loanPayments = loanPayments.map { payment -> payment.toDto() }.filter { it.loanId in liveLoanIds },
        monthlyLimits = monthlyLimits.orEmpty().map { limit -> limit.toDto() },
    )
}

private fun DecodedBackup.toLocalSnapshot(): LocalSnapshot {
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

internal inline fun <T> encodeAsDomainException(block: () -> T): T = try {
    block()
} catch (e: SerializationException) {
    throw DomainException.SerializationError(e)
}
