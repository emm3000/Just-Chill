package com.emm.justchill.shell

import android.content.Context
import android.os.Looper
import com.emm.justchill.core.CommitHash
import com.emm.justchill.core.appModules
import com.emm.justchill.core.closeGraph
import com.emm.justchill.core.domain.auth.AuthRepository
import com.emm.justchill.core.preferences.AppPreferences
import com.emm.justchill.core.testPlatformModule
import com.russhwolf.settings.SettingsInitializer
import io.mockk.mockk
import kotlinx.datetime.TimeZoneContext
import org.junit.rules.ExternalResource
import org.koin.core.KoinApplication
import org.koin.core.module.Module
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.robolectric.Shadows.shadowOf
import java.util.concurrent.CompletableFuture
import kotlin.time.Clock
import kotlin.time.Instant

class AppHostRule(private val overrides: Module = module { }) : ExternalResource() {

    lateinit var app: KoinApplication
        private set

    private val midAugust: Clock = object : Clock {
        override fun now(): Instant = Instant.parse("2026-08-15T15:00:00Z")
    }

    private val hostModule: Module = module {
        single { CommitHash("test") }
        factory<Clock> { midAugust }
        factory { TimeZoneContext.System.get("America/Lima") }
        factory<AuthRepository> { HeldSignInRepository() }
    }

    inline fun <reified T : Any> get(): T = app.koin.get()

    override fun before() {
        SettingsInitializer().create(mockk<Context>(relaxed = true))
        app = koinApplication { modules(appModules(testPlatformModule) + hostModule + overrides) }
        get<AppPreferences>().firstLaunchSeen = true
    }

    override fun after() {
        val closing: CompletableFuture<Void> = CompletableFuture.runAsync { app.koin.closeGraph() }
        while (!closing.isDone) runWhatClosingPostsToMain()
        closing.join()
    }

    private fun runWhatClosingPostsToMain() {
        shadowOf(Looper.getMainLooper()).idle()
        Thread.sleep(1)
    }
}
