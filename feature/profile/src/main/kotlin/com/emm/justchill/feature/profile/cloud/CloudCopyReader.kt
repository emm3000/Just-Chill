package com.emm.justchill.feature.profile.cloud

import com.emm.justchill.core.domain.auth.GetSessionStatusUseCase
import com.emm.justchill.core.domain.auth.SessionStatus
import com.emm.justchill.core.domain.shared.backup.BackupController
import com.emm.justchill.core.domain.shared.backup.BackupHealth
import com.emm.justchill.core.domain.shared.backup.BackupMark
import com.emm.justchill.core.domain.shared.backup.BackupRepository
import com.emm.justchill.core.domain.shared.backup.GetBackupStalenessUseCase
import com.emm.justchill.core.domain.shared.backup.cloud.CopyInAccount
import com.emm.justchill.core.domain.shared.backup.cloud.FindCopyInAccountUseCase
import com.emm.justchill.core.domain.shared.backup.preview.CheckUntouchedLedgerUseCase
import com.emm.justchill.core.domain.shared.logging.DiagnosticsLogger
import com.emm.justchill.core.domain.time.TodayFlow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.flow.update
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

class CloudCopyReader(
    private val getSessionStatus: GetSessionStatusUseCase,
    private val backupController: BackupController,
    private val backupRepository: BackupRepository,
    private val getBackupStaleness: GetBackupStalenessUseCase,
    private val isLedgerUntouched: CheckUntouchedLedgerUseCase,
    private val findCopyInAccount: FindCopyInAccountUseCase,
    private val todayFlow: TodayFlow,
    private val timeZone: TimeZone,
    private val logger: DiagnosticsLogger,
) {
    private val rereads: MutableStateFlow<Int> = MutableStateFlow(0)
    private val visits: MutableStateFlow<Int> = MutableStateFlow(0)

    fun readAgain() {
        rereads.update { count: Int -> count + 1 }
    }

    fun onPageShown() {
        visits.update { count: Int -> count + 1 }
    }

    operator fun invoke(): Flow<CloudCopyStatus> = rereads.flatMapLatest {
        flow {
            emit(CloudCopyStatus.Loading)
            emitAll(read())
        }
    }.distinctUntilChanged()

    private fun read(): Flow<CloudCopyStatus> = combine(
        getSessionStatus(),
        backupController.health,
        backupController.isBackingUp,
        todayAtEveryLocalChange(),
        copyFound(),
        ::statusOf,
    )

    private fun copyFound(): Flow<CopyFound?> = combine(
        getSessionStatus(),
        backupController.health,
        visits,
    ) { session: SessionStatus, health: BackupHealth, visit: Int -> copyToFind(session, health, visit) }
        .distinctUntilChanged()
        .transformLatest { copy: CopyToFind? ->
            emit(null)
            if (copy != null) emit(CopyFound(copy.mark, findCopyInAccount(copy.userId, copy.mark)))
        }

    private fun todayAtEveryLocalChange(): Flow<LocalDate> = combine(
        backupRepository.observeLatestLocalChangeAt().unobservedOnFailure(),
        todayFlow(),
    ) { _: Long?, today: LocalDate -> today }

    private suspend fun statusOf(
        session: SessionStatus,
        health: BackupHealth,
        isUploading: Boolean,
        today: LocalDate,
        found: CopyFound?,
    ): CloudCopyStatus = when {
        session == SessionStatus.Initializing -> CloudCopyStatus.Loading
        session == SessionStatus.NotAuthenticated -> CloudCopyStatus.NeedsAccount
        !health.canUploadToDestination -> CloudCopyStatus.ConsentPending
        health.isAwaitingCopyDecision -> CloudCopyStatus.AwaitingDecision
        isUploading -> CloudCopyStatus.Uploading
        health.mark != null && health.mark != found?.mark -> CloudCopyStatus.Loading
        else -> statusOfTheLastCopy(health, today, found?.place ?: CopyInAccount.NotKnown)
    }

    @Suppress("TooGenericExceptionCaught")
    private suspend fun statusOfTheLastCopy(
        health: BackupHealth,
        today: LocalDate,
        place: CopyInAccount,
    ): CloudCopyStatus {
        val mark: BackupMark? = health.mark
        return try {
            val isUntouched: Boolean = isLedgerUntouched()
            if (mark == null) health.withNoRecord(isUntouched) else health.withRecord(mark, isUntouched, today, place)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logger.warn(
                "could not read the ledger to say how the cloud copy is; the last mark is $mark, and the status " +
                    "claims no health it could not determine",
                e,
            )
            val earlier: EarlierCopy = if (mark == null) EarlierCopy.NoRecord else EarlierCopy.Unread
            if (health.isFailing()) {
                CloudCopyStatus.Failed(health.lastFailureReason, earlier)
            } else {
                CloudCopyStatus.Unreadable
            }
        }
    }

    private fun BackupHealth.withNoRecord(isUntouched: Boolean): CloudCopyStatus = when {
        isUntouched -> CloudCopyStatus.NothingToCopy
        isFailing() -> CloudCopyStatus.Failed(lastFailureReason, EarlierCopy.NoRecord)
        else -> CloudCopyStatus.NotMadeYet
    }

    private suspend fun BackupHealth.withRecord(
        mark: BackupMark,
        isUntouched: Boolean,
        today: LocalDate,
        place: CopyInAccount,
    ): CloudCopyStatus {
        val moment = CopyMoment(
            takenAt = Instant.fromEpochMilliseconds(mark.snapshotTakenAt).toLocalDateTime(timeZone),
            today = today,
        )
        val isStale: Boolean = getBackupStaleness(mark).isStale
        val isTaken: Boolean = !place.isHeld && place.hasCopyOfAnotherPhone && !mark.wasBroughtBack()
        return when {
            isFailing() && !isUntouched ->
                CloudCopyStatus.Failed(lastFailureReason, earlierCopy(moment, isStale, isTaken, place.isHeld))

            isTaken -> CloudCopyStatus.TakenByAnotherPhone(moment)

            isStale -> CloudCopyStatus.Stale(moment)

            place.hasCopyOfAnotherPhone || isAnotherPhoneWriting -> CloudCopyStatus.SharedWithAnotherPhone(moment)

            !place.isHeld -> CloudCopyStatus.NotConfirmed(moment, hasSomethingToCopy = !isUntouched)

            mark.wasBroughtBack() -> CloudCopyStatus.BroughtBack(moment, hasSomethingToCopy = !isUntouched)

            else -> CloudCopyStatus.UpToDate(moment, hasSomethingToCopy = !isUntouched)
        }
    }

    private fun Flow<Long?>.unobservedOnFailure(): Flow<Long?> = catch { e: Throwable ->
        if (e is CancellationException) throw e
        logger.warn(
            "could not observe local changes for the status of the cloud copy; it keeps following the session " +
                "and the backup health, and stops recomputing on a saved movement",
            e,
        )
        emit(null)
    }
}

private fun BackupHealth.isFailing(): Boolean = consecutiveFailures > 0

private fun BackupMark.wasBroughtBack(): Boolean = snapshotTakenAt != recordedAt

private fun earlierCopy(moment: CopyMoment, isStale: Boolean, isTaken: Boolean, isHeld: Boolean): EarlierCopy = when {
    isTaken -> EarlierCopy.TakenByAnotherPhone
    isHeld -> EarlierCopy.Kept(moment, isStale)
    else -> EarlierCopy.NotConfirmed(moment, isStale)
}

private data class CopyToFind(val userId: String, val mark: BackupMark, val visit: Int)

private data class CopyFound(val mark: BackupMark, val place: CopyInAccount)

private fun copyToFind(session: SessionStatus, health: BackupHealth, visit: Int): CopyToFind? {
    val userId: String? = (session as? SessionStatus.Authenticated)?.user?.userId
    val mark: BackupMark? = health.mark
    val canLook: Boolean = visit > 0 && health.canUploadToDestination
    return if (canLook && userId != null && mark != null) CopyToFind(userId, mark, visit) else null
}
