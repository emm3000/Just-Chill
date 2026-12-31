package com.emm.justchill.core.domain.shared.backup

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.backup.preview.LedgerSeed
import com.emm.justchill.core.domain.shared.backup.preview.LedgerSeeds
import com.emm.justchill.core.domain.shared.backup.preview.PreviewRestoreUseCase
import com.emm.justchill.core.domain.shared.backup.preview.PreviewedLedger
import com.emm.justchill.core.domain.shared.backup.preview.emptyLedger
import com.emm.justchill.core.domain.shared.backup.preview.movement
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import kotlinx.datetime.TimeZone
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class RestoreSnapshotUseCaseTest {

    private val phone: LocalSnapshot = emptyLedger.copy(transactions = listOf(movement("here")))
    private val copy = DatedSnapshot(
        exportedAt = Instant.parse("2026-12-15T21:40:00Z"),
        content = emptyLedger.copy(transactions = listOf(movement("a"), movement("b"))),
        unreadRows = 0,
    )
    private val phoneWithAnotherAmount: LocalSnapshot =
        phone.copy(transactions = phone.transactions.map { it.copy(amount = Money(990L)) })
    private val store = LedgerInMemory(phone)
    private val memory = MemoryOfOneCopy()
    private val previewRestore = PreviewRestoreUseCase(
        liveLedger = store,
        seeds = LedgerSeeds(listOf(LedgerSeed(accounts = emptySet(), categories = emptySet()))),
        timeZone = TimeZone.UTC,
        comparing = Dispatchers.Unconfined,
    )
    private val restoreSnapshot = RestoreSnapshotUseCase(previewRestore, store, memory)

    @Test
    fun `the copy replaces the phone it was compared with`() = runTest {
        val outcome: RestoreOutcome = restoreSnapshot(copy, previewRestore(copy), CopySource.File)

        assertEquals(2, assertIs<RestoreOutcome.Restored>(outcome).stats.transactions)
        assertEquals(copy.content, store.ledger)
    }

    @Test
    fun `a phone that changed since it was shown is not replaced`() = runTest {
        val shown: PreviewedLedger = previewRestore(copy)
        val changed: LocalSnapshot = phone.copy(transactions = phone.transactions + movement("meanwhile"))
        store.ledger = changed

        val outcome: RestoreOutcome = restoreSnapshot(copy, shown, CopySource.File)

        assertEquals(changed, assertIs<RestoreOutcome.PhoneChanged>(outcome).phone.ledger)
        assertEquals(changed, store.ledger)
    }

    @Test
    fun `an amount edited with the same figures is asked about again`() = runTest {
        val shown: PreviewedLedger = previewRestore(copy)
        store.ledger = phoneWithAnotherAmount

        val outcome: RestoreOutcome = restoreSnapshot(copy, shown, CopySource.File)

        val phoneNow: PreviewedLedger = assertIs<RestoreOutcome.PhoneChanged>(outcome).phone
        assertEquals(shown.preview, phoneNow.preview)
        assertEquals(listOf(phoneWithAnotherAmount, phoneWithAnotherAmount), listOf(phoneNow.ledger, store.ledger))
    }

    @Test
    fun `an amount edited while the copy lands is asked about again`() = runTest {
        val shown: PreviewedLedger = previewRestore(copy)
        store.beforeReplacing = { store.ledger = phoneWithAnotherAmount }

        assertIs<RestoreOutcome.PhoneChanged>(restoreSnapshot(copy, shown, CopySource.File))
        assertEquals(phoneWithAnotherAmount, store.ledger)
    }

    @Test
    fun `a movement saved while the copy lands is asked about again`() = runTest {
        val shown: PreviewedLedger = previewRestore(copy)
        val changed: LocalSnapshot = phone.copy(transactions = phone.transactions + movement("meanwhile"))
        store.beforeReplacing = { store.ledger = changed }

        val outcome: RestoreOutcome = restoreSnapshot(copy, shown, CopySource.File)

        assertEquals(changed, assertIs<RestoreOutcome.PhoneChanged>(outcome).phone.ledger)
        assertEquals(changed, store.ledger)
    }

    @Test
    fun `a copy from Drive turns copies on`() = runTest {
        restoreSnapshot(copy, previewRestore(copy), CopySource.Drive)

        assertTrue(memory.isOn)
    }

    @Test
    fun `a file leaves copies off`() = runTest {
        restoreSnapshot(copy, previewRestore(copy), CopySource.File)

        assertFalse(memory.isOn)
    }

    @Test
    fun `the last copy in Drive is forgotten, wherever the new ledger came from`() = runTest {
        CopySource.entries.forEach { source: CopySource ->
            memory.recordCopy(lastCopyReadAt)

            restoreSnapshot(copy, previewRestore(copy), source)

            assertNull(memory.ledgerReadAt, "$source")
        }
    }

    @Test
    fun `a copy that does not replace the phone changes nothing about its copies in Drive`() = runTest {
        memory.recordCopy(lastCopyReadAt)
        val shown: PreviewedLedger = previewRestore(copy)
        store.ledger = phoneWithAnotherAmount

        assertIs<RestoreOutcome.PhoneChanged>(restoreSnapshot(copy, shown, CopySource.Drive))

        assertFalse(memory.isOn)
        assertEquals(lastCopyReadAt, memory.ledgerReadAt)
    }

    @Test
    fun `copies are turned on even if nobody waits for the copy any more`() = runTest {
        val shown: PreviewedLedger = previewRestore(copy)
        val bringing: Job = launch(start = CoroutineStart.LAZY) { restoreSnapshot(copy, shown, CopySource.Drive) }
        store.afterReplacing = {
            bringing.cancel()
            yield()
        }

        bringing.join()

        assertEquals(copy.content, store.ledger)
        assertTrue(memory.isOn)
    }

    private companion object {
        val lastCopyReadAt: Instant = Instant.parse("2026-12-30T15:00:00Z")
    }
}

private class LedgerInMemory(var ledger: LocalSnapshot) : SnapshotStore {

    var beforeReplacing: () -> Unit = {}
    var afterReplacing: suspend () -> Unit = {}

    override suspend fun export(): LocalSnapshot = ledger

    override suspend fun restore(snapshot: LocalSnapshot, replacing: LocalSnapshot): ImportStats? {
        beforeReplacing()
        if (ledger != replacing) return null
        ledger = snapshot
        afterReplacing()
        return ImportStats(
            accounts = snapshot.accounts.size,
            categories = snapshot.categories.size,
            transactions = snapshot.transactions.size,
            recurring = snapshot.recurringMovements.orEmpty().size,
            loans = snapshot.loans.size,
            loanPayments = snapshot.loanPayments.size,
            monthlyLimits = snapshot.monthlyLimits.orEmpty().size,
        )
    }

    override suspend fun latestLocalChangeAt(): Long? = null

    override suspend fun oldestChangeNotCopied(lastReading: Instant?): Instant? = null
}

private class MemoryOfOneCopy : DriveCopyMemory {

    override val phoneCode: String = "this-phone"
    override var isOn: Boolean = false
        private set
    override var ledgerReadAt: Instant? = null
        private set
    override val lastFailure: DriveCopyFailure? = null

    override fun turnOn() {
        isOn = true
    }

    override fun turnOff(): Unit = error("A restore never turns copies off")

    override fun recordCopy(ledgerReadAt: Instant) {
        this.ledgerReadAt = ledgerReadAt
    }

    override fun recordFailure(failure: DriveCopyFailure): Unit = error("A restore records no failure")

    override fun forgetLastCopy() {
        ledgerReadAt = null
    }
}
