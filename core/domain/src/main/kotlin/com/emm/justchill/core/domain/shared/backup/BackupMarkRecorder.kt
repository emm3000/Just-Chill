package com.emm.justchill.core.domain.shared.backup

fun interface BackupMarkRecorder {

    fun record(userId: String, mark: BackupMark)
}
