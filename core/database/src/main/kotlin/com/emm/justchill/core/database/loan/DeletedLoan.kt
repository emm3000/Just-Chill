package com.emm.justchill.core.database.loan

import com.emm.justchill.core.database.Loans

internal data class DeletedLoan(val loan: Loans, val paymentIdsDeletedWithIt: List<String>, val ledgerStamp: Long)
