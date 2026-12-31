package com.emm.justchill.core.backup.drive

import android.app.PendingIntent

sealed interface DriveAccess {

    class Granted(val token: String) : DriveAccess

    class NeedsScreen(val screen: PendingIntent) : DriveAccess
}
