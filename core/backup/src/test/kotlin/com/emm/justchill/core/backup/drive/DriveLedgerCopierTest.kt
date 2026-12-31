package com.emm.justchill.core.backup.drive

import com.emm.justchill.core.domain.shared.backup.DriveCopy
import com.emm.justchill.core.domain.shared.backup.DriveCopyFailure
import com.emm.justchill.core.domain.shared.backup.LocalSnapshot
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.testing.FakeDriveCopies
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

private const val VISITS_A_DAY: Int = 3
private const val ONE_IN_THREE: Int = 3

class DriveLedgerCopierTest {

    private val phone: CopyingPhone = phoneWithCopiesOn("this-phone")
    private val drive: FakeDriveCopies = phone.drive

    @Test
    fun `a change goes up whole, in a file named after the phone and the hour`() = runTest {
        phone.nameAccount("Yape")

        phone.copier.copyIfPending()

        assertEquals(listOf("this-phone-2026-12-30T15:00:02Z.json.gz"), drive.names)
        assertEquals("Yape", phone.accountInTheNewestCopy())
        assertFalse(phone.copier.isCopyPending())
    }

    @Test
    fun `with nothing new since the last copy nothing is sent`() = runTest {
        phone.nameAccount("Yape")
        phone.copier.copyIfPending()
        phone.waitFor(1.hours)

        phone.copier.copyIfPending()

        assertEquals(listOf("this-phone-2026-12-30T15:00:02Z.json.gz"), drive.names)
    }

    @Test
    fun `a copy asked by hand goes up with nothing new`() = runTest {
        phone.nameAccount("Yape")
        phone.copier.copyNow()
        phone.waitFor(1.hours)

        phone.copier.copyNow()

        assertEquals(
            listOf("this-phone-2026-12-30T15:00:02Z.json.gz", "this-phone-2026-12-30T16:00:02Z.json.gz"),
            drive.names,
        )
    }

    @Test
    fun `a ledger nobody has touched is never sent`() = runTest {
        assertFalse(phone.copier.isCopyPending())

        phone.copier.copyIfPending()
        phone.copier.copyNow()

        assertEquals(0, drive.requestCount)
    }

    @Test
    fun `with copies off nothing is pending and nothing asks Google`() = runTest {
        assertNothingAsksGoogle(CopyingPhone("this-phone"))
    }

    @Test
    fun `where copies are not available nothing is pending and nothing asks Google`() = runTest {
        val inProd = CopyingPhone("this-phone", isAvailable = false)
        inProd.memory.turnOn()

        assertNothingAsksGoogle(inProd)
    }

    @Test
    fun `a change written while a copy goes up is still pending afterwards`() = runTest {
        phone.nameAccount("Yape")
        drive.beforeSaving = { phone.nameAccount("Plin") }

        phone.copier.copyIfPending()

        assertEquals("Yape", phone.accountInTheNewestCopy())
        assertTrue(phone.copier.isCopyPending())
    }

    @Test
    fun `a change written in the millisecond of the reading is still pending`() = runTest {
        phone.nameAccount("Yape")
        phone.copier.copyIfPending()

        phone.snapshots.changedAt = phone.memory.ledgerReadAt?.toEpochMilliseconds()
        phone.waitFor(1.hours)

        assertTrue(phone.copier.isCopyPending())
    }

    @Test
    fun `a copy made while the clock was ahead does not hide what is written once it is right`() = runTest {
        val rightHour: Instant = phone.now
        phone.waitFor(30.days)
        phone.nameAccount("Yape")
        phone.copier.copyIfPending()
        phone.now = rightHour

        phone.nameAccount("Plin")

        assertTrue(phone.copier.isCopyPending())
    }

