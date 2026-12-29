package com.emm.justchill.feature.profile.cloud

import com.emm.justchill.core.domain.shared.backup.BackupFailureReason
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.testing.FakeCloudSnapshots
import com.emm.justchill.core.testing.FakeCopyOwnershipStore
import com.emm.justchill.core.testing.cloudSnapshotTakenAt
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class CloudCopyReaderAccountTest {

    private val controller = FakeBackupController(healthOf(madeOn(day = 27)))
    private val repository = FakeBackupRepository()
    private val snapshots = FakeCloudSnapshots(listOf(cloudSnapshotTakenAt(decemberAt(day = 27))))
    private val copyOwnership = FakeCopyOwnershipStore()
    private val reader: CloudCopyReader = cloudCopyReaderOver(
        controller = controller,
        repository = repository,
        snapshots = snapshots,
        copyOwnership = copyOwnership,
    )

    @Test
    fun `without the consent no list is asked for`() = runTest {
        controller.health.value = healthOf(madeOn(day = 27)).copy(canUploadToDestination = false)
        recorded()

        reader.onPageShown()

        assertEquals(0, snapshots.listings)
    }

    @Test
    fun `with no copy made here no list is asked for`() = runTest {
        controller.health.value = healthOf(mark = null)
        recorded()

        reader.onPageShown()

        assertEquals(0, snapshots.listings)
    }

    @Test
    fun `a page nobody has seen asks for no list`() = runTest {
        recorded()

        assertEquals(0, snapshots.listings)
    }

    @Test
    fun `each visit asks for one list, whatever is noted meanwhile`() = runTest {
        recorded()
        reader.onPageShown()

        repository.latestChange.value = decemberAt(day = 27, hour = 10).toMillis()
        repository.latestChange.value = decemberAt(day = 27, hour = 11).toMillis()
        assertEquals(1, snapshots.listings)
        reader.onPageShown()

        assertEquals(2, snapshots.listings)
    }

    @Test
    fun `a copy made while the page is hidden asks for no list`() = runTest {
        recorded()
        reader.onPageShown()
        reader.onPageHidden()

        controller.health.value = healthOf(madeOn(day = 28))

        assertEquals(1, snapshots.listings)
    }

    @Test
    fun `a copy made while the page is hidden is looked for on the way back`() = runTest {
        recorded()
        reader.onPageShown()
        reader.onPageHidden()
        controller.health.value = healthOf(madeOn(day = 28))

        reader.onPageShown()

        assertEquals(2, snapshots.listings)
    }

    @Test
    fun `coming back keeps the last answer until the new one arrives`() = runTest {
        val statuses: List<CloudCopyStatus> = recorded()
        reader.onPageShown()
        reader.onPageHidden()
        snapshots.listing = CompletableDeferred()

        reader.onPageShown()

        assertEquals(CloudCopyStatus.UpToDate(momentOn(day = 27), hasSomethingToCopy = true), statuses.last())
    }

    @Test
    fun `a new copy does not borrow the answer of the one before`() = runTest {
        val statuses: List<CloudCopyStatus> = recorded()
        reader.onPageShown()
        snapshots.listing = CompletableDeferred()

        controller.health.value = healthOf(madeOn(day = 28))

        assertEquals(CloudCopyStatus.Loading, statuses.last())
    }

    @Test
    fun `a look still running when the page hides is dropped`() = runTest {
        val answer: CompletableDeferred<Unit> = CompletableDeferred()
        snapshots.listing = answer
        val statuses: List<CloudCopyStatus> = recorded()
        reader.onPageShown()

        reader.onPageHidden()
        answer.complete(Unit)

        assertEquals(listOf<CloudCopyStatus>(CloudCopyStatus.Loading), statuses)
    }

    @Test
    fun `until the account answers nothing is claimed`() = runTest {
        snapshots.listing = CompletableDeferred()
        val statuses: List<CloudCopyStatus> = recorded()

        reader.onPageShown()

        assertEquals(listOf<CloudCopyStatus>(CloudCopyStatus.Loading), statuses)
    }

    @Test
    fun `an account that never answers leaves the copy not confirmed`() = runTest {
        snapshots.listing = CompletableDeferred()
        val statuses: List<CloudCopyStatus> = recorded()

        reader.onPageShown()
        testScheduler.advanceTimeBy(LONGER_THAN_A_LOOK)

        assertEquals(CloudCopyStatus.NotConfirmed(momentOn(day = 27), hasSomethingToCopy = true), statuses.last())
    }

    @Test
    fun `a copy taken since the last visit is told on the way back`() = runTest {
        copyOwnership.settleCopiesUntil("ana", decemberAt(day = 27).toMillis())
        val statuses: List<CloudCopyStatus> = recorded()
        reader.onPageShown()

        snapshots.copies = listOf(cloudSnapshotTakenAt(decemberAt(day = 27, hour = 22)))
        reader.onPageShown()

        assertEquals(
            listOf(
                CloudCopyStatus.Loading,
                CloudCopyStatus.UpToDate(momentOn(day = 27), hasSomethingToCopy = true),
                CloudCopyStatus.TakenByAnotherPhone(momentOn(day = 27)),
            ),
            statuses,
        )
    }

    @Test
    fun `a failure offline does not say that the copy before it is still there`() = runTest {
        controller.health.value = healthOf(madeOn(day = 27), failures = 1, reason = BackupFailureReason.Network)
        snapshots.listFailure = DomainException.NetworkUnavailable(IllegalStateException("offline"))
        val statuses: List<CloudCopyStatus> = recorded()

        reader.onPageShown()

        assertEquals(
            CloudCopyStatus.Failed(
                BackupFailureReason.Network,
                EarlierCopy.NotConfirmed(momentOn(day = 27), isStale = false),
            ),
            statuses.last(),
        )
    }

    @Test
    fun `a failure over a copy that another phone took says so`() = runTest {
        controller.health.value = healthOf(madeOn(day = 27), failures = 1, reason = BackupFailureReason.Network)
        copyOwnership.settleCopiesUntil("ana", decemberAt(day = 27).toMillis())
        snapshots.copies = listOf(cloudSnapshotTakenAt(decemberAt(day = 27, hour = 22)))
        val statuses: List<CloudCopyStatus> = recorded()

        reader.onPageShown()

        assertEquals(
            CloudCopyStatus.Failed(BackupFailureReason.Network, EarlierCopy.TakenByAnotherPhone),
            statuses.last(),
        )
    }

    private fun TestScope.recorded(): List<CloudCopyStatus> {
        val statuses: MutableList<CloudCopyStatus> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { reader().toList(statuses) }
        return statuses
    }
}

private const val LONGER_THAN_A_LOOK: Long = 11_000L
