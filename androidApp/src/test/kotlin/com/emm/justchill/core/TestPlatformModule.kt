package com.emm.justchill.core

import app.cash.sqldelight.db.SqlDriver
import com.emm.justchill.core.SupabaseConfig
import com.emm.justchill.core.backup.FlavorBackupAvailability
import com.emm.justchill.core.database.JustChillDatabase
import com.emm.justchill.core.database.provideDb
import com.emm.justchill.core.di.durableSettingsQualifier
import com.emm.justchill.core.domain.shared.backup.BackupAvailability
import com.emm.justchill.core.domain.shared.logging.DiagnosticsLogger
import com.emm.justchill.core.testing.NoOpDiagnosticsLogger
import com.emm.justchill.feature.auth.GoogleSignInLauncher
import com.emm.justchill.feature.auth.GoogleSignInResult
import com.russhwolf.settings.MapSettings
import com.russhwolf.settings.Settings
import io.github.jan.supabase.auth.SessionManager
import io.github.jan.supabase.auth.SettingsSessionManager
import org.koin.core.module.Module
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.factoryOf
import org.koin.core.qualifier.named
import org.koin.dsl.module
import org.koin.dsl.onClose
import kotlin.time.TimeSource

val testPlatformModule: Module = module {

    single<SqlDriver> {
        val driver: SqlDriver = inMemorySqliteDriver()
        JustChillDatabase.Schema.create(driver)
        driver
    } onClose { it?.close() }
    single { provideDb(get()) }

    single<Settings> { MapSettings() }

    single<Settings>(durableSettingsQualifier) { get<Settings>() }

    single<SessionManager> { SettingsSessionManager(MapSettings()) }

    single<DiagnosticsLogger> { NoOpDiagnosticsLogger() }

    single<TimeSource> { TimeSource.Monotonic }

    single(named("appVersion")) { "0.0.0-test" }

    single(named("googleServerClientId")) { "" }

    single { SupabaseConfig.withOfflineFallback(url = "", anonKey = "") }

    single<BackupAvailability> { FlavorBackupAvailability() }

    factoryOf(::NoOpGoogleSignInLauncher) { bind<GoogleSignInLauncher>() }
}

private class NoOpGoogleSignInLauncher : GoogleSignInLauncher {
    override suspend fun signIn(serverClientId: String): GoogleSignInResult =
        GoogleSignInResult.Failure(IllegalStateException("Google Sign-In is not available in tests"))
}
