package com.emm.justchill.core.backup.drive

import com.emm.justchill.core.domain.shared.backup.DriveCopies
import com.emm.justchill.core.domain.shared.backup.DriveCopy
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.net.URLEncoder

private const val GOOGLE: String = "https://www.googleapis.com"
private const val FILES: String = "/drive/v3/files"
private const val FIRST_PAGE: String =
    "$FILES?spaces=appDataFolder&pageSize=1000&fields=nextPageToken,files(id,name)"
private const val UPLOAD: String = "/upload$FILES?uploadType=multipart&fields=id"

private val pageJson: Json = Json { ignoreUnknownKeys = true }

class DefaultDriveCopies internal constructor(private val requests: DriveRequests) : DriveCopies {

    constructor(permission: DrivePermission) : this(DriveRequests(permission, GOOGLE))

    override suspend fun save(name: String, content: ByteArray) {
        requests.send("POST", UPLOAD, body = nameAndContent(name, content))
    }

    override suspend fun all(): List<DriveCopy> {
        val copies: MutableList<DriveCopy> = mutableListOf()
        var path: String? = FIRST_PAGE
        while (path != null) {
            val page: DrivePage = pageAt(path)
            copies += page.files.map { file -> DriveCopy(id = file.id, name = file.name) }
            path = page.nextPageToken?.let { token -> "$FIRST_PAGE&pageToken=${URLEncoder.encode(token, "UTF-8")}" }
        }
        return copies
    }

    override suspend fun read(copy: DriveCopy): ByteArray = requests.send("GET", "$FILES/${copy.id}?alt=media")

    override suspend fun delete(copy: DriveCopy) {
        requests.send("DELETE", "$FILES/${copy.id}")
    }

    private suspend fun pageAt(path: String): DrivePage = safeDriveCall {
        pageJson.decodeFromString(requests.send("GET", path).decodeToString())
    }
}

@Serializable
private class DrivePage(val files: List<DriveFile>, val nextPageToken: String? = null)

@Serializable
private class DriveFile(val id: String, val name: String)

private fun nameAndContent(name: String, content: ByteArray): ByteArray {
    val beforeContent: String = listOf(
        "--$PART_BOUNDARY",
        "Content-Type: application/json; charset=UTF-8",
        "",
        """{"name":"$name","parents":["appDataFolder"]}""",
        "--$PART_BOUNDARY",
        "Content-Type: application/gzip",
        "",
        "",
    ).joinToString("\r\n")
    return beforeContent.toByteArray() + content + "\r\n--$PART_BOUNDARY--\r\n".toByteArray()
}
