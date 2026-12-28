package com.emm.justchill.core.backup

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

@Serializable
internal data class BackupManifestHeader(val payloadSha256: String, val payloadSchemaVersion: Int)

internal fun readBackupManifestHeader(bytes: ByteArray): BackupManifestHeader {
    val root: JsonObject = parseSnapshotJson { snapshotJson.parseToJsonElement(bytes.decodeToString()).jsonObject }
    refuseNewerThan(BACKUP_MANIFEST_VERSION, manifestVersionOf(root))
    val header: BackupManifestHeader = parseSnapshotJson { snapshotJson.decodeFromJsonElement(root) }
    refuseNewerThan(BACKUP_SCHEMA_VERSION, header.payloadSchemaVersion)
    return header
}

private fun manifestVersionOf(root: JsonObject): Int =
    parseSnapshotJson { root[MANIFEST_VERSION_KEY]?.jsonPrimitive?.intOrNull } ?: throw invalidFile(cause = null)

private fun refuseNewerThan(known: Int, declared: Int) {
    if (declared > known) throw unsupportedVersion()
}

private const val MANIFEST_VERSION_KEY: String = "manifestVersion"
