package com.emm.justchill.core.testing

import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.shared.backup.LocalSnapshot
import com.emm.justchill.core.domain.shared.backup.preview.CheckUntouchedLedgerUseCase
import com.emm.justchill.core.domain.shared.backup.preview.LedgerSeed
import com.emm.justchill.core.domain.shared.backup.preview.LedgerSeeds

val EMPTY_LEDGER: LocalSnapshot = LocalSnapshot(
    accounts = emptyList(),
    categories = emptyList(),
    transactions = emptyList(),
    recurringMovements = emptyList(),
    loanDirections = LoanDirection.entries.toSet(),
    loans = emptyList(),
    loanPayments = emptyList(),
    monthlyLimits = emptyList(),
)

fun touchedLedgerCheck(): CheckUntouchedLedgerUseCase =
    CheckUntouchedLedgerUseCase(FakeLiveLedger(EMPTY_LEDGER), LedgerSeeds(emptyList()))

fun untouchedLedgerCheck(): CheckUntouchedLedgerUseCase = CheckUntouchedLedgerUseCase(
    FakeLiveLedger(EMPTY_LEDGER),
    LedgerSeeds(listOf(LedgerSeed(accounts = emptySet(), categories = emptySet()))),
)
