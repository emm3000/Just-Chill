package com.emm.justchill.core.domain.shared.backup

interface BackupRecordEraser {

    fun forget(userId: String)

    fun forgetMark(userId: String)
}
