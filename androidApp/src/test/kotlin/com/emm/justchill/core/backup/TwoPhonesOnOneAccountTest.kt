package com.emm.justchill.core.backup

import com.emm.justchill.core.domain.shared.backup.BackupFailureReason
import com.emm.justchill.feature.profile.cloud.CloudCopyStatus
import com.emm.justchill.feature.profile.cloud.CopyMoment
import com.emm.justchill.feature.profile.cloud.EarlierCopy
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.junit.After
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class TwoPhonesOnOneAccountTest {

    private val scope: CoroutineScope = CoroutineScope(Dispatchers.Unconfined + SupervisorJob())
    private val clock = MovableClock(FIRST_DAY)
    private val storage = StorageOfTheAccount(USER_ID)
    private val phoneA: PhoneOfTheAccount = startedPhone()
    private val phoneB: PhoneOfTheAccount = startedPhone()

    @After
    fun tearDown() {
        scope.cancel()
    }

    @Test
    fun `after sixty days the account holds only copies of the phone that writes last`() {
        liveOnBothPhones(days = 60)

        assertEquals(15, storage.copies.size)
        assertEquals(emptyList(), storage.copies.filterNot { name: String -> "T22-00-00Z" in name })
    }

    @Test
    fun `the phone that lost its copies is not told that its copy is up to date`() {
        liveOnBothPhones(days = 60)

        assertEquals(CloudCopyStatus.TakenByAnotherPhone(momentAt(LAST_DAY + 9.hours)), phoneA.page())
    }

    @Test
    fun `the phone that writes last is told that another one writes too`() {
        liveOnBothPhones(days = 60)

        assertEquals(CloudCopyStatus.SharedWithAnotherPhone(momentAt(LAST_DAY + 22.hours)), phoneB.page())
    }

    @Test
    fun `the first phone is told in the morning, while its copy is still held`() {
        liveOnBothPhones(days = 59)

        phoneA.openAt(LAST_DAY + 9.hours)

        assertEquals(CloudCopyStatus.SharedWithAnotherPhone(momentAt(LAST_DAY + 9.hours)), phoneA.page())
    }

    @Test
    fun `choosing this phone ends the notice once the other one stops`() {
        liveOnBothPhones(days = 59)
        clock.now = LAST_DAY + 9.hours

        phoneA.chooseThisPhone()
        phoneA.openAt(LAST_DAY + 10.hours)

        assertEquals(upToDateAt(LAST_DAY + 10.hours), phoneA.page())
    }

    @Test
    fun `the notice ends by itself a day after the other phone stops`() {
        liveOnBothPhones(days = 58)

        phoneA.openAt(LAST_DAY - 1.days + 9.hours)
        phoneA.openAt(LAST_DAY + 9.hours)

        assertEquals(upToDateAt(LAST_DAY + 9.hours), phoneA.page())
    }

    @Test
    fun `a phone alone in its account is up to date every day`() {
        repeat(60) { day: Int ->
            phoneA.openAt(FIRST_DAY + day.days + 9.hours)

            assertEquals(upToDateAt(FIRST_DAY + day.days + 9.hours), phoneA.page())
        }
    }

    @Test
    fun `a copy whose answer was lost is not of another phone`() {
        phoneA.openAt(FIRST_DAY + 9.hours)
        phoneA.losesTheNextAnswer()
        phoneA.openAt(FIRST_DAY + 1.days + 9.hours)
        phoneA.openAt(FIRST_DAY + 1.days + 10.hours)

        assertEquals(upToDateAt(FIRST_DAY + 1.days + 10.hours), phoneA.page())
    }

    @Test
    fun `a failed try in the morning does not hide the other phone`() {
        liveOnBothPhones(days = 59)

        failOfflineAt(LAST_DAY + 8.hours)
        phoneA.openAt(LAST_DAY + 9.hours)

        assertEquals(CloudCopyStatus.SharedWithAnotherPhone(momentAt(LAST_DAY + 9.hours)), phoneA.page())
    }

    @Test
    fun `after a failed try the page says that the other phone took the copy`() {
        liveOnBothPhones(days = 59)

        failOfflineAt(LAST_DAY + 8.hours)

        assertEquals(
            CloudCopyStatus.Failed(BackupFailureReason.Network, EarlierCopy.TakenByAnotherPhone),
            phoneA.page(),
        )
    }

    @Test
    fun `choosing this phone covers a copy stamped ahead of its clock`() {
        liveOnBothPhones(days = 1)
        phoneB.openAt(FIRST_DAY + 1.days + 22.hours + 5.minutes)
        clock.now = FIRST_DAY + 1.days + 22.hours

        phoneA.chooseThisPhone()
        phoneA.openAt(FIRST_DAY + 2.days + 9.hours)

        assertEquals(upToDateAt(FIRST_DAY + 2.days + 9.hours), phoneA.page())
    }

    @Test
    fun `a phone alone never accuses itself after sixty tries offline`() {
        phoneA.openAt(FIRST_DAY + 9.hours)
        phoneA.losesTheNextAnswer()
        phoneA.openAt(FIRST_DAY + 1.days + 9.hours)
        repeat(60) { opening: Int -> failOfflineAt(FIRST_DAY + 1.days + 10.hours + opening.hours) }

        phoneA.openAt(FIRST_DAY + 5.days + 9.hours)

        assertEquals(upToDateAt(FIRST_DAY + 5.days + 9.hours), phoneA.page())
    }

    @Test
    fun `a copy brought back that is stamped ahead of this clock is not of another phone`() {
        phoneB.openAt(FIRST_DAY + 9.hours + 5.minutes)
        clock.now = FIRST_DAY + 9.hours

        phoneA.bringBackCopyTakenAt(FIRST_DAY + 9.hours + 5.minutes)

        assertEquals(
            CloudCopyStatus.BroughtBack(momentAt(FIRST_DAY + 9.hours + 5.minutes), hasSomethingToCopy = true),
            phoneA.page(),
        )
    }

    @Test
    fun `a list that the Retention could not read leaves the other phone in sight`() {
        liveOnBothPhones(days = 59)
        storage.isListingBroken = true
        phoneA.openAt(LAST_DAY + 9.hours)
        storage.isListingBroken = false

        assertEquals(CloudCopyStatus.SharedWithAnotherPhone(momentAt(LAST_DAY + 9.hours)), phoneA.page())
    }

    @Test
    fun `offline the last copy is not confirmed`() {
        liveOnBothPhones(days = 1)
        storage.isOffline = true

        assertEquals(notConfirmedAt(FIRST_DAY + 9.hours), phoneA.page())
    }

    @Test
    fun `an account that answers with no copies does not say that they were lost`() {
        phoneA.openAt(FIRST_DAY + 9.hours)
        storage.empty()

        assertEquals(notConfirmedAt(FIRST_DAY + 9.hours), phoneA.page())
    }

    @Test
    fun `a phone updated from a version that kept no record is not told of another phone`() {
        liveOnBothPhones(days = 1)
        phoneA.copyOwnership.clear(USER_ID)

        assertEquals(notConfirmedAt(FIRST_DAY + 9.hours), phoneA.page())
    }

    @Test
    fun `a phone that brought a copy back is not told of the copies made before`() {
        phoneB.openAt(FIRST_DAY + 9.hours)
        phoneB.openAt(FIRST_DAY + 1.days + 9.hours)
        phoneA.bringBackCopyTakenAt(FIRST_DAY + 9.hours)

        assertEquals(
            CloudCopyStatus.BroughtBack(momentAt(FIRST_DAY + 9.hours), hasSomethingToCopy = true),
            phoneA.page(),
        )
    }

    @Test
    fun `a phone that brought a copy back never lost one of its own`() {
        phoneB.openAt(FIRST_DAY + 9.hours)
        clock.now = FIRST_DAY + 10.hours
        phoneA.bringBackCopyTakenAt(FIRST_DAY + 9.hours)
        phoneB.openAt(FIRST_DAY + 1.days + 9.hours)
        storage.dropAllBut(backupSnapshotName(FIRST_DAY + 1.days + 9.hours))

        assertEquals(CloudCopyStatus.SharedWithAnotherPhone(momentAt(FIRST_DAY + 9.hours)), phoneA.page())
    }

    @Test
    fun `the daily copy asks for no list but the one of its Retention`() {
        phoneA.openAt(FIRST_DAY + 9.hours)
        val before: Int = storage.listings

        phoneA.openAt(FIRST_DAY + 1.days + 9.hours)

        assertEquals(1, storage.listings - before)
    }

    @Test
    fun `the page asks for one list`() {
        phoneA.openAt(FIRST_DAY + 9.hours)
        val before: Int = storage.listings

        phoneA.page()

        assertEquals(1, storage.listings - before)
    }

    @Test
    fun `uploads that fail after choosing this phone keep no names`() {
        phoneA.orchestrator.keepThisPhone(FIRST_DAY)
        storage.isOffline = true

        repeat(3) { day: Int -> phoneA.openAt(FIRST_DAY + day.days + 9.hours) }

        assertEquals(emptySet(), phoneA.copyDecisions.namesWrittenHere(USER_ID))
    }

    private fun failOfflineAt(moment: Instant) {
        storage.isOffline = true
        phoneA.openAt(moment)
        storage.isOffline = false
    }

    private fun momentAt(takenAt: Instant): CopyMoment = CopyMoment(
        takenAt = takenAt.toLocalDateTime(TimeZone.UTC),
        today = clock.now.toLocalDateTime(TimeZone.UTC).date,
    )

    private fun upToDateAt(takenAt: Instant): CloudCopyStatus =
        CloudCopyStatus.UpToDate(momentAt(takenAt), hasSomethingToCopy = true)

    private fun notConfirmedAt(takenAt: Instant): CloudCopyStatus =
        CloudCopyStatus.NotConfirmed(momentAt(takenAt), hasSomethingToCopy = true)

    private fun liveOnBothPhones(days: Int) {
        repeat(days) { day: Int ->
            phoneA.openAt(FIRST_DAY + day.days + 9.hours)
            if (day == 0) phoneB.chooseThisPhone()
            phoneB.openAt(FIRST_DAY + day.days + 22.hours)
        }
    }

    private fun startedPhone(): PhoneOfTheAccount = PhoneOfTheAccount(storage, clock, scope).also { phone ->
        phone.orchestrator.start()
        phone.orchestrator.acknowledgeDestination(requestCycle = false)
    }

    private companion object {
        const val USER_ID: String = "ana"
        val FIRST_DAY: Instant = Instant.parse("2026-10-01T00:00:00Z")
        val LAST_DAY: Instant = FIRST_DAY + 59.days
    }
}
