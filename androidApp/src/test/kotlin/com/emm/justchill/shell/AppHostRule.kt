package com.emm.justchill.shell

import com.emm.justchill.core.appModules
import com.emm.justchill.core.preferences.AppPreferences
import com.emm.justchill.core.testPlatformModule
import kotlinx.datetime.TimeZoneContext
import org.junit.rules.ExternalResource
import org.koin.core.KoinApplication
import org.koin.core.module.Module
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import kotlin.time.Clock
import kotlin.time.Instant

class AppHostRule(private val overrides: Module = module { }) : ExternalResource() {

    lateinit var app: KoinApplication
        private set

    private val midAugust: Clock = object : Clock {
        override fun now(): Instant = Instant.parse("2026-08-15T15:00:00Z")
    }

    private val hostModule: Module = module {
        factory<Clock> { midAugust }
        factory { TimeZoneContext.System.get("America/Lima") }
    }

    inline fun <reified T : Any> get(): T = app.koin.get()

    override fun before() {
        app = koinApplication { modules(appModules(testPlatformModule) + hostModule + overrides) }
        get<AppPreferences>().firstLaunchSeen = true
    }

    override fun after() {
        app.close()
    }
}
