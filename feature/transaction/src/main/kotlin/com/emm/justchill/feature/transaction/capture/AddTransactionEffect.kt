package com.emm.justchill.feature.transaction.capture

import com.emm.justchill.core.presentation.mvi.UiEffect

sealed interface AddTransactionEffect : UiEffect {

    data class TransactionSaved(val movement: SavedMovement) : AddTransactionEffect
}
