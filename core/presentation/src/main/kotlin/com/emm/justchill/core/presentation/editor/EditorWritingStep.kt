package com.emm.justchill.core.presentation.editor

sealed interface EditorWritingStep<out F> {

    data object Idle : EditorWritingStep<Nothing>

    data class Running(val write: EditorWrite) : EditorWritingStep<Nothing>

    data class Failed<out F>(val failure: F) : EditorWritingStep<F>
}
