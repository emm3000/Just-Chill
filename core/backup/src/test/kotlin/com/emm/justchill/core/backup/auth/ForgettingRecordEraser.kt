package com.emm.justchill.core.backup.auth

import com.emm.justchill.core.domain.shared.backup.BackupMetadataStore
import com.emm.justchill.core.domain.shared.backup.BackupRecordEraser
import com.emm.justchill.core.domain.shared.backup.DeleteAnswer

internal class ForgettingRecordEraser(private val metadata: BackupMetadataStore) : BackupRecordEraser {

    override fun forget(userId: String) = metadata.clear(userId)

    override suspend fun forgetMarkUnlessRefused(
        userId: String,
        deleteCopy: suspend () -> DeleteAnswer,
    ): DeleteAnswer {
        val answer: DeleteAnswer = deleteCopy()
        if (answer != DeleteAnswer.Refused) metadata.clearMark(userId)
        return answer
    }
}
