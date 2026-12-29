package com.emm.justchill.core.backup

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

internal const val BACKUP_MANIFEST_VERSION: Int = 1

@Serializable
internal data class BackupManifestDto(
    val manifestVersion: Int,
    val payloadSha256: String,
    val payloadSchemaVersion: Int,
)

internal fun BackupManifestDto.encodeToJson(): String = manifestJson.encodeToString(this)

private val manifestJson = Json { prettyPrint = true }
