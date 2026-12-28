package com.emm.justchill.feature.profile

import com.emm.justchill.core.domain.transaction.TransactionsCsvScope

data class CsvExportFailureUi(val scope: TransactionsCsvScope, val isShown: Boolean)
