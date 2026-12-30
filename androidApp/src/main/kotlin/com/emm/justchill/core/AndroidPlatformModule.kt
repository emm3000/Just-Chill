package com.emm.justchill.core

import android.content.Context
import com.emm.justchill.BuildConfig
import com.emm.justchill.core.backup.FlavorBackupAvailability
import com.emm.justchill.core.crash.CrashReportingDiagnosticsLogger
import com.emm.justchill.core.database.provideDb
import com.emm.justchill.core.database.provideSqlDriver
import com.emm.justchill.core.di.durableSettingsQualifier
import com.emm.justchill.core.domain.shared.backup.BackupAvailability
import com.emm.justchill.core.domain.shared.logging.DiagnosticsLogger
import com.emm.justchill.core.platform.DeviceTimeSource
import com.russhwolf.settings.Settings
import com.russhwolf.settings.SharedPreferencesSettings
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.core.qualifier.named
import org.koin.dsl.module
import kotlin.time.TimeSource

internal const val PREFS_NAME: String = "justchill_prefs"
internal const val CLOUD_COPY_PREFS_NAME: String = "justchill_cloud_copy"

val androidPlatformModule = module {

    single { provideSqlDriver(androidContext()) }
    single { provideDb(get()) }

    single<Settings> {
        SharedPreferencesSettings(androidContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE))
    }

    single<Settings>(durableSettingsQualifier) {
        SharedPreferencesSettings(
            androidContext().getSharedPreferences(CLOUD_COPY_PREFS_NAME, Context.MODE_PRIVATE),
            commit = true,
        )
    }

    single<TimeSource> { DeviceTimeSource }

    single<DiagnosticsLogger> { CrashReportingDiagnosticsLogger() }

    single(named("appVersion")) { BuildConfig.VERSION_NAME }

    singleOf(::FlavorBackupAvailability) { bind<BackupAvailability>() }
}
