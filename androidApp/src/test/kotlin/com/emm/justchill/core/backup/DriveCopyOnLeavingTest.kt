package com.emm.justchill.core.backup

import android.content.Context
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.work.NetworkType
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.WorkManagerTestInitHelper
import com.emm.justchill.InstalledGraphRule
import com.emm.justchill.core.domain.account.AccountRepository
import com.emm.justchill.core.domain.account.AccountType
import com.emm.justchill.core.domain.account.AccountUpsert
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.backup.DriveCopies
import com.emm.justchill.core.domain.shared.backup.DriveCopyMemory
import com.emm.justchill.core.domain.shared.backup.LedgerCopier
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.testing.FakeDriveCopies
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

private const val ORDERS: String = "copy-to-drive"

@RunWith(RobolectricTestRunner::class)
class DriveCopyOnLeavingTest {

    private val context: Context = RuntimeEnvironment.getApplication()
    private val drive = FakeDriveCopies()
    private var now: Instant = Instant.parse("2026-12-30T15:00:00Z")

    @get:Rule
    val installed = InstalledGraphRule(
        module {
            single<DriveCopies> { drive }
            factory<Clock> {
                object : Clock {
                    override fun now(): Instant {
                        now += 1.minutes
                        return now
                    }
                }
            }
        },
    )

    private val workManager: WorkManager
        get() = WorkManager.getInstance(context)

    @Before
    fun setUp() {
        WorkManagerTestInitHelper.initializeTestWorkManager(context)
        installed.host.get<DriveCopyMemory>().turnOn()
    }

    @After
    fun tearDown() {
        WorkManagerTestInitHelper.closeWorkDatabase()
    }

    @Test
    fun `leaving after a change orders one copy for when there is network`() = runBlocking {
        createAccount("Yape")

        leaveTheApp()

        val order: WorkInfo = orders().single()
        assertEquals(NetworkType.CONNECTED, order.constraints.requiredNetworkType)
        assertEquals(WorkInfo.State.ENQUEUED, order.state)
        assertEquals(0, drive.requestCount)

        runWithNetwork(order)

        assertEquals(1, drive.names.size)
    }

    @Test
    fun `leaving again before it runs does not make two copies`() = runBlocking {
        createAccount("Yape")
        leaveTheApp()
        leaveTheApp()
        var uploads: Int = 0
        drive.beforeSaving = { uploads++ }

        runEveryOrder()

        assertEquals(1, uploads)
    }

    @Test
    fun `leaving with nothing new since the last copy orders nothing`() = runBlocking {
        createAccount("Yape")
        installed.host.get<LedgerCopier>().copyIfPending()

        leaveTheApp()

        assertEquals(emptyList(), orders())
    }

    @Test
    fun `a change written while a copy goes up gets its own, and that copy is not cut`() = runBlocking {
        createAccount("Yape")
        leaveTheApp()
        var uploads: Int = 0
        drive.beforeSaving = {
            uploads++
            if (uploads == 1) {
                createAccount("Plin")
                leaveTheApp()
            }
        }

        runEveryOrder()

        assertEquals(2, uploads)
        assertEquals(setOf(WorkInfo.State.SUCCEEDED), orders().map { order: WorkInfo -> order.state }.toSet())
        assertFalse(installed.host.get<LedgerCopier>().isCopyPending())
    }

    @Test
    fun `an order that failed does not stop the one of the next leaving`() = runBlocking {
        createAccount("Yape")
        drive.beforeSaving = { throw DomainException.DriveFull() }
        leaveTheApp()
        runEveryOrder()
        drive.beforeSaving = {}

        leaveTheApp()

        assertEquals(listOf(WorkInfo.State.ENQUEUED), orders().map { order: WorkInfo -> order.state })
        runEveryOrder()
        assertEquals(1, drive.names.size)
    }

    private suspend fun createAccount(name: String): Unit = installed.host.get<AccountRepository>().create(
        AccountUpsert(AccountId(name), name, AccountType.Cash),
    )

    private suspend fun leaveTheApp() {
        val scope: CoroutineScope = CoroutineScope(Dispatchers.Default + Job())
        DriveCopyOnLeaving(installed.host.get(), workManager, scope).onStop(ProcessLifecycleOwner.get())
        scope.coroutineContext.job.children.forEach { leaving: Job -> leaving.join() }
    }

    private suspend fun orders(): List<WorkInfo> = workManager.getWorkInfosForUniqueWorkFlow(ORDERS).first()

    private suspend fun runEveryOrder() {
        while (true) {
            val next: WorkInfo = orders().find { order: WorkInfo -> order.state == WorkInfo.State.ENQUEUED } ?: return
            runWithNetwork(next)
        }
    }

    private suspend fun runWithNetwork(order: WorkInfo) {
        checkNotNull(WorkManagerTestInitHelper.getTestDriver(context)).setAllConstraintsMet(order.id)
        val _: WorkInfo? = withTimeout(10.seconds) {
            workManager.getWorkInfoByIdFlow(order.id).first { info: WorkInfo? -> info?.state?.isFinished == true }
        }
    }
}
