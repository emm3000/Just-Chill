package com.emm.justchill.shell

internal data class UndoNoticeState(
    val notice: UndoNotice,
    val isUndoing: Boolean = false,
    val hasUndoFailed: Boolean = false,
)
