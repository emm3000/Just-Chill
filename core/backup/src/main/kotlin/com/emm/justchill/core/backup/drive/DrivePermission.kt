package com.emm.justchill.core.backup.drive

import android.app.PendingIntent
import com.google.android.gms.auth.api.identity.AuthorizationClient
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.ClearTokenRequest
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.tasks.await

private const val HIDDEN_FOLDER: String = "https://www.googleapis.com/auth/drive.appdata"

class DrivePermission(private val client: AuthorizationClient) {

    suspend fun ask(): DriveAccess = asDomainException {
        val request: AuthorizationRequest = AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(HIDDEN_FOLDER)))
            .build()
        val answer: AuthorizationResult = client.authorize(request).await()
        val screen: PendingIntent? = answer.pendingIntent
        if (screen == null) DriveAccess.Granted(checkNotNull(answer.accessToken)) else DriveAccess.NeedsScreen(screen)
    }

    internal suspend fun forget(token: String) {
        asDomainException { client.clearToken(ClearTokenRequest.builder().setToken(token).build()).await() }
    }
}
