package com.emm.justchill.core.backup.drive

import com.emm.justchill.core.backup.shared.ioDispatcher
import com.emm.justchill.core.domain.shared.error.DomainException
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.HttpURLConnection.HTTP_UNAUTHORIZED
import java.net.URL

internal const val PART_BOUNDARY: String = "justchill-copy"
private const val TIMEOUT_MILLIS: Int = 30_000
private val SUCCESS: IntRange = 200..299

internal class DriveRequests(private val permission: DrivePermission, private val address: String) {

    suspend fun send(method: String, path: String, body: ByteArray? = null): ByteArray = safeDriveCall {
        withContext(ioDispatcher) {
            val token: String = token()
            val answer: DriveAnswer = answerTo(method, path, body, token)
            if (answer.status != HTTP_UNAUTHORIZED) return@withContext answer.bodyOrRefusal()
            permission.forget(token)
            answerTo(method, path, body, token()).bodyOrRefusal()
        }
    }

    private suspend fun token(): String = when (val access: DriveAccess = permission.ask()) {
        is DriveAccess.Granted -> access.token
        is DriveAccess.NeedsScreen -> throw DomainException.DriveAccessLost()
    }

    private fun answerTo(method: String, path: String, body: ByteArray?, token: String): DriveAnswer {
        val connection: HttpURLConnection = URL(address + path).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = method
            connection.connectTimeout = TIMEOUT_MILLIS
            connection.readTimeout = TIMEOUT_MILLIS
            connection.setRequestProperty("Authorization", "Bearer $token")
            if (body != null) {
                connection.doOutput = true
                connection.setFixedLengthStreamingMode(body.size)
                connection.setRequestProperty("Content-Type", "multipart/related; boundary=$PART_BOUNDARY")
                connection.outputStream.use { stream -> stream.write(body) }
            }
            val status: Int = connection.responseCode
            val answer: InputStream? = if (status in SUCCESS) connection.inputStream else connection.errorStream
            return DriveAnswer(status, answer?.readBytes() ?: byteArrayOf())
        } finally {
            connection.disconnect()
        }
    }
}

private class DriveAnswer(val status: Int, val body: ByteArray) {

    fun bodyOrRefusal(): ByteArray = when {
        status in SUCCESS -> body
        status == HTTP_UNAUTHORIZED -> throw DomainException.DriveAccessLost()
        "storageQuotaExceeded" in body.decodeToString() -> throw DomainException.DriveFull()
        else -> throw DomainException.Unknown(IllegalStateException("Google Drive answered $status"))
    }
}
