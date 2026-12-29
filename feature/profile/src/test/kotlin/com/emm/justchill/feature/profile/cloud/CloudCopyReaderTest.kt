package com.emm.justchill.feature.profile.cloud

import com.emm.justchill.core.domain.auth.SessionStatus
import com.emm.justchill.core.domain.shared.backup.BackupFailureReason
import com.emm.justchill.core.domain.shared.backup.BackupHealth
import com.emm.justchill.core.domain.shared.backup.BackupMark
import com.emm.justchill.core.testing.untouchedLedgerCheck
import com.emm.justchill.feature.profile.identity.FakeAuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import org.junit.Test
import kotlin.test.assertEquals

class CloudCopyReaderTest {

    private val controller = FakeBackupController(healthOf(mark = null))
    private val auth = FakeAuthRepository()
    private val repository = FakeBackupRepository()
    private val today: MutableStateFlow<LocalDate> = MutableStateFlow(dec27)

    private val reader: CloudCopyReader = readerOver()

    @Test
    fun `a session still being read says nothing about the copy`() = runTest {
        auth.sessionStatus.value = SessionStatus.Initializing

        assertEquals(CloudCopyStatus.Loading, statusNow())
    }

    @Test
    fun `signed out it needs an account, whatever the last upload was`() = runTest {
        auth.sessionStatus.value = SessionStatus.NotAuthenticated
        controller.isBackingUp.value = true

        assertEquals(CloudCopyStatus.NeedsAccount, statusNow())
    }

    @Test
    fun `without the consent it is pending, even while a cycle runs`() = runTest {
        controller.health.value = healthOf(madeOn(day = 20)).copy(canUploadToDestination = false)
        controller.isBackingUp.value = true

        assertEquals(CloudCopyStatus.ConsentPending, statusNow())
    }

    @Test
    fun `an upload under way wins over the failures before it`() = runTest {
        controller.health.value = healthOf(madeOn(day = 20), failures = 2, reason = BackupFailureReason.Network)
        controller.isBackingUp.value = true

        assertEquals(CloudCopyStatus.Uploading, statusNow())
    }

    @Test
    fun `copies still to decide about win over a cycle and over the failures before it`() = runTest {
        controller.health.value = healthOf(mark = null, failures = 2, reason = BackupFailureReason.Network)
            .copy(isAwaitingCopyDecision = true)
        controller.isBackingUp.value = true

        assertEquals(CloudCopyStatus.AwaitingDecision, statusNow())
    }

    @Test
    fun `with nothing noted and no record there is nothing to copy`() = runTest {
        assertEquals(CloudCopyStatus.NothingToCopy, statusNow(readerOver(isUntouched = true)))
    }

    @Test
    fun `something noted and no record is a first copy still to make`() = runTest {
        assertEquals(CloudCopyStatus.NotMadeYet, statusNow())
    }

    @Test
    fun `a copy of today is up to date`() = runTest {
        controller.health.value = healthOf(madeOn(day = 27))

        assertEquals(CloudCopyStatus.UpToDate(momentOn(day = 27), hasSomethingToCopy = true), statusNow())
    }

    @Test
    fun `over an untouched ledger a copy is up to date with nothing to add`() = runTest {
        controller.health.value = healthOf(madeOn(day = 15))
        repository.latestChange.value = decemberAt(day = 20).toMillis()

        assertEquals(
            CloudCopyStatus.UpToDate(momentOn(day = 15), hasSomethingToCopy = false),
            statusNow(readerOver(isUntouched = true)),
        )
    }

    @Test
    fun `three days with something new are not old yet`() = runTest {
        controller.health.value = healthOf(madeOn(day = 24))
        repository.latestChange.value = decemberAt(day = 25).toMillis()

        assertEquals(CloudCopyStatus.UpToDate(momentOn(day = 24), hasSomethingToCopy = true), statusNow())
    }

    @Test
    fun `four days with something new are old`() = runTest {
        controller.health.value = healthOf(madeOn(day = 23))
        repository.latestChange.value = decemberAt(day = 25).toMillis()

        assertEquals(CloudCopyStatus.Stale(momentOn(day = 23)), statusNow())
    }

    @Test
    fun `an old copy with nothing new after it is up to date`() = runTest {
        controller.health.value = healthOf(madeOn(day = 1))
        repository.latestChange.value = decemberAt(day = 1).toMillis()

        assertEquals(CloudCopyStatus.UpToDate(momentOn(day = 1), hasSomethingToCopy = true), statusNow())
    }

    @Test
    fun `a copy brought back is the one of its own day, not of the day it came`() = runTest {
        controller.health.value = healthOf(broughtBackToday(takenOn = 20))

        assertEquals(CloudCopyStatus.BroughtBack(momentOn(day = 20), hasSomethingToCopy = true), statusNow())
    }

    @Test
    fun `the first failure keeps saying which copy is still there`() = runTest {
        controller.health.value = healthOf(madeOn(day = 26), failures = 1, reason = BackupFailureReason.Network)

        assertEquals(
            CloudCopyStatus.Failed(
                BackupFailureReason.Network,
                EarlierCopy.Kept(momentOn(day = 26), isStale = false),
            ),
            statusNow(),
        )
    }