    @Test
    fun `a copy that went up and was not written down is made again`() = runTest {
        phone.nameAccount("Yape")
        drive.afterSaving = { throw CancellationException("the process dies") }
        assertFailsWith<CancellationException> { phone.copier.copyIfPending() }
        drive.afterSaving = {}
        phone.waitFor(1.hours)

        phone.copier.copyIfPending()

        assertEquals(
            listOf("this-phone-2026-12-30T15:00:02Z.json.gz", "this-phone-2026-12-30T16:00:02Z.json.gz"),
            drive.names,
        )
    }

    @Test
    fun `a copy asked while another goes up waits for it and finds nothing new`() = runTest {
        phone.nameAccount("Yape")
        var uploads: Int = 0
        drive.beforeSaving = {
            uploads++
            if (uploads == 1) launch(Dispatchers.IO, CoroutineStart.UNDISPATCHED) { phone.copier.copyIfPending() }
        }

        phone.copier.copyIfPending()

        assertEquals(1, uploads)
    }

    @Test
    fun `each failure is remembered, thrown to who asked and leaves the change pending`() = runTest {
        phone.nameAccount("Yape")
        val expected: Map<DomainException, DriveCopyFailure> = mapOf(
            DomainException.NoNetwork(IOException()) to DriveCopyFailure.NoNetwork,
            DomainException.DriveAccessLost() to DriveCopyFailure.AccessLost,
            DomainException.DriveFull() to DriveCopyFailure.DriveFull,
            googleIsDown to DriveCopyFailure.Unknown,
        )

        expected.forEach { [failure: DomainException, remembered: DriveCopyFailure] ->
            drive.beforeSaving = { throw failure }

            assertFailsWith<DomainException> { phone.copier.copyIfPending() }

            assertEquals(remembered, phone.memory.lastFailure)
            assertTrue(phone.copier.isCopyPending())
        }
    }

    @Test
    fun `a ledger that cannot be read is a failure to remember too`() = runTest {
        phone.nameAccount("Yape")
        phone.snapshots.readFailure = DomainException.DatabaseReadError(IOException(), isDefect = true)

        assertFailsWith<DomainException.DatabaseReadError> { phone.copier.copyIfPending() }

        assertEquals(DriveCopyFailure.Unknown, phone.memory.lastFailure)
    }

    @Test
    fun `a copy that goes up forgets the last failure`() = runTest {
        phone.nameAccount("Yape")
        drive.beforeSaving = { throw DomainException.DriveFull() }
        assertFailsWith<DomainException.DriveFull> { phone.copier.copyIfPending() }
        drive.beforeSaving = {}

        phone.copier.copyIfPending()

        assertNull(phone.memory.lastFailure)
    }

    @Test
    fun `only a defect is reported`() = runTest {
        phone.nameAccount("Yape")
        val failures: List<DomainException> = listOf(
            DomainException.NoNetwork(IOException()),
            DomainException.DriveAccessLost(),
            DomainException.DriveFull(),
            googleIsDown,
        )

        failures.forEach { failure: DomainException ->
            drive.beforeSaving = { throw failure }
            assertFailsWith<DomainException> { phone.copier.copyIfPending() }
        }

        assertEquals(listOf<Throwable?>(googleIsDown), phone.reports.causes)
    }

    @Test
    fun `a clean-up that fails is reported and leaves the copy as made`() = runTest {
        copyEachDay(phone, days = 60)
        phone.nameAccount("Plin")
        drive.deleteFailure = googleIsDown
        phone.waitFor(1.days)

        phone.copier.copyIfPending()

        assertNull(phone.memory.lastFailure)
        assertFalse(phone.copier.isCopyPending())
        assertEquals(listOf<Throwable?>(googleIsDown), phone.reports.causes)
    }

    @Test
    fun `sixty days of copies leave seven days, eight weeks and the months`() = runTest {
        copyEachDay(phone, days = 60)

        assertEquals(
            listOf(
                "2026-12-31", "2027-01-10", "2027-01-17", "2027-01-24", "2027-01-31", "2027-02-07", "2027-02-14",
                "2027-02-21", "2027-02-22", "2027-02-23", "2027-02-24", "2027-02-25", "2027-02-26", "2027-02-27",
                "2027-02-28",
            ),
            drive.names.map { name: String -> name.removePrefix("this-phone-").take("2026-12-31".length) },
        )
    }

