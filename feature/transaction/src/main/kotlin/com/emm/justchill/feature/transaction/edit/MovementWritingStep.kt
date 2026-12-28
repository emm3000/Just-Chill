package com.emm.justchill.feature.transaction.edit

sealed interface MovementWritingStep {

    data object Idle : MovementWritingStep

    data class Running(val write: MovementWrite) : MovementWritingStep

    data class Failed(val failure: MovementWriteFailure) : MovementWritingStep
}
