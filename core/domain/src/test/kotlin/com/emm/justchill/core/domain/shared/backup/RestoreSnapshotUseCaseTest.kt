package com.emm.justchill.core.domain.shared.backup

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.RemoteWriteMutex
import com.emm.justchill.core.domain.shared.backup.preview.LedgerSeed
import com.emm.justchill.core.domain.shared.backup.preview.LedgerSeeds
import com.emm.justchill.core.domain.shared.backup.preview.PreviewRestoreUseCase
import com.emm.justchill.core.domain.shared.backup.preview.PreviewedLedger
import com.emm.justchill.core.domain.shared.backup.preview.emptyLedger
import com.emm.justchill.core.domain.shared.backup.preview.movement
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import kotlinx.datetime.TimeZone
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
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
    private val mutex = RemoteWriteMutex()
    private val previewRestore = PreviewRestoreUseCase(
        liveLedger = store,
        seeds = LedgerSeeds(listOf(LedgerSeed(accounts = emptySet(), categories = emptySet()))),
        timeZone = TimeZone.UTC,
        comparing = Dispatchers.Unconfined,
    )
    private var replacements: Int = 0
    private val restoreSnapshot = RestoreSnapshotUseCase(mutex, previewRestore, store) { replacements++ }

    @Test
    fun `the copy replaces the phone it was compared with`() = runTest {
        val outcome: RestoreOutcome = restoreSnapshot(copy, shown = previewRestore(copy))

        assertEquals(2, assertIs<RestoreOutcome.Restored>(outcome).stats.transactions)
        assertEquals(copy.content, store.ledger)
    }

    @Test
    fun `a phone that changed since it was shown is not replaced`() = runTest {
        val shown: PreviewedLedger = previewRestore(copy)
        val changed: LocalSnapshot = phone.copy(transactions = phone.transactions + movement("meanwhile"))
        store.ledger = changed

        val outcome: RestoreOutcome = restoreSnapshot(copy, shown)

        assertEquals(changed, assertIs<RestoreOutcome.PhoneChanged>(outcome).phone.ledger)
        assertEquals(changed, store.ledger)
    }

    @Test
    fun `only a copy that landed tells that the ledger was replaced`() = runTest {
        val shown: PreviewedLedger = previewRestore(copy)
        store.ledger = phoneWithAnotherAmount
        restoreSnapshot(copy, shown)
        val afterARefusal: Int = replacements

        restoreSnapshot(copy, shown = previewRestore(copy))

        assertEquals(listOf(0, 1), listOf(afterARefusal, replacements))
    }

    @Test
    fun `a restore cancelled once the copy landed still tells that the ledger was replaced`() = runTest {
        val shown: PreviewedLedger = previewRestore(copy)
        val restoring: Job = launch(start = CoroutineStart.LAZY) { restoreSnapshot(copy, shown) }
        store.afterReplacing = {
            restoring.cancel()
            yield()
        }

        restoring.join()

        assertEquals(copy.content, store.ledger)
        assertEquals(1, replacements)
    }

    @Test
    fun `an amount edited with the same figures is asked about again`() = runTest {
        val shown: PreviewedLedger = previewRestore(copy)
        store.ledger = phoneWithAnotherAmount

        val outcome: RestoreOutcome = restoreSnapshot(copy, shown)

        val phoneNow: PreviewedLedger = assertIs<RestoreOutcome.PhoneChanged>(outcome).phone
        assertEquals(shown.preview, phoneNow.preview)
        assertEquals(listOf(phoneWithAnotherAmount, phoneWithAnotherAmount), listOf(phoneNow.ledger, store.ledger))
    }

    @Test
    fun `an amount edited while the copy lands is asked about again`() = runTest {
        val shown: PreviewedLedger = previewRestore(copy)
        store.beforeReplacing = { store.ledger = phoneWithAnotherAmount }

        assertIs<RestoreOutcome.PhoneChanged>(restoreSnapshot(copy, shown))
        assertEquals(phoneWithAnotherAmount, store.ledger)
    }

    @Test
    fun `a movement saved while the copy lands is asked about again`() = runTest {
        val shown: PreviewedLedger = previewRestore(copy)
        val changed: LocalSnapshot = phone.copy(transactions = phone.transactions + movement("meanwhile"))
        store.beforeReplacing = { store.ledger = changed }

        val outcome: RestoreOutcome = restoreSnapshot(copy, shown)

        assertEquals(changed, assertIs<RestoreOutcome.PhoneChanged>(outcome).phone.ledger)
        assertEquals(changed, store.ledger)
    }

    @Test
    fun `the copy waits for an upload that is under way`() = runTest {
        val upload: CompletableDeferred<Unit> = CompletableDeferred()
        val uploading: Job = launch { mutex.withLock { upload.await() } }
        runCurrent()

        val restoring: Job = launch { restoreSnapshot(copy, shown = previewRestore(copy)) }
        runCurrent()
        val ledgerMeanwhile: LocalSnapshot = store.ledger
        upload.complete(Unit)
        uploading.join()
        restoring.join()

        assertEquals(listOf(phone, copy.content), listOf(ledgerMeanwhile, store.ledger))
    }

    @Test
    fun `a change made while the upload was under way is asked about again`() = runTest {
        val upload: CompletableDeferred<Unit> = CompletableDeferred()
        val uploading: Job = launch { mutex.withLock { upload.await() } }
        runCurrent()
        val shown: PreviewedLedger = previewRestore(copy)
        var outcome: RestoreOutcome? = null

        val restoring: Job = launch { outcome = restoreSnapshot(copy, shown) }
        runCurrent()
        store.ledger = emptyLedger
        upload.complete(Unit)
        uploading.join()
        restoring.join()

        assertIs<RestoreOutcome.PhoneChanged>(outcome)
        assertEquals(emptyLedger, store.ledger)
    }
}

private class LedgerInMemory(var ledger: LocalSnapshot) : SnapshotStore {

    var beforeReplacing: () -> Unit = {}
    var afterReplacing: suspend () -> Unit = {}

    override suspend fun export(): LocalSnapshot = ledger

    override suspend fun restore(snapshot: LocalSnapshot, replacing: LocalSnapshot): RestoredLedger? {
        beforeReplacing()
        if (ledger != replacing) return null
        ledger = snapshot
        afterReplacing()
        val stats = ImportStats(
            accounts = snapshot.accounts.size,
            categories = snapshot.categories.size,
            transactions = snapshot.transactions.size,
            recurring = snapshot.recurringMovements.orEmpty().size,
            loans = snapshot.loans.size,
            loanPayments = snapshot.loanPayments.size,
            monthlyLimits = snapshot.monthlyLimits.orEmpty().size,
        )
        return RestoredLedger(stats, stampedAt = 0L)
    }

    override suspend fun latestLocalChangeAt(): Long? = null

    override fun observeLatestLocalChangeAt(): Flow<Long?> = flowOf(null)
}
