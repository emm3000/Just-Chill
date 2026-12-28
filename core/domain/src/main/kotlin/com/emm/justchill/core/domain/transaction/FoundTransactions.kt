package com.emm.justchill.core.domain.transaction

import kotlinx.datetime.LocalDate

data class FoundTransactions(val newest: List<TransactionWithCategory>, val newestLeftOutOn: LocalDate?)
