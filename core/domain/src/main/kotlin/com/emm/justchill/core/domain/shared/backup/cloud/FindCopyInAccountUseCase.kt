package com.emm.justchill.core.domain.shared.backup.cloud

import com.emm.justchill.core.domain.shared.backup.BackupMark
import com.emm.justchill.core.domain.shared.logging.DiagnosticsLogger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class FindCopyInAccountUseCase(
    private val cloudSnapshots: CloudSnapshots,
    private val copyOwnership: CopyOwnershipStore,
    private val logger: DiagnosticsLogger,
) {

    suspend operator fun invoke(userId: String, mark: BackupMark): CopyInAccount {
        val copies: List<Instant> = copiesOrNull(userId) ?: return CopyInAccount.NotKnown
        return CopyInAccount(
            isHeld = copies.any { takenAt: Instant -> takenAt.isCopyTakenAt(mark.snapshotTakenAt) },
            hasCopyOfAnotherPhone = copies.hasCopyFromAnotherPhone(
                settledUntil = copyOwnership.copiesSettledUntil(userId),
                unsettledUploads = copyOwnership.unsettledUploads(userId),
            ),
        )
    }

    @Suppress("TooGenericExceptionCaught")
    private suspend fun copiesOrNull(userId: String): List<Instant>? = try {
        withTimeoutOrNull(LONGEST_LOOK) { cloudSnapshots.newestFirst() }
            ?.filter { copy: CloudSnapshot -> copy.userId == userId }
            ?.map(CloudSnapshot::takenAt)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        logger.warn("could not list the copies of the account; the page claims nothing about the last one", e)
        null
    }
}

private val LONGEST_LOOK: Duration = 10.seconds
