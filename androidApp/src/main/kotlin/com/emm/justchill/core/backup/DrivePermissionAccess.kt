package com.emm.justchill.core.backup

import android.app.PendingIntent
import com.emm.justchill.core.backup.drive.DriveAccess
import com.emm.justchill.core.backup.drive.DrivePermission
import com.emm.justchill.feature.profile.drive.GoogleDriveAccess

class DrivePermissionAccess(private val permission: DrivePermission) : GoogleDriveAccess {

    override suspend fun screenIfPermissionIsMissing(): PendingIntent? =
        when (val access: DriveAccess = permission.ask()) {
            is DriveAccess.Granted -> null
            is DriveAccess.NeedsScreen -> access.screen
        }
}
