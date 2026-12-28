@file:Suppress("MatchingDeclarationName")

package com.emm.justchill.core.backup

import kotlinx.serialization.Serializable

@Serializable
data class ExportPayloadV5Dto(
    val schemaVersion: Int = BACKUP_SCHEMA_VERSION_V5,
    val exportedAt: Long,
    val appVersion: String,
    val accounts: List<AccountDto>,
    val categories: List<CategoryDto>,
    val transactions: List<TransactionDto>,
    val recurringMovements: List<RecurringMovementDto>,
    val loans: List<LoanV4Dto>,
    val loanPayments: List<LoanPaymentDto>,
    val monthlyLimits: List<MonthlyLimitDto>,
)

const val BACKUP_SCHEMA_VERSION_V5: Int = 5

fun ExportPayloadV5Dto.toCurrent(): ExportPayloadDto = ExportPayloadDto(
    schemaVersion = BACKUP_SCHEMA_VERSION,
    exportedAt = exportedAt,
    appVersion = appVersion,
    accounts = accounts,
    categories = categories,
    transactions = transactions,
    recurringMovements = recurringMovements,
    loans = loans.map(LoanV4Dto::toCurrent),
    loanPayments = loanPayments,
    monthlyLimits = monthlyLimits,
)
