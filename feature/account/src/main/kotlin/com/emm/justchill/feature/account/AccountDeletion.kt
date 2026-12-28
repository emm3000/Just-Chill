package com.emm.justchill.feature.account

sealed interface AccountDeletion {

    data object Allowed : AccountDeletion

    data object RefusedToTheLast : AccountDeletion

    data class RefusedByMovements(val movementCount: Int) : AccountDeletion
}
