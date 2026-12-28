package com.emm.justchill.core.domain.shared.backup

fun interface BackupRecordEraser {

    fun forget(userId: String)
}
