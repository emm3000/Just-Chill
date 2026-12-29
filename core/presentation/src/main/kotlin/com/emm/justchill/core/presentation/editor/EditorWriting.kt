package com.emm.justchill.core.presentation.editor

data class EditorWriting<F : Any>(val step: EditorWritingStep<F> = EditorWritingStep.Idle, val failureCount: Int = 0) {

    val isRunning: Boolean get() = step is EditorWritingStep.Running

    val failure: F? get() = (step as? EditorWritingStep.Failed<F>)?.failure

    fun isRunning(write: EditorWrite): Boolean = step == EditorWritingStep.Running(write)

    fun started(write: EditorWrite): EditorWriting<F> = copy(step = EditorWritingStep.Running(write))

    fun failedWith(failure: F): EditorWriting<F> =
        EditorWriting(step = EditorWritingStep.Failed(failure), failureCount = failureCount + 1)

    fun withoutFailure(): EditorWriting<F> = if (isRunning) this else copy(step = EditorWritingStep.Idle)
}
