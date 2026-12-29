package com.emm.justchill.core.domain.shared.backup.cloud

import com.emm.justchill.core.domain.shared.backup.BackupMarkReader

class UndecidedCopies(
    private val backupMarkReader: BackupMarkReader,
    private val copyDecisions: CopyDecisionStore,
    private val cloudSnapshots: CloudSnapshots,
) {

    suspend fun isAnyFor(userId: String): Boolean {
        if (isDecided(userId)) return false
        val names: List<String> = cloudSnapshots.newestFirst().map(CloudSnapshot::fileName)
        val isAnyFromElsewhere: Boolean = !copyDecisions.namesWrittenHere(userId).containsAll(names)
        return isAnyFromElsewhere && !isDecided(userId)
    }

    private fun isDecided(userId: String): Boolean =
        backupMarkReader.mark(userId) != null || copyDecisions.hasKeptThisPhone(userId)
}
