@file:Suppress("MatchingDeclarationName")

package com.emm.justchill.core.backup

import kotlinx.serialization.Serializable

@Serializable
data class ExportPayloadV4Dto(
    val schemaVersion: Int = BACKUP_SCHEMA_VERSION_V4,
    val exportedAt: Long,
    val appVersion: String,
    val accounts: List<AccountDto>,
    val categories: List<CategoryDto>,
    val transactions: List<TransactionDto>,
    val recurringMovements: List<RecurringMovementDto>,
    val loans: List<LoanDto>,
    val loanPayments: List<LoanPaymentDto>,
)

const val BACKUP_SCHEMA_VERSION_V4: Int = 4

fun ExportPayloadV4Dto.toCurrent(): ExportPayloadDto = ExportPayloadDto(
    schemaVersion = BACKUP_SCHEMA_VERSION,
    exportedAt = exportedAt,
    appVersion = appVersion,
    accounts = accounts,
    categories = categories,
    transactions = transactions,
    recurringMovements = recurringMovements,
    loans = loans,
    loanPayments = loanPayments,
    monthlyLimits = emptyList(),
)