    @Test
    fun `a good copy survives the one of an old ledger brought back minutes later`() = runTest {
        copyAGoodLedgerThenAnOldOne()

        assertEquals(
            listOf("this-phone-2026-12-31T02:31:00Z.json.gz", "this-phone-2026-12-31T02:33:00Z.json.gz"),
            drive.names,
        )
    }

    @Test
    fun `a day later only the newest copy of that day is left`() = runTest {
        copyAGoodLedgerThenAnOldOne()
        phone.waitFor(1.days)
        phone.nameAccount("Plin")

        phone.copier.copyIfPending()

        assertEquals(
            listOf("this-phone-2026-12-31T02:33:00Z.json.gz", "this-phone-2027-01-01T02:33:02Z.json.gz"),
            drive.names,
        )
    }

    @Test
    fun `sixty days of copies on a second phone leave every copy of the first`() = runTest {
        copyEachDay(phone, days = 20)
        val ofTheFirst: List<String> = drive.names
        val second: CopyingPhone = phoneWithCopiesOn("this-phone-2", drive).apply { now = phone.now }

        copyEachDay(second, days = 60)

        assertEquals(ofTheFirst, drive.names.filterNot { name: String -> name.startsWith("this-phone-2-") })
    }

    @Test
    fun `a file whose name is not of a copy is never deleted`() = runTest {
        drive.save("this-phone-notes.json.gz", byteArrayOf())

        copyEachDay(phone, days = 60)

        assertTrue("this-phone-notes.json.gz" in drive.names)
    }

    @Test
    fun `thirty days with one in three uploads cut end each day with nothing pending`() = runTest {
        repeat(30) { day: Int ->
            repeat(VISITS_A_DAY) { visit: Int ->
                val isCut: Boolean = (day + visit) % ONE_IN_THREE == 0
                cutTheNextUpload(isCut = isCut, hasArrived = day % 2 == 0)
                phone.nameAccount("day $day, visit $visit")

                assertEquals(isCut, isUploadCut())
                assertEquals(isCut, phone.copier.isCopyPending())
                phone.waitFor(5.hours)
            }
            cutTheNextUpload(isCut = false, hasArrived = false)
            phone.copier.copyIfPending()

            assertFalse(phone.copier.isCopyPending())
            assertEquals("day $day, visit ${VISITS_A_DAY - 1}", phone.accountInTheNewestCopy())
            phone.waitFor(9.hours)
        }
    }

    @Test
    fun `it says that a copy goes up until its result is written down`() = runTest {
        phone.nameAccount("Yape")
        drive.beforeSaving = {
            assertTrue(phone.copier.isCopying.value)
            throw DomainException.DriveFull()
        }
        val failureOnceItEnds: Deferred<DriveCopyFailure?> = async(Dispatchers.Unconfined) {
            phone.copier.isCopying.drop(1).first { isCopying: Boolean -> !isCopying }
            phone.memory.lastFailure
        }

        assertFailsWith<DomainException.DriveFull> { phone.copier.copyIfPending() }

        assertEquals(DriveCopyFailure.DriveFull, failureOnceItEnds.await())
    }

    @Test
    fun `an order with nothing pending never says that a copy goes up`() = runTest {
        val said: MutableList<Boolean> = mutableListOf()
        val listening: Job = launch(Dispatchers.Unconfined) { phone.copier.isCopying.collect(said::add) }

        phone.copier.copyIfPending()
        listening.cancel()

        assertEquals(listOf(false), said)
    }

