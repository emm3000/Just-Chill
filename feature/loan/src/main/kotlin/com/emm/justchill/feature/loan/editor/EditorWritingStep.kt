package com.emm.justchill.feature.loan.editor

sealed interface EditorWritingStep {

    data object Idle : EditorWritingStep

    data class Running(val write: EditorWrite) : EditorWritingStep

    data class Failed(val failure: EditorWriteFailure) : EditorWritingStep
}
