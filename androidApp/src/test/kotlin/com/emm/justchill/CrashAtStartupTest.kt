package com.emm.justchill

import android.app.Application
import android.content.Context
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.util.ReflectionHelpers
import org.robolectric.util.ReflectionHelpers.ClassParameter
import kotlin.concurrent.thread
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class CrashAtStartupTest {

    private val crashes: MutableList<Throwable> = mutableListOf()
    private val installed: Thread.UncaughtExceptionHandler? = Thread.getDefaultUncaughtExceptionHandler()

    @Before
    fun setUp() {
        Thread.setDefaultUncaughtExceptionHandler { _: Thread, error: Throwable -> crashes += error }
        startKoin { }
    }

    @After
    fun tearDown() {
        stopKoin()
        Thread.setDefaultUncaughtExceptionHandler(installed)
    }

    @Test
    fun `a start that breaks on its graph crashes without a message`() {
        val app: Application = EmmApp()
        ReflectionHelpers.callInstanceMethod<Unit>(
            app,
            "attachBaseContext",
            ClassParameter.from(Context::class.java, RuntimeEnvironment.getApplication()),
        )

        thread { app.onCreate() }.join()

        assertEquals("org.koin.core.error.KoinApplicationAlreadyStartedException", crashes.single().message)
    }
}
