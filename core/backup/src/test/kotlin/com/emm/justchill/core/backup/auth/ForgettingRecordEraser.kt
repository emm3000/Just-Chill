package com.emm.justchill.core.backup.auth

import com.emm.justchill.core.domain.shared.backup.BackupMetadataStore
import com.emm.justchill.core.domain.shared.backup.BackupRecordEraser

internal class ForgettingRecordEraser(private val metadata: BackupMetadataStore) : BackupRecordEraser {

    override fun forget(userId: String) = metadata.clear(userId)

    override fun forgetMark(userId: String) = metadata.clearMark(userId)
}
