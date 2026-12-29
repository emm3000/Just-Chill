package com.emm.justchill.feature.profile.cloud

import com.emm.justchill.core.domain.auth.AuthRepository
import com.emm.justchill.core.domain.auth.GetSessionStatusUseCase
import com.emm.justchill.core.domain.shared.backup.BackupController
import com.emm.justchill.core.domain.shared.backup.BackupFailureReason
import com.emm.justchill.core.domain.shared.backup.BackupHealth
import com.emm.justchill.core.domain.shared.backup.BackupMark
import com.emm.justchill.core.domain.shared.backup.BackupRepository
import com.emm.justchill.core.domain.shared.backup.GetBackupStalenessUseCase
import com.emm.justchill.core.domain.shared.backup.cloud.CheckCopiesFromElsewhereUseCase
import com.emm.justchill.core.domain.shared.backup.cloud.CloudSnapshots
import com.emm.justchill.core.domain.shared.backup.cloud.CopyOwnershipStore
import com.emm.justchill.core.domain.shared.backup.cloud.FindCopyInAccountUseCase
import com.emm.justchill.core.domain.shared.backup.cloud.UndecidedCopies
import com.emm.justchill.core.domain.shared.backup.preview.CheckUntouchedLedgerUseCase
import com.emm.justchill.core.testing.FakeCloudSnapshots
import com.emm.justchill.core.testing.FakeCopyDecisionStore
import com.emm.justchill.core.testing.FakeCopyOwnershipStore
import com.emm.justchill.core.testing.FakeTodayFlow
import com.emm.justchill.core.testing.NoOpDiagnosticsLogger
import com.emm.justchill.core.testing.touchedLedgerCheck
import com.emm.justchill.feature.profile.identity.FakeAuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant

internal val dec27: LocalDate = LocalDate(2026, Month.DECEMBER, 27)

internal fun decemberAt(day: Int, hour: Int = 9, minute: Int = 12): LocalDateTime =
    LocalDateTime(2026, Month.DECEMBER, day, hour, minute)

internal fun momentOn(day: Int): CopyMoment = CopyMoment(takenAt = decemberAt(day), today = dec27)

internal fun LocalDateTime.toMillis(): Long = toInstant(TimeZone.UTC).toEpochMilliseconds()

internal fun madeOn(day: Int): BackupMark = BackupMark.uploadedAt(decemberAt(day).toMillis())

internal fun healthOf(mark: BackupMark?, failures: Int = 0, reason: BackupFailureReason? = null): BackupHealth =
    BackupHealth(
        mark = mark,
        consecutiveFailures = failures,
        lastFailureReason = reason,
        canUploadToDestination = true,
        isAwaitingCopyDecision = false,
        isAnotherPhoneWriting = false,
    )

internal fun cloudCopyReaderOver(
    auth: AuthRepository = FakeAuthRepository(),
    controller: BackupController = FakeBackupController(),
    repository: BackupRepository = FakeBackupRepository(),
    isLedgerUntouched: CheckUntouchedLedgerUseCase = touchedLedgerCheck(),
    today: MutableStateFlow<LocalDate> = MutableStateFlow(dec27),
    snapshots: CloudSnapshots = AccountHoldingTheLastCopy(controller),
    copyOwnership: CopyOwnershipStore = FakeCopyOwnershipStore(),
): CloudCopyReader = CloudCopyReader(
    getSessionStatus = GetSessionStatusUseCase(auth),
    backupController = controller,
    backupRepository = repository,
    getBackupStaleness = GetBackupStalenessUseCase(
        repository,
        isLedgerUntouched,
        DayClock(today),
        TimeZone.UTC,
    ),
    isLedgerUntouched = isLedgerUntouched,
    findCopyInAccount = FindCopyInAccountUseCase(snapshots, copyOwnership, NoOpDiagnosticsLogger()),
    todayFlow = FakeTodayFlow(today),
    timeZone = TimeZone.UTC,
    logger = NoOpDiagnosticsLogger(),
)

internal fun copiesFromElsewhereOver(
    auth: AuthRepository = FakeAuthRepository(),
    controller: BackupController = FakeBackupController(),
    snapshots: CloudSnapshots = FakeCloudSnapshots(),
): CheckCopiesFromElsewhereUseCase = CheckCopiesFromElsewhereUseCase(
    authRepository = auth,
    undecidedCopies = UndecidedCopies(
        backupMarkReader = { controller.health.value.mark },
        copyDecisions = FakeCopyDecisionStore(),
        cloudSnapshots = snapshots,
    ),
)
