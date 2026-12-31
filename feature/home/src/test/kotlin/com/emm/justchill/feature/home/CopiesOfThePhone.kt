package com.emm.justchill.feature.home

import com.emm.justchill.core.domain.shared.backup.DriveCopyFailure
import com.emm.justchill.core.domain.shared.backup.FindStoppedCopiesUseCase
import com.emm.justchill.core.domain.shared.backup.LedgerCopier
import com.emm.justchill.core.domain.shared.backup.preview.CheckUntouchedLedgerUseCase
import com.emm.justchill.core.domain.shared.backup.preview.LedgerSeeds
import com.emm.justchill.core.testing.EMPTY_LEDGER
import com.emm.justchill.core.testing.FakeBackupAvailability
import com.emm.justchill.core.testing.FakeDriveCopyMemory
import com.emm.justchill.core.testing.FakeSnapshotStore
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

internal class CopiesOfThePhone {

    private val now: Instant = Instant.parse("2026-12-27T15:00:00Z")
    private val memory = FakeDriveCopyMemory()
    val ledger: FakeSnapshotStore = FakeSnapshotStore(EMPTY_LEDGER)
    private val copier: LedgerCopier = mockk { every { isCopying } returns MutableStateFlow(false) }

    val findStopped = FindStoppedCopiesUseCase(
        availability = FakeBackupAvailability(isAvailable = true),
        memory = memory,
        copier = copier,
        snapshots = ledger,
        isUntouched = CheckUntouchedLedgerUseCase(ledger, LedgerSeeds(emptyList())),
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
