package com.emm.drivetry

import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

@Serializable
data class DriveFile(val id: String, val name: String, val size: Long = 0, val createdTime: String = "")

@Serializable
private data class DriveFiles(val files: List<DriveFile>)

class DriveRefusal(val status: Int, val reason: String, message: String) : Exception(message)

class Drive(private val address: String) {

    private val json = Json { ignoreUnknownKeys = true }

    fun upload(token: String, fileName: String, content: ByteArray, onSent: () -> Unit) {
        val head: ByteArray = (
            "--$BOUNDARY\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n" +
                "{\"name\":\"$fileName\",\"parents\":[\"appDataFolder\"]}\r\n" +
                "--$BOUNDARY\r\nContent-Type: application/gzip\r\n\r\n"
            ).toByteArray()
        val tail: ByteArray = "\r\n--$BOUNDARY--\r\n".toByteArray()
        request(method = "POST", path = "/upload/drive/v3/files?uploadType=multipart&fields=id", token = token) {
            doOutput = true
            setRequestProperty("Content-Type", "multipart/related; boundary=$BOUNDARY")
            setFixedLengthStreamingMode(head.size + content.size + tail.size)
            outputStream.use { body ->
                body.write(head)
                body.write(content)
                body.write(tail)
            }
            onSent()
        }
    }

    fun list(token: String): List<DriveFile> {
        val fields: String = URLEncoder.encode("files(id,name,size,createdTime)", "UTF-8")
        val order: String = URLEncoder.encode("createdTime desc", "UTF-8")
        val path = "/drive/v3/files?spaces=appDataFolder&pageSize=1000&orderBy=$order&fields=$fields"
        return json.decodeFromString<DriveFiles>(request(method = "GET", path = path, token = token).decodeToString()).files
    }

    fun read(token: String, id: String): ByteArray =
        request(method = "GET", path = "/drive/v3/files/$id?alt=media", token = token)

    fun delete(token: String, id: String) {
        request(method = "DELETE", path = "/drive/v3/files/$id", token = token)
    }

    private fun request(
        method: String,
        path: String,
        token: String,
        send: HttpURLConnection.() -> Unit = {},
    ): ByteArray {
        val connection: HttpURLConnection = URL(address + path).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = method
            connection.connectTimeout = TIMEOUT_MILLIS
            connection.readTimeout = TIMEOUT_MILLIS
            connection.setRequestProperty("Authorization", "Bearer $token")
            connection.setRequestProperty("Connection", "close")
            connection.send()
            val status: Int = connection.responseCode
            if (status !in 200..299) throw refusal(status, connection.errorStream?.readBytes()?.decodeToString().orEmpty())
            return connection.inputStream.readBytes()
        } finally {
            connection.disconnect()
        }
    }

    private fun refusal(status: Int, body: String): DriveRefusal {
        val error: JsonObject? = try {
            json.parseToJsonElement(body).jsonObject["error"]?.jsonObject
        } catch (_: SerializationException) {
            null
        }
        val reason: String? = error?.get("errors")?.jsonArray?.firstOrNull()?.jsonObject?.get("reason")?.jsonPrimitive?.content
        val message: String? = error?.get("message")?.jsonPrimitive?.content
        return DriveRefusal(status = status, reason = reason ?: "sin motivo", message = message ?: body.take(200))
    }

    private companion object {
        const val BOUNDARY: String = "drivetry-part"
        const val TIMEOUT_MILLIS: Int = 30_000
    }
}
