package com.emm.justchill.core.backup

import com.emm.justchill.core.backup.shared.ioDispatcher
import com.emm.justchill.core.domain.shared.backup.SnapshotReader
import com.emm.justchill.core.domain.shared.backup.cloud.CloudSnapshot
import com.emm.justchill.core.domain.shared.backup.cloud.CloudSnapshots
import com.emm.justchill.core.domain.shared.backup.cloud.VerifiedCloudSnapshot
import com.emm.justchill.core.domain.shared.error.DomainException
import io.github.jan.supabase.SupabaseClient
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

class DefaultCloudSnapshots internal constructor(
    private val store: BackupObjectStore,
    private val reader: SnapshotReader,
    private val timeZone: TimeZone,
) : CloudSnapshots {

    constructor(client: SupabaseClient, reader: SnapshotReader, timeZone: TimeZone) :
        this(SupabaseBackupObjectStore(client), reader, timeZone)

    override suspend fun newestFirst(): List<CloudSnapshot> {
        val prefix: String = ownedPrefix()
        val names: List<String> = store.wholeBucket(prefix, LIST_FAILED, LISTING_NEVER_ENDED).names
        return storedSnapshotsNewestFirst(names).filter { it.hasManifest }.map { stored ->
            CloudSnapshot(
                userId = prefix.removeSuffix("/"),
                fileName = stored.fileName,
                takenAt = stored.takenAt,
                takenAtLocalTime = stored.takenAt.toLocalDateTime(timeZone),
            )
        }
    }

    override suspend fun verify(snapshot: CloudSnapshot): VerifiedCloudSnapshot {
        val prefix: String = ownedPrefix()
        if (prefix != ownerPrefixOf(snapshot.userId)) throw DomainException.Unauthorized(OWNER_CHANGED)
        val header: BackupManifestHeader = readBackupManifestHeader(read(prefix + manifestNameFor(snapshot.fileName)))
        val payload: String = textMatching(header.payloadSha256, read(prefix + snapshot.fileName))
        return VerifiedCloudSnapshot(source = snapshot, datedSnapshot = reader.read(payload))
    }

    private suspend fun ownedPrefix(): String = storageCall(PREFIX_UNRESOLVED) { store.ownedPrefix() }

    private suspend fun read(key: String): ByteArray =
        storageCall("$READ_FAILED $key could not be downloaded.") { store.download(key) }
}

private suspend fun textMatching(digest: String, payload: ByteArray): String = withContext(ioDispatcher) {
    if (sha256Hex(payload) != digest) throw invalidFile(cause = null)
    payload.decodeToString()
}

private const val READ_FAILED: String = "Cloud snapshot read failed:"

private const val PREFIX_UNRESOLVED: String = "$READ_FAILED the owning prefix could not be resolved."

private const val OWNER_CHANGED: String = "$READ_FAILED the snapshot belongs to an account that is not signed in."

private const val LIST_FAILED: String = "$READ_FAILED the bucket could not be listed."

private const val LISTING_NEVER_ENDED: String = "$READ_FAILED the listing never returned an empty page within " +
    "$BACKUP_LIST_MAX_PAGES pages of $BACKUP_LIST_PAGE_SIZE objects, so the newest snapshots may not be in it."
