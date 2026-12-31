package com.emm.justchill.core.domain.shared.backup

import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.AccountType
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.backup.preview.CheckUntouchedLedgerUseCase
import com.emm.justchill.core.domain.shared.backup.preview.LedgerSeed
import com.emm.justchill.core.domain.shared.backup.preview.LedgerSeeds
import com.emm.justchill.core.domain.shared.backup.preview.emptyLedger
import io.mockk.Called
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

class FindStoppedCopiesUseCaseTest {

    private val now: Instant = Instant.parse("2026-12-30T15:00:00Z")
    private val seededCash = Account(AccountId("seeded-cash"), "Efectivo", AccountType.Cash)

    private var isAvailable: Boolean = true
    private var isOn: Boolean = true
    private var lastFailure: DriveCopyFailure? = null
    private var ledgerReadAt: Instant? = now - 10.days
    private var changes: List<Instant> = emptyList()
    private var accounts: List<Account> = listOf(seededCash.copy(name = "Yape"))

    private val memory: DriveCopyMemory = mockk {
        every { isOn } answers { this@FindStoppedCopiesUseCaseTest.isOn }
        every { lastFailure } answers { this@FindStoppedCopiesUseCaseTest.lastFailure }
        every { ledgerReadAt } answers { this@FindStoppedCopiesUseCaseTest.ledgerReadAt }
    }
    private val isCopying: MutableStateFlow<Boolean> = MutableStateFlow(false)
    private val copier: LedgerCopier = mockk { every { isCopying } returns this@FindStoppedCopiesUseCaseTest.isCopying }
    private val snapshots: SnapshotStore = mockk {
        coEvery { export() } answers { emptyLedger.copy(accounts = accounts) }
        coEvery { oldestChangeNotCopied(any()) } answers {
            val lastReading: Instant? = firstArg()
            changes.filter { change: Instant -> lastReading == null || change >= lastReading }.minOrNull()
        }
    }

    @Test
    fun `a person who wrote nothing for ten days and has just written is told nothing`() = runTest {
        changes = listOf(now - 11.days, now)

        assertNull(findStoppedCopies())
    }

    @Test
    fun `a person who writes every day is told when the oldest change has waited for more than a day`() = runTest {
        changes = listOf(now - 11.days, now - 3.days, now - 2.days, now - 1.days, now)

        assertEquals(StoppedCopies.ChangesWaiting, findStoppedCopies())
    }

    @Test
    fun `a change waits a whole day before it is told`() = runTest {
        changes = listOf(now - 1.days)
        assertNull(findStoppedCopies())

        changes = listOf(now - 1.days - 1.milliseconds)
        assertEquals(StoppedCopies.ChangesWaiting, findStoppedCopies())
    }

    @Test
    fun `with every change copied nothing waits`() = runTest {
        changes = listOf(now - 11.days)

        assertNull(findStoppedCopies())
    }

    @Test
    fun `a first copy that never went up is told from the oldest change`() = runTest {
        ledgerReadAt = null
        changes = listOf(now)
        assertNull(findStoppedCopies())

        changes = listOf(now - 2.days, now)
        assertEquals(StoppedCopies.ChangesWaiting, findStoppedCopies())
    }

    @Test
    fun `a last copy made with the clock ahead does not hide what waits`() = runTest {
        ledgerReadAt = now + 30.days
        changes = listOf(now - 2.days)

        assertEquals(StoppedCopies.ChangesWaiting, findStoppedCopies())
    }

    @Test
    fun `a change written with the clock ahead has not waited`() = runTest {
        changes = listOf(now + 30.days)

        assertNull(findStoppedCopies())
    }

    @Test
    fun `access taken away and a full account are told at once`() = runTest {
        changes = listOf(now)

        lastFailure = DriveCopyFailure.AccessLost
        assertEquals(StoppedCopies.AccessLost, findStoppedCopies())

        lastFailure = DriveCopyFailure.DriveFull
        assertEquals(StoppedCopies.DriveFull, findStoppedCopies())
    }

    @Test
    fun `a failure that is tried again is told only after a day of waiting`() = runTest {
        listOf(DriveCopyFailure.NoNetwork, DriveCopyFailure.Unknown).forEach { failure: DriveCopyFailure ->
            lastFailure = failure

            changes = listOf(now - 5.hours)
            assertNull(findStoppedCopies(), failure.name)

            changes = listOf(now - 2.days)
            assertEquals(StoppedCopies.ChangesWaiting, findStoppedCopies(), failure.name)
        }
    }

    @Test
    fun `a copy that is going up has not stopped`() = runTest {
        isCopying.value = true
        changes = listOf(now - 2.days)
        assertNull(findStoppedCopies())

        lastFailure = DriveCopyFailure.DriveFull
        assertNull(findStoppedCopies())

        isCopying.value = false
        assertEquals(StoppedCopies.DriveFull, findStoppedCopies())
    }

    @Test
    fun `an untouched ledger has nothing to copy, whatever failed`() = runTest {
        accounts = listOf(seededCash)
        changes = listOf(now - 2.days)
        assertNull(findStoppedCopies())

        lastFailure = DriveCopyFailure.AccessLost
        assertNull(findStoppedCopies())
    }

    @Test
    fun `with copies off nothing is told and the ledger is not read`() = runTest {
        isOn = false

        assertNothingIsAsked()
    }

    @Test
    fun `where copies are not available nothing is told and the ledger is not read`() = runTest {
        isAvailable = false

        assertNothingIsAsked()
    }

    private suspend fun assertNothingIsAsked() {
        lastFailure = DriveCopyFailure.AccessLost
        changes = listOf(now - 2.days)

        assertNull(findStoppedCopies())
        verify { snapshots wasNot Called }
    }

    private suspend fun findStoppedCopies(): StoppedCopies? = FindStoppedCopiesUseCase(
        availability = object : BackupAvailability {
            override val isAvailable: Boolean = this@FindStoppedCopiesUseCaseTest.isAvailable
        },
        memory = memory,
        copier = copier,
        snapshots = snapshots,
        isUntouched = CheckUntouchedLedgerUseCase(
            liveLedger = snapshots,
            seeds = LedgerSeeds(listOf(LedgerSeed(setOf(seededCash), emptySet()))),
        ),
        clock = object : Clock {
            override fun now(): Instant = this@FindStoppedCopiesUseCaseTest.now
        },
    )()
}
