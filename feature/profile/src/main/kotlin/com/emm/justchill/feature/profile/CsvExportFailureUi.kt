package com.emm.justchill.feature.profile

data class CsvExportFailureUi(val isShown: Boolean)

internal fun ProfileUiState.withCsvFailure(): ProfileUiState = copy(csvFailure = CsvExportFailureUi(isShown = false))
