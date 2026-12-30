package com.emm.justchill

import android.app.Application
import com.emm.justchill.core.androidPlatformModule
import com.emm.justchill.core.appModules
import com.emm.justchill.core.bootstrapAppGraph
import com.emm.justchill.core.crash.sendCrashesWithoutMessages
import com.emm.justchill.core.platform.CurrentActivityHolder
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin

class EmmApp : Application() {

    override fun onCreate() {
        super.onCreate()
        sendCrashesWithoutMessages()
        val koinApp = startKoin {
            androidLogger()
            androidContext(this@EmmApp)
            modules(appModules(androidPlatformModule))
        }

        registerActivityLifecycleCallbacks(koinApp.koin.get<CurrentActivityHolder>())

        bootstrapAppGraph(koinApp.koin)
    }
}
