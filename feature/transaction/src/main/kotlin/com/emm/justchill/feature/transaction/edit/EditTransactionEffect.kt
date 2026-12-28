package com.emm.justchill.feature.transaction.edit

import com.emm.justchill.core.presentation.mvi.UiEffect

sealed interface EditTransactionEffect : UiEffect {

    data object MovementSaved : EditTransactionEffect

    data class MovementDeleted(val movement: DeletedMovement) : EditTransactionEffect

    data object OpenSplit : EditTransactionEffect

    data object NavigateBack : EditTransactionEffect
}