    @Test
    fun `deleting every copy reaches those of another phone and turns copies off here`() = runTest {
        phone.nameAccount("Yape")
        phone.copier.copyIfPending()
        val second: CopyingPhone = phoneWithCopiesOn("another-phone", drive)
        second.nameAccount("Plin")
        second.copier.copyIfPending()

        phone.copier.turnOffAndDeleteEveryCopy()

        assertEquals(emptyList(), drive.names)
        assertFalse(phone.memory.isOn)
        assertNull(phone.memory.ledgerReadAt)
    }

    @Test
    fun `a deletion that stops half way leaves copies off and forgets the last one`() = runTest {
        copyEachDay(phone, days = 3)
        drive.beforeDeleting = { if (drive.names.size == 1) throw DomainException.NoNetwork(IOException()) }

        assertFailsWith<DomainException.NoNetwork> { phone.copier.turnOffAndDeleteEveryCopy() }

        assertEquals(1, drive.names.size)
        assertFalse(phone.memory.isOn)
        assertNull(phone.memory.ledgerReadAt)
    }

    @Test
    fun `a deletion that never began leaves copies off and remembers the last one`() = runTest {
        copyEachDay(phone, days = 1)
        val lastCopy: Instant? = phone.memory.ledgerReadAt
        drive.listFailure = DomainException.NoNetwork(IOException())

        assertFailsWith<DomainException.NoNetwork> { phone.copier.turnOffAndDeleteEveryCopy() }

        assertFalse(phone.memory.isOn)
        assertNotNull(lastCopy)
        assertEquals(lastCopy, phone.memory.ledgerReadAt)
    }

    @Test
    fun `an upload asked while the copies are deleted waits and finds copies off`() = runTest {
        copyEachDay(phone, days = 2)
        phone.nameAccount("Plin")
        var asked: Job? = null
        drive.beforeDeleting = {
            asked = asked ?: launch(Dispatchers.IO, CoroutineStart.UNDISPATCHED) { phone.copier.copyIfPending() }
        }

        phone.copier.turnOffAndDeleteEveryCopy()
        asked?.join()

        assertEquals(emptyList(), drive.names)
    }

    private suspend fun copyAGoodLedgerThenAnOldOne() {
        phone.nameAccount("BCP")
        val oldLedger: LocalSnapshot = phone.snapshots.ledger
        phone.nameAccount("Yape")
        phone.now = Instant.parse("2026-12-31T02:31:00Z")
        phone.copier.copyIfPending()

        phone.snapshots.ledger = oldLedger
        phone.memory.forgetLastCopy()
        phone.now = Instant.parse("2026-12-31T02:33:00Z")
        phone.copier.copyIfPending()
    }

    private suspend fun isUploadCut(): Boolean = try {
        phone.copier.copyIfPending()
        false
    } catch (_: DomainException.NoNetwork) {
        true
    }

    private fun cutTheNextUpload(isCut: Boolean, hasArrived: Boolean) {
        val cut: suspend () -> Unit = { throw DomainException.NoNetwork(IOException()) }
        drive.beforeSaving = if (isCut && !hasArrived) cut else ({})
        drive.afterSaving = if (isCut && hasArrived) cut else ({})
    }

    private suspend fun assertNothingAsksGoogle(quiet: CopyingPhone) {
        quiet.nameAccount("Yape")

        assertFalse(quiet.copier.isCopyPending())
        quiet.copier.copyIfPending()
        quiet.copier.copyNow()

        assertEquals(0, quiet.drive.requestCount)
    }

    private suspend fun copyEachDay(owner: CopyingPhone, days: Int) = repeat(days) { day: Int ->
        owner.waitFor(1.days)
        owner.nameAccount("day $day")
        owner.copier.copyIfPending()
    }

    private fun phoneWithCopiesOn(code: String, drive: FakeDriveCopies = FakeDriveCopies()): CopyingPhone =
        CopyingPhone(code, drive).apply { memory.turnOn() }

    private companion object {
        val googleIsDown: DomainException = DomainException.Unknown(IllegalStateException("Google Drive answered 503"))
    }
}
