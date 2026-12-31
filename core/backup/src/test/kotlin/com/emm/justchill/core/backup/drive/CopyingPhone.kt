package com.emm.justchill.core.backup.drive

import com.emm.justchill.core.backup.DefaultBackupRepository
import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.AccountType
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.backup.LocalSnapshot
import com.emm.justchill.core.domain.shared.backup.preview.CheckUntouchedLedgerUseCase
import com.emm.justchill.core.domain.shared.backup.preview.LedgerSeed
import com.emm.justchill.core.domain.shared.backup.preview.LedgerSeeds
import com.emm.justchill.core.testing.EMPTY_LEDGER
import com.emm.justchill.core.testing.FakeBackupAvailability
import com.emm.justchill.core.testing.FakeDriveCopies
import com.emm.justchill.core.testing.FakeDriveCopyMemory
import com.emm.justchill.core.testing.FakeSnapshotStore
import com.emm.justchill.core.testing.PadWarnings
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

internal class CopyingPhone(code: String, val drive: FakeDriveCopies = FakeDriveCopies(), isAvailable: Boolean = true) {

    var now: Instant = Instant.parse("2026-12-30T15:00:00Z")
    val memory = FakeDriveCopyMemory(code)
    val reports = PadWarnings()
    val snapshots: FakeSnapshotStore = FakeSnapshotStore(newInstall).apply { changedAt = now.toEpochMilliseconds() }

    val copier = DriveLedgerCopier(
        availability = FakeBackupAvailability(isAvailable),
        memory = memory,
        snapshots = snapshots,
        isUntouched = CheckUntouchedLedgerUseCase(snapshots, LedgerSeeds(listOf(LedgerSeed(setOf(cash), emptySet())))),
        backups = DefaultBackupRepository(snapshots),
        drive = drive,
        cleanUp = DriveCleanUp(drive, lima),
        clock = object : Clock {
            override fun now(): Instant = this@CopyingPhone.now
        },
        appVersion = "2.8.0",
        logger = reports,
    )

    fun nameAccount(name: String) {
        now += 1.seconds
        snapshots.ledger = snapshots.ledger.copy(accounts = listOf(cash.copy(name = name)))
        snapshots.changedAt = now.toEpochMilliseconds()
        now += 1.seconds
    }

    fun waitFor(time: Duration) {
        now += time
    }

    suspend fun accountInTheNewestCopy(): String {
        val content: String = drive.read(drive.all().maxBy { copy -> copy.name }).decompressed()
        return checkNotNull(ACCOUNT_NAME.find(content)).groupValues[1]
    }

    private companion object {
        val ACCOUNT_NAME: Regex = Regex(""""name": "([^"]*)"""")
        val lima: TimeZone = TimeZoneContext.System.get("America/Lima")
        val cash: Account = Account(AccountId("seeded-cash"), "Efectivo", AccountType.Cash)
        val newInstall: LocalSnapshot = EMPTY_LEDGER.copy(accounts = listOf(cash))
    }
}
