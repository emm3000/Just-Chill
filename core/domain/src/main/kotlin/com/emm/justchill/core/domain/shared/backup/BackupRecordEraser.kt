package com.emm.justchill.core.domain.shared.backup

interface BackupRecordEraser {

    fun forgetMark(userId: String)

    fun forget(userId: String)
}
