package com.emm.justchill.core.domain.shared.backup

interface BackupRecordEraser {

    fun forget(userId: String)

    suspend fun forgetMarkUnlessRefused(userId: String, deleteCopy: suspend () -> DeleteAnswer): DeleteAnswer
}
