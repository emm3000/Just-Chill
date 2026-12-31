package com.emm.justchill

import android.app.Application
import androidx.lifecycle.ProcessLifecycleOwner
import com.emm.justchill.core.androidPlatformModule
import com.emm.justchill.core.appModules
import com.emm.justchill.core.backup.DriveCopyOnLeaving
import com.emm.justchill.core.bootstrapAppGraph
import com.emm.justchill.core.crash.sendCrashesWithoutMessages
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.KoinApplication
import org.koin.core.context.startKoin

class EmmApp : Application() {

    override fun onCreate() {
        super.onCreate()
        sendCrashesWithoutMessages()
        val koinApp: KoinApplication = startKoin {
            androidLogger()
            androidContext(this@EmmApp)
            modules(appModules(androidPlatformModule))
        }

        bootstrapAppGraph(koinApp.koin)
        ProcessLifecycleOwner.get().lifecycle.addObserver(koinApp.koin.get<DriveCopyOnLeaving>())
    }
}
