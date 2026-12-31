package com.emm.justchill.feature.profile.drive

import android.app.PendingIntent

interface GoogleDriveAccess {

    suspend fun screenIfPermissionIsMissing(): PendingIntent?
}
