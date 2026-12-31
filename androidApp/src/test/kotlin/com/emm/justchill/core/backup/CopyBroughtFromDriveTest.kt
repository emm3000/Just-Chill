package com.emm.justchill.core.backup

import com.emm.justchill.core.domain.account.AccountRepository
import com.emm.justchill.core.domain.account.AccountUpsert
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.backup.CopyOrigin
import com.emm.justchill.core.domain.shared.backup.DatedSnapshot
import com.emm.justchill.core.domain.shared.backup.DriveCopies
import com.emm.justchill.core.domain.shared.backup.DriveCopy
import com.emm.justchill.core.domain.shared.backup.DriveCopyMemory
import com.emm.justchill.core.domain.shared.backup.DriveCopyReader
import com.emm.justchill.core.domain.shared.backup.LedgerCopier
import com.emm.justchill.core.domain.shared.backup.LocalSnapshot
import com.emm.justchill.core.domain.shared.backup.RestoreOutcome
import com.emm.justchill.core.domain.shared.backup.RestoreSnapshotUseCase
import com.emm.justchill.core.domain.shared.backup.SnapshotFile
import com.emm.justchill.core.domain.shared.backup.SnapshotStore
import com.emm.justchill.core.domain.shared.backup.preview.PreviewRestoreUseCase
import com.emm.justchill.core.testing.FakeDriveCopies
import com.emm.justchill.shell.AppHostRule
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

@RunWith(RobolectricTestRunner::class)
class CopyBroughtFromDriveTest {

    private val drive = FakeDriveCopies()
    private var now: Instant = Instant.parse("2026-12-30T15:00:00Z")

    @get:Rule
    val phone = AppHostRule(
        module {
            single<DriveCopies> { drive }
            factory<Clock> {
                object : Clock {
                    override fun now(): Instant = now
                }
            }
        },
    )

    private val store: SnapshotStore
        get() = phone.get()
    private val copier: LedgerCopier
        get() = phone.get()

    @Before
    fun turnCopiesOn() {
        phone.get<DriveCopyMemory>().turnOn()
    }

    @Test
    fun `a file made by the upload comes back as the ledger it was made from`() = runBlocking {
        val sent: LocalSnapshot = sendCopyWith("Yape")
        createAccount("Plin")

        bring(onlyCopy(), CopyOrigin.Drive)

        assertEquals(sent, store.export())
    }

    @Test
    fun `an older ledger brought back is still to be copied, though a later one was copied today`() = runBlocking {
        CopyOrigin.entries.forEach { origin: CopyOrigin ->
            sendCopyWith("older, $origin")
            val older: DatedSnapshot = open(drive.all().last())
            now += 1.hours
            sendCopyWith("newer, $origin")
            now += 1.minutes

            replaceWith(older, origin)

            assertTrue(copier.isCopyPending(), "$origin")
            now += 1.hours
        }
    }

    @Test
    fun `a ledger brought back once a fast clock is right is still to be copied`() = runBlocking {
        CopyOrigin.entries.forEach { origin: CopyOrigin ->
            sendCopyWith("older, $origin")
            val older: DatedSnapshot = open(drive.all().last())
            val rightHour: Instant = now + 1.minutes
            now += 2.hours
            sendCopyWith("newer, $origin")
            now = rightHour

            replaceWith(older, origin)
            now += 3.hours

            assertTrue(copier.isCopyPending(), "$origin")
        }
    }

    @Test
    fun `a ledger that lands while the one before goes up is still to be copied`() = runBlocking {
        sendCopyWith("older")
        val older: DatedSnapshot = open(onlyCopy())
        now += 1.hours
        createAccount("newer")
        drive.beforeSaving = {
            now += 1.minutes
            replaceWith(older, CopyOrigin.Drive)
        }

        copier.copyIfPending()

        assertEquals(older.content, store.export())
        assertTrue(copier.isCopyPending())
        drive.beforeSaving = {}
        now += 1.minutes
        copier.copyIfPending()
        assertEquals(older.content, open(drive.all().last()).content)
    }

    private suspend fun sendCopyWith(account: String): LocalSnapshot {
        createAccount(account)
        copier.copyNow()
        return store.export()
    }

    private suspend fun createAccount(name: String): Unit =
        phone.get<AccountRepository>().create(AccountUpsert(AccountId(name), name))

    private suspend fun onlyCopy(): DriveCopy = drive.all().single()

    private suspend fun open(copy: DriveCopy): DatedSnapshot =
        assertIs<SnapshotFile.Copy>(phone.get<DriveCopyReader>().read(copy)).snapshot

    private suspend fun bring(copy: DriveCopy, origin: CopyOrigin): Unit = replaceWith(open(copy), origin)

    private suspend fun replaceWith(copy: DatedSnapshot, origin: CopyOrigin) {
        val outcome: RestoreOutcome =
            phone.get<RestoreSnapshotUseCase>()(copy, phone.get<PreviewRestoreUseCase>()(copy), origin)
        assertIs<RestoreOutcome.Restored>(outcome)
    }
}
