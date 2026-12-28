package com.emm.justchill.feature.profile

import com.emm.justchill.core.domain.transaction.TransactionsCsvScope

data class CsvExportFailureUi(val scope: TransactionsCsvScope, val isShown: Boolean)

internal fun ProfileUiState.withDialog(dialog: ProfileDialog): ProfileUiState =
    copy(dialog = dialog, csvFailure = csvFailure?.takeUnless { failure -> failure.isShown })

internal fun ProfileUiState.withCsvFailure(scope: TransactionsCsvScope): ProfileUiState =
    copy(csvFailure = CsvExportFailureUi(scope, isShown = false))
