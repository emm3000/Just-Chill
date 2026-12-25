package com.emm.justchill.core.backup

import com.emm.justchill.core.backup.shared.ioDispatcher
import com.emm.justchill.core.domain.shared.error.DomainException
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.exception.SessionRequiredException
import io.github.jan.supabase.auth.exception.TokenExpiredException
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.storage.BucketApi
import io.github.jan.supabase.storage.SortOrder
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

private const val BACKUP_BUCKET_ID = "backups"

private const val SESSION_RESOLVE_TIMEOUT_MS = 10_000L

internal class SupabaseBackupObjectStore(private val client: SupabaseClient) : BackupObjectStore {

    // The await is load-bearing, not defensive: the Storage calls that follow this prefix resolve
    // their JWT synchronously from auth.sessionStatus.value, which loads asynchronously. Reading the
    // id before that settles attaches no token and the request is downgraded to the anon key (403 under RLS).
    override suspend fun ownedPrefix(): String {
        val status: SessionStatus = settledStatus()
        if (status is SessionStatus.RefreshFailure) {
            throw DomainException.NetworkUnavailable(TokenExpiredException(), SESSION_NOT_REFRESHED)
        }
        val uid: String? = (status as? SessionStatus.Authenticated)?.session?.user?.id
        return ownerPrefixOf(uid ?: throw DomainException.Unauthorized(NO_SESSION))
    }

    private suspend fun settledStatus(): SessionStatus = try {
        withTimeout(SESSION_RESOLVE_TIMEOUT_MS) {
            client.auth.sessionStatus.first { it !is SessionStatus.Initializing }
        }
    } catch (e: TimeoutCancellationException) {
        throw DomainException.NetworkUnavailable(e, SESSION_NEVER_RESOLVED)
    }

    override suspend fun upload(key: String, bytes: ByteArray) {
        if (!key.endsWith(JSON_EXTENSION)) {
            val defect = IllegalArgumentException("$NOT_JSON: $key")
            throw DomainException.Unknown(defect, "$NOT_JSON: $key.")
        }
        withSession {
            bucket().upload(key, bytes) { upsert = false }
        }
    }

    override suspend fun download(key: String): ByteArray = withSession {
        bucket().downloadAuthenticated(key)
    }

    override suspend fun delete(key: String) {
        withSession {
            bucket().delete(key)
        }
    }

    override suspend fun list(prefix: String, limit: Int, offset: Int): ObjectPage = withSession {
        val page = bucket().list(prefix) {
            this.limit = limit
            this.offset = offset
            sortBy(column = NAME_COLUMN, order = SortOrder.ASC)
        }
        // A row with a null id is not an object: it is the pseudo-row Storage emits to name a folder.
        val (objects, folders) = page.partition { it.id != null }
        ObjectPage(
            names = objects.map { it.name.removePrefix(prefix) },
            serverReturned = page.size,
            folders = folders.map { it.name.removePrefix(prefix) },
        )
    }

    // An expired session is taken away while it is refreshed: only a signed-out one asks to sign in again.
    private suspend fun <T> withSession(request: suspend () -> T): T = withContext(ioDispatcher) {
        try {
            request()
        } catch (e: SessionRequiredException) {
            if (client.auth.sessionStatus.value is SessionStatus.NotAuthenticated) throw e
            throw DomainException.NetworkUnavailable(e, SESSION_LOST_TO_REFRESH)
        }
    }

    private fun bucket(): BucketApi = client.storage.from(BACKUP_BUCKET_ID)

    private companion object {

        const val JSON_EXTENSION = ".json"

        const val NAME_COLUMN = "name"

        const val NO_SESSION = "Snapshot backup failed: nobody is signed in, so there is no prefix to store it under."

        const val SESSION_NOT_REFRESHED =
            "Snapshot backup failed: the session expired and could not be refreshed, " +
                "so there is no prefix to store it under."

        const val SESSION_LOST_TO_REFRESH =
            "Snapshot backup failed: the session expired in the middle of the cycle and was being refreshed."

        const val SESSION_NEVER_RESOLVED =
            "Snapshot backup failed: the session did not finish loading within " +
                "${SESSION_RESOLVE_TIMEOUT_MS}ms, so there is no prefix to store it under."

        const val NOT_JSON =
            "Snapshot backup failed: the bucket only accepts application/json and this key does not end in .json"
    }
}
