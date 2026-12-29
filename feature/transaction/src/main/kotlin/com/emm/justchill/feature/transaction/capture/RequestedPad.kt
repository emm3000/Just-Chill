package com.emm.justchill.feature.transaction.capture

import com.emm.justchill.core.domain.transaction.TransactionType

internal fun AddTransactionUiState.requestedOn(type: TransactionType): AddTransactionUiState = when (attempt) {
    SaveAttempt.Running -> copy(requestedType = type)

    is SaveAttempt.Done -> emptiedOn(type)

    SaveAttempt.None, SaveAttempt.Failed, is SaveAttempt.AlreadyNoted, is SaveAttempt.Refused ->
        copy(transactionType = type)
}

internal fun AddTransactionUiState.emptiedOn(type: TransactionType): AddTransactionUiState = AddTransactionUiState(
    today = today,
    transactionType = type,
    accountId = accountSelected?.accountId,
    catalog = catalog,
    isPreselectConsumed = true,
    isOnScreen = isOnScreen,
)

internal fun AddTransactionUiState.unsaved(attempt: SaveAttempt): AddTransactionUiState =
    copy(attempt = attempt, transactionType = requestedType ?: transactionType, requestedType = null)

internal fun AddTransactionUiState.preselecting(request: AddTransactionIntent.OnPreselected): AddTransactionUiState =
    copy(
        isPreselectConsumed = true,
        transactionType = request.type ?: transactionType,
    )
