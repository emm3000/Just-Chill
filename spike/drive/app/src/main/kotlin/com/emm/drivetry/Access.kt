package com.emm.drivetry

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.google.android.gms.auth.api.identity.AuthorizationClient
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.ClearTokenRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.common.api.Scope
import java.io.IOException
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

sealed interface TokenAnswer {
    data class Granted(val token: String) : TokenAnswer
    data class NeedsScreen(val screen: PendingIntent?) : TokenAnswer
}

interface Access {
    fun missingServices(): String?
    suspend fun ask(): TokenAnswer
    suspend fun forget(token: String)
    fun tokenFrom(screenResult: Intent?): String
}

class GoogleAccess(private val context: Context) : Access {

    private val client: AuthorizationClient by lazy { Identity.getAuthorizationClient(context) }

    override fun missingServices(): String? {
        val availability: GoogleApiAvailability = GoogleApiAvailability.getInstance()
        val code: Int = availability.isGooglePlayServicesAvailable(context)
        return if (code == ConnectionResult.SUCCESS) null else "${availability.getErrorString(code)} ($code)"
    }

    override suspend fun ask(): TokenAnswer {
        val request: AuthorizationRequest = AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope("https://www.googleapis.com/auth/drive.appdata")))
            .build()
        val result: AuthorizationResult = withTimeoutOrNull(20.seconds) { client.authorize(request).await() }
            ?: throw IOException("Google no respondió en 20 segundos")
        return if (result.hasResolution()) TokenAnswer.NeedsScreen(result.pendingIntent) else TokenAnswer.Granted(tokenOf(result))
    }

    override suspend fun forget(token: String) {
        client.clearToken(ClearTokenRequest.builder().setToken(token).build()).await()
    }

    override fun tokenFrom(screenResult: Intent?): String = tokenOf(client.getAuthorizationResultFromIntent(screenResult))

    private fun tokenOf(result: AuthorizationResult): String =
        result.accessToken ?: throw IOException("Google respondió sin token")
}
