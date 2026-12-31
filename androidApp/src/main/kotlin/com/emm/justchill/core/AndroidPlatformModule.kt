package com.emm.justchill.core

import android.content.Context
import android.content.SharedPreferences
import androidx.work.WorkManager
import com.emm.justchill.BuildConfig
import com.emm.justchill.core.backup.DrivePermissionAccess
import com.emm.justchill.core.backup.FlavorBackupAvailability
import com.emm.justchill.core.backup.SavedDriveCopyMemory
import com.emm.justchill.core.backup.drive.DefaultDriveCopies
import com.emm.justchill.core.backup.drive.DrivePermission
import com.emm.justchill.core.crash.CrashReportingDiagnosticsLogger
import com.emm.justchill.core.database.provideDb
import com.emm.justchill.core.database.provideSqlDriver
import com.emm.justchill.core.domain.shared.backup.BackupAvailability
import com.emm.justchill.core.domain.shared.backup.DriveCopies
import com.emm.justchill.core.domain.shared.backup.DriveCopyMemory
import com.emm.justchill.core.domain.shared.logging.DiagnosticsLogger
import com.emm.justchill.core.platform.DeviceTimeSource
import com.emm.justchill.feature.profile.drive.GoogleDriveAccess
import com.google.android.gms.auth.api.identity.Identity
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.core.qualifier.named
import org.koin.dsl.module
import kotlin.time.TimeSource

internal const val PREFS_NAME: String = "justchill_prefs"
private const val DRIVE_COPY_PREFS_NAME: String = "justchill_cloud_copy"

val androidPlatformModule = module {

    single { provideSqlDriver(androidContext()) }
    single { provideDb(get()) }

    single<SharedPreferences> { androidContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }

    single<TimeSource> { DeviceTimeSource }

    single<DiagnosticsLogger> { CrashReportingDiagnosticsLogger() }

    single(named("appVersion")) { BuildConfig.VERSION_NAME }

    singleOf(::FlavorBackupAvailability) { bind<BackupAvailability>() }

    single<DriveCopyMemory> {
        SavedDriveCopyMemory(androidContext().getSharedPreferences(DRIVE_COPY_PREFS_NAME, Context.MODE_PRIVATE), get())
    }

    single { DrivePermission(Identity.getAuthorizationClient(androidContext())) }
    singleOf(::DefaultDriveCopies) { bind<DriveCopies>() }
    singleOf(::DrivePermissionAccess) { bind<GoogleDriveAccess>() }

    single { WorkManager.getInstance(androidContext()) }
}
