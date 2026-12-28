package com.emm.justchill.core.backup

import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

const val SCHEMA_VERSION_KEY = "schemaVersion"

fun decodeBackupPayload(json: String): DecodedBackup {
    val root = parseSnapshotJson { snapshotJson.parseToJsonElement(json).jsonObject }
    val declaredVersion = schemaVersionOf(root)

    val payload = when (declaredVersion) {
        BACKUP_SCHEMA_VERSION -> parseSnapshotJson {
            snapshotJson.decodeFromJsonElement<ExportPayloadDto>(root)
        }

        BACKUP_SCHEMA_VERSION_V5 -> parseSnapshotJson {
            snapshotJson.decodeFromJsonElement<ExportPayloadV5Dto>(root).toCurrent()
        }

        BACKUP_SCHEMA_VERSION_V4 -> parseSnapshotJson {
            snapshotJson.decodeFromJsonElement<ExportPayloadV4Dto>(root).toCurrent()
        }

        BACKUP_SCHEMA_VERSION_V3 -> parseSnapshotJson {
            snapshotJson.decodeFromJsonElement<ExportPayloadV3Dto>(root).toCurrent()
        }

        BACKUP_SCHEMA_VERSION_V2 -> parseSnapshotJson {
            snapshotJson.decodeFromJsonElement<ExportPayloadV2Dto>(root).toCurrent()
        }

        BACKUP_SCHEMA_VERSION_V1 -> parseSnapshotJson {
            snapshotJson.decodeFromJsonElement<ExportPayloadV1Dto>(root).toCurrent()
        }

        else -> throw unknownVersion(declaredVersion)
    }
    return DecodedBackup(declaredVersion = declaredVersion, payload = payload)
}

@Suppress("SwallowedException")
fun decodeBackupPayloadOrNull(json: String): DecodedBackup? = try {
    decodeBackupPayload(json)
} catch (e: DomainException.ValidationError) {
    null
}

private fun schemaVersionOf(root: JsonObject): Int {
    val declared = root[SCHEMA_VERSION_KEY] ?: return BACKUP_SCHEMA_VERSION_V1
    return parseSnapshotJson { declared.jsonPrimitive.intOrNull } ?: throw invalidFile(cause = null)
}

private fun unknownVersion(declaredVersion: Int): DomainException {
    if (declaredVersion < BACKUP_SCHEMA_VERSION) return invalidFile(cause = null)
    return unsupportedVersion()
}

internal fun unsupportedVersion(): DomainException =
    DomainException.ValidationError("Unsupported file version.", ValidationCode.BackupVersionUnsupported)

internal inline fun <T> parseSnapshotJson(block: () -> T): T = try {
    block()
} catch (e: SerializationException) {
    throw invalidFile(e)
} catch (e: IllegalArgumentException) {
    throw invalidFile(e)
}

internal fun invalidFile(cause: Throwable?): DomainException = DomainException.ValidationError(
    "Invalid or corrupted file",
    ValidationCode.BackupFileInvalid,
    cause = cause,
)

internal val snapshotJson: Json = Json {
    ignoreUnknownKeys = true
}
