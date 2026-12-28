package com.emm.justchill.feature.home.search

import com.emm.justchill.core.domain.transaction.TransactionFilter
import com.emm.justchill.feature.home.ReadFailure

data class FailedSearch(val asked: TransactionFilter, val failure: ReadFailure)
