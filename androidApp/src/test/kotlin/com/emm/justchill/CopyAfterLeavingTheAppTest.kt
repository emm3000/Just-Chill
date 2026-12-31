package com.emm.justchill

import android.app.Application
import android.content.Context
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.WorkManagerTestInitHelper
import com.emm.justchill.core.backup.DriveCopyOnLeaving
import com.emm.justchill.core.domain.account.AccountRepository
import com.emm.justchill.core.domain.account.AccountUpsert
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.backup.DriveCopyMemory
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.Koin
import org.koin.core.context.GlobalContext
import org.koin.core.context.stopKoin
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.util.ReflectionHelpers
import org.robolectric.util.ReflectionHelpers.ClassParameter
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds

@RunWith(RobolectricTestRunner::class)
class CopyAfterLeavingTheAppTest {

    private val context: Context = RuntimeEnvironment.getApplication()
    private val lifecycle: Lifecycle = ProcessLifecycleOwner.get().lifecycle
    private val installedHandler: Thread.UncaughtExceptionHandler? = Thread.getDefaultUncaughtExceptionHandler()
    private val koin: Koin
        get() = GlobalContext.get()

    @Before
    fun openTheApp() {
        WorkManagerTestInitHelper.initializeTestWorkManager(context)
        val app: Application = EmmApp()
        ReflectionHelpers.callInstanceMethod<Unit>(
            app,
            "attachBaseContext",
            ClassParameter.from(Context::class.java, context),
        )
        app.onCreate()
    }

    @After
    fun tearDown() {
        lifecycle.removeObserver(koin.get<DriveCopyOnLeaving>())
        stopKoin()
        WorkManagerTestInitHelper.closeWorkDatabase()
        Thread.setDefaultUncaughtExceptionHandler(installedHandler)
    }

    @Test
    fun `leaving the installed app with a change orders its copy`() = runBlocking {
        koin.get<DriveCopyMemory>().turnOn()
        koin.get<AccountRepository>().create(AccountUpsert(AccountId("yape"), "Yape"))

        (lifecycle as LifecycleRegistry).handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycle.handleLifecycleEvent(Lifecycle.Event.ON_STOP)

        val orders: List<WorkInfo> = withTimeout(10.seconds) {
            WorkManager.getInstance(context).getWorkInfosForUniqueWorkFlow("copy-to-drive").first { it.isNotEmpty() }
        }
        assertEquals(WorkInfo.State.ENQUEUED, orders.single().state)
    }
}
