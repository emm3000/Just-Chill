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
    val loans: List<LoanV4Dto>,
    val loanPayments: List<LoanPaymentDto>,
)

@Serializable
data class LoanV4Dto(
    val loanId: String,
    val personName: String,
    val personKey: String,
    val principalCents: Long,
    val interestBps: Int,
    val totalDueCents: Long,
    val note: String,
    val lentAt: String,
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
    loans = loans.map(LoanV4Dto::toCurrent),
    loanPayments = loanPayments,
    monthlyLimits = emptyList(),
)

fun LoanV4Dto.toCurrent(): LoanDto = LoanDto(
    loanId = loanId,
    personName = personName,
    personKey = personKey,
    principalCents = principalCents,
    interestBps = interestBps,
    totalDueCents = totalDueCents,
    note = note,
    lentAt = lentAt,
    direction = LoanDirectionDto.Lent,
)
