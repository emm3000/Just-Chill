package com.emm.justchill.feature.profile.drive

import android.app.PendingIntent
import com.emm.justchill.core.domain.shared.error.DomainException

internal class FakeGoogleDriveAccess(private val screen: PendingIntent) : GoogleDriveAccess {

    var isGiven: Boolean = false
    var failure: DomainException? = null

    override suspend fun screenIfPermissionIsMissing(): PendingIntent? {
        failure?.let { reason: DomainException -> throw reason }
        return if (isGiven) null else screen
    }
}
