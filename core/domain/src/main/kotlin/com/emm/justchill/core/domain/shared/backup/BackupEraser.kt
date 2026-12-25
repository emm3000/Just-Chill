package com.emm.justchill.core.domain.shared.backup

interface BackupEraser {

    suspend fun eraseOwnedBackups(userId: String)
}
