package com.emm.justchill.feature.transaction.edit

data class MovementWriting(val step: MovementWritingStep = MovementWritingStep.Idle, val failureCount: Int = 0) {

    val isRunning: Boolean get() = step is MovementWritingStep.Running

    val failure: MovementWriteFailure? get() = (step as? MovementWritingStep.Failed)?.failure

    fun isRunning(write: MovementWrite): Boolean = step == MovementWritingStep.Running(write)

    fun started(write: MovementWrite): MovementWriting = copy(step = MovementWritingStep.Running(write))

    fun failedWith(failure: MovementWriteFailure): MovementWriting =
        MovementWriting(step = MovementWritingStep.Failed(failure), failureCount = failureCount + 1)

    fun withoutFailure(): MovementWriting = copy(step = MovementWritingStep.Idle)
}
