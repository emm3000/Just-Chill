package com.emm.justchill.core

import android.app.PendingIntent
import android.content.Intent
import com.emm.justchill.feature.profile.drive.GoogleDriveAccess
import org.robolectric.RuntimeEnvironment

internal class GoogleScreen : GoogleDriveAccess {

    var isPermissionGiven: Boolean = false

    override suspend fun screenIfPermissionIsMissing(): PendingIntent? = if (isPermissionGiven) null else screen()

    private fun screen(): PendingIntent = PendingIntent.getActivity(
        RuntimeEnvironment.getApplication(),
        0,
        Intent("google.permission"),
        PendingIntent.FLAG_IMMUTABLE,
    )
}
