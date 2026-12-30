package com.emm.justchill.core.domain.shared.backup

interface BackupRepository {

    suspend fun exportToJson(exportedAt: Long, appVersion: String): String
}
