package com.emm.justchill

import android.app.Application
import android.util.Log
import com.emm.justchill.core.androidPlatformModule
import com.emm.justchill.core.appModules
import com.emm.justchill.core.bootstrapAppGraph
import com.emm.justchill.core.crash.sendCrashesWithoutMessages
import com.emm.justchill.core.ioDispatcher
import com.emm.justchill.core.platform.CurrentActivityHolder
import com.emm.justchill.core.session.KeystoreSessionManager
import com.emm.justchill.core.shortcuts.ComboShortcutRetirement
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.Koin
import org.koin.core.context.startKoin

private const val TAG = "JustChill"

internal fun crashProofScope(onFailure: (Throwable) -> Unit): CoroutineScope =
    CoroutineScope(SupervisorJob() + CoroutineExceptionHandler { _, error -> onFailure(error) })

class EmmApp : Application() {

    private val startupScope: CoroutineScope =
        crashProofScope { error -> Log.w(TAG, "Startup task failed", error) }

    override fun onCreate() {
        super.onCreate()
        sendCrashesWithoutMessages()
        val koinApp = startKoin {
            androidLogger()
            androidContext(this@EmmApp)
            modules(appModules(androidPlatformModule))
        }

        registerActivityLifecycleCallbacks(koinApp.koin.get<CurrentActivityHolder>())

        sweepLegacySession(koinApp.koin)

        bootstrapAppGraph(koinApp.koin)

        retireComboShortcuts(koinApp.koin)
    }

    private fun sweepLegacySession(koin: Koin) {
        startupScope.launch {
            withContext(ioDispatcher) {
                koin.get<KeystoreSessionManager>().sweepLegacySession()
            }
        }
    }

    private fun retireComboShortcuts(koin: Koin) {
        startupScope.launch {
            withContext(ioDispatcher) {
                koin.get<ComboShortcutRetirement>().retire()
            }
        }
    }
}
