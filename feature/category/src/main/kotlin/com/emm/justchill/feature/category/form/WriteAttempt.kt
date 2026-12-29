package com.emm.justchill.feature.category.form

data class WriteAttempt(val step: WriteStep = WriteStep.Idle, val failureCount: Int = 0) {

    val isRunning: Boolean get() = step == WriteStep.Running

    val failure: CategoryWriteFailure? get() = (step as? WriteStep.Failed)?.failure

    fun started(): WriteAttempt = copy(step = WriteStep.Running)

    fun failedWith(failure: CategoryWriteFailure): WriteAttempt =
        WriteAttempt(step = WriteStep.Failed(failure), failureCount = failureCount + 1)

    fun withoutFailure(): WriteAttempt = if (isRunning) this else copy(step = WriteStep.Idle)
}
