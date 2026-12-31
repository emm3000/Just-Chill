package com.emm.justchill.feature.home

import com.emm.justchill.core.domain.shared.backup.DriveCopyFailure
import com.emm.justchill.core.domain.shared.backup.FindStoppedCopiesUseCase
import com.emm.justchill.core.domain.shared.backup.SnapshotStore
import com.emm.justchill.core.domain.shared.backup.preview.CheckUntouchedLedgerUseCase
import com.emm.justchill.core.domain.shared.backup.preview.LedgerSeeds
import com.emm.justchill.core.testing.EMPTY_LEDGER
import com.emm.justchill.core.testing.FakeBackupAvailability
import com.emm.justchill.core.testing.FakeDriveCopyMemory
import com.emm.justchill.core.testing.FakeSnapshotStore
import kotlinx.coroutines.delay
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

internal class CopiesOfThePhone {

    private val now: Instant = Instant.parse("2026-12-27T15:00:00Z")
    private val memory = FakeDriveCopyMemory()
    val ledger: FakeSnapshotStore = FakeSnapshotStore(EMPTY_LEDGER)
    var readingTakes: Duration = Duration.ZERO

    private val slowLedger: SnapshotStore = object : SnapshotStore by ledger {
        override suspend fun oldestChangeNotCopied(lastReading: Instant?): Instant? {
            delay(readingTakes)
            return ledger.oldestChangeNotCopied(lastReading)
        }
    }

    val findStopped = FindStoppedCopiesUseCase(
        availability = FakeBackupAvailability(isAvailable = true),
        memory = memory,
        snapshots = slowLedger,
        isUntouched = CheckUntouchedLedgerUseCase(slowLedger, LedgerSeeds(emptyList())),
        clock = object : Clock {
            override fun now(): Instant = this@CopiesOfThePhone.now
        },
    )

    fun leaveAChangeWaiting() {
        memory.turnOn()
        ledger.changes = listOf(now - 2.days)
    }

    fun takeTheAccessAway() {
        memory.turnOn()
        memory.recordFailure(DriveCopyFailure.AccessLost)
    }

    fun copyEverything() {
        memory.recordCopy(now)
    }
}
