package com.emm.justchill.feature.transaction.capture

import com.emm.justchill.core.domain.transaction.TransactionType

internal fun AddTransactionUiState.requestedOn(type: TransactionType): AddTransactionUiState = when (attempt) {
    SaveAttempt.Running -> this

    is SaveAttempt.Done -> emptiedOn(type)

    SaveAttempt.None, SaveAttempt.Failed, is SaveAttempt.AlreadyNoted, is SaveAttempt.Refused ->
        copy(transactionType = type)
}

private fun AddTransactionUiState.emptiedOn(type: TransactionType): AddTransactionUiState = AddTransactionUiState(
    today = today,
    transactionType = type,
    accountId = accountSelected?.accountId,
    catalog = catalog,
    isPreselectConsumed = true,
    isOnScreen = isOnScreen,
)

internal fun AddTransactionUiState.preselecting(request: AddTransactionIntent.OnPreselected): AddTransactionUiState =
    copy(
        isPreselectConsumed = true,
        transactionType = request.type ?: transactionType,
    )