    @Test
    fun `a failure over an old copy says the copy is old`() = runTest {
        controller.health.value = healthOf(madeOn(day = 15), failures = 3, reason = BackupFailureReason.Unauthorized)
        repository.latestChange.value = decemberAt(day = 26).toMillis()

        assertEquals(
            CloudCopyStatus.Failed(
                BackupFailureReason.Unauthorized,
                EarlierCopy.Kept(momentOn(day = 15), isStale = true),
            ),
            statusNow(),
        )
    }

    @Test
    fun `over an untouched ledger a failure lost nothing`() = runTest {
        controller.health.value = healthOf(madeOn(day = 26), failures = 1, reason = BackupFailureReason.Network)

        assertEquals(
            CloudCopyStatus.UpToDate(momentOn(day = 26), hasSomethingToCopy = false),
            statusNow(readerOver(isUntouched = true)),
        )
    }

    @Test
    fun `a failure with no record has no copy to name`() = runTest {
        controller.health.value = healthOf(mark = null, failures = 1, reason = BackupFailureReason.Network)

        assertEquals(CloudCopyStatus.Failed(BackupFailureReason.Network, EarlierCopy.NoRecord), statusNow())
    }

    @Test
    fun `a ledger that cannot be read claims no health`() = runTest {
        controller.health.value = healthOf(madeOn(day = 15))
        repository.canReadChanges = false

        assertEquals(CloudCopyStatus.Unreadable, statusNow())
    }

    @Test
    fun `a failure is kept when the ledger cannot be read`() = runTest {
        controller.health.value = healthOf(madeOn(day = 15), failures = 1, reason = BackupFailureReason.Network)
        repository.canReadChanges = false

        assertEquals(CloudCopyStatus.Failed(BackupFailureReason.Network, EarlierCopy.Unread), statusNow())
    }

    @Test
    fun `reading again after a failed read answers`() = runTest {
        controller.health.value = healthOf(madeOn(day = 23))
        repository.canReadChanges = false
        val statuses: List<CloudCopyStatus> = recorded()

        repository.canReadChanges = true
        reader.readAgain()

        assertEquals(
            listOf(
                CloudCopyStatus.Loading,
                CloudCopyStatus.Unreadable,
                CloudCopyStatus.Loading,
                CloudCopyStatus.UpToDate(momentOn(day = 23), hasSomethingToCopy = true),
            ),
            statuses,
        )
    }

    @Test
    fun `a movement saved after an old copy makes it stale`() = runTest {
        controller.health.value = healthOf(madeOn(day = 15))
        val statuses: List<CloudCopyStatus> = recorded()

        repository.latestChange.value = decemberAt(day = 27).toMillis()

        assertEquals(CloudCopyStatus.UpToDate(momentOn(day = 15), hasSomethingToCopy = true), statuses[1])
        assertEquals(CloudCopyStatus.Stale(momentOn(day = 15)), statuses.last())
    }

    @Test
    fun `midnight ages the copy`() = runTest {
        controller.health.value = healthOf(madeOn(day = 24))
        repository.latestChange.value = decemberAt(day = 25).toMillis()
        val statuses: List<CloudCopyStatus> = recorded()

        today.value = LocalDate(2026, Month.DECEMBER, 28)

        assertEquals(CloudCopyStatus.UpToDate(momentOn(day = 24), hasSomethingToCopy = true), statuses[1])
        assertEquals(
            CloudCopyStatus.Stale(CopyMoment(decemberAt(day = 24), LocalDate(2026, Month.DECEMBER, 28))),
            statuses.last(),
        )
    }

    @Test
    fun `changes that cannot be observed still let the upload be followed`() = runTest {
        repository.canObserveChanges = false
        val statuses: List<CloudCopyStatus> = recorded()

        controller.isBackingUp.value = true

        assertEquals(
            listOf(CloudCopyStatus.Loading, CloudCopyStatus.NotMadeYet, CloudCopyStatus.Uploading),
            statuses,
        )
    }

    @Test
    fun `a session that ends takes the copy with it`() = runTest {
        controller.health.value = healthOf(madeOn(day = 27))
        val statuses: List<CloudCopyStatus> = recorded()

        auth.sessionStatus.value = SessionStatus.NotAuthenticated
        controller.health.value = BackupHealth.None

        assertEquals(CloudCopyStatus.NeedsAccount, statuses.last())
    }

    private fun broughtBackToday(takenOn: Int): BackupMark = BackupMark(
        snapshotTakenAt = decemberAt(takenOn).toMillis(),
        recordedAt = decemberAt(day = 27).toMillis(),
        holdsWholeLedger = true,
    )

    private fun readerOver(isUntouched: Boolean = false): CloudCopyReader = if (isUntouched) {
        cloudCopyReaderOver(auth, controller, repository, untouchedLedgerCheck(), today)
    } else {
        cloudCopyReaderOver(auth = auth, controller = controller, repository = repository, today = today)
    }

    private fun TestScope.statusNow(of: CloudCopyReader = reader): CloudCopyStatus = recorded(of).last()

    private fun TestScope.recorded(of: CloudCopyReader = reader): List<CloudCopyStatus> {
        val statuses: MutableList<CloudCopyStatus> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { of().toList(statuses) }
        of.onPageShown()
        return statuses
    }
}
