package com.emm.justchill.feature.loan.editor

data class EditorWriting(val step: EditorWritingStep = EditorWritingStep.Idle, val failureCount: Int = 0) {

    val isRunning: Boolean get() = step is EditorWritingStep.Running

    val failure: EditorWriteFailure? get() = (step as? EditorWritingStep.Failed)?.failure

    fun isRunning(write: EditorWrite): Boolean = step == EditorWritingStep.Running(write)

    fun started(write: EditorWrite): EditorWriting = copy(step = EditorWritingStep.Running(write))

    fun failedWith(failure: EditorWriteFailure): EditorWriting =
        EditorWriting(step = EditorWritingStep.Failed(failure), failureCount = failureCount + 1)

    fun withoutFailure(): EditorWriting = copy(step = EditorWritingStep.Idle)
}
