package com.emm.justchill.core

import android.content.SharedPreferences
import androidx.work.WorkManager
import app.cash.sqldelight.db.SqlDriver
import com.emm.justchill.core.backup.FlavorBackupAvailability
import com.emm.justchill.core.backup.SavedDriveCopyMemory
import com.emm.justchill.core.database.JustChillDatabase
import com.emm.justchill.core.database.provideDb
import com.emm.justchill.core.domain.shared.backup.BackupAvailability
import com.emm.justchill.core.domain.shared.backup.DriveCopies
import com.emm.justchill.core.domain.shared.backup.DriveCopyMemory
import com.emm.justchill.core.domain.shared.logging.DiagnosticsLogger
import com.emm.justchill.core.testing.FakeDriveCopies
import com.emm.justchill.core.testing.NoOpDiagnosticsLogger
import com.emm.justchill.feature.profile.drive.GoogleDriveAccess
import org.koin.core.module.Module
import org.koin.core.qualifier.named
import org.koin.dsl.module
import org.koin.dsl.onClose
import org.robolectric.RuntimeEnvironment
import kotlin.time.TimeSource

val testPlatformModule: Module = module {

    single<SqlDriver> {
        val driver: SqlDriver = inMemorySqliteDriver()
        JustChillDatabase.Schema.create(driver)
        driver
    } onClose { it?.close() }
    single { provideDb(get()) }

    single<SharedPreferences> { phonePreferences() }

    single<DiagnosticsLogger> { NoOpDiagnosticsLogger() }

    single<TimeSource> { TimeSource.Monotonic }

    single(named("appVersion")) { "0.0.0-test" }

    single<BackupAvailability> { FlavorBackupAvailability() }

    single<DriveCopyMemory> { SavedDriveCopyMemory(phoneDriveCopyPreferences(), get()) }

    single<DriveCopies> { FakeDriveCopies() }

    single<GoogleDriveAccess> { GoogleScreen() }

    single { WorkManager.getInstance(RuntimeEnvironment.getApplication()) }
}
