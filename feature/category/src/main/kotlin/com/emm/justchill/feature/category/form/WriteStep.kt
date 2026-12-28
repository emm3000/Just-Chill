package com.emm.justchill.feature.category.form

sealed interface WriteStep {

    data object Idle : WriteStep

    data object Running : WriteStep

    data class Failed(val failure: CategoryWriteFailure) : WriteStep
}
