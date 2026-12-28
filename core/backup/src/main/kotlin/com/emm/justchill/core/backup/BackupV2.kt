@file:Suppress("MatchingDeclarationName")

package com.emm.justchill.core.backup

import kotlinx.serialization.Serializable

@Serializable
data class ExportPayloadV2Dto(
    val schemaVersion: Int = BACKUP_SCHEMA_VERSION_V2,
    val exportedAt: Long,
    val appVersion: String,
    val accounts: List<AccountDto>,
    val categories: List<CategoryDto>,
    val transactions: List<TransactionDto>,
)

const val BACKUP_SCHEMA_VERSION_V2: Int = 2

fun ExportPayloadV2Dto.toCurrent(): ExportPayloadDto = ExportPayloadDto(
    schemaVersion = BACKUP_SCHEMA_VERSION,
    exportedAt = exportedAt,
    appVersion = appVersion,
    accounts = accounts,
    categories = categories,
    transactions = transactions,
    recurringMovements = emptyList(),
    loans = emptyList(),
    loanPayments = emptyList(),
    monthlyLimits = emptyList(),
)
