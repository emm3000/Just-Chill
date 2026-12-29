package com.emm.justchill.core.backup

import com.emm.justchill.core.backup.shared.ioDispatcher
import com.emm.justchill.core.domain.shared.backup.BackupEraser
import com.emm.justchill.core.domain.shared.backup.BackupRecordEraser
import com.emm.justchill.core.domain.shared.backup.DeleteAnswer
import com.emm.justchill.core.domain.shared.error.DomainException
import io.github.jan.supabase.SupabaseClient
import kotlinx.coroutines.withContext
import kotlin.coroutines.cancellation.CancellationException

class DefaultBackupEraser internal constructor(
    private val store: BackupObjectStore,
    private val recordEraser: BackupRecordEraser,
) : BackupEraser {

    constructor(client: SupabaseClient, recordEraser: BackupRecordEraser) :
        this(SupabaseBackupObjectStore(client), recordEraser)

    override suspend fun eraseOwnedBackups(userId: String): Unit = withContext(ioDispatcher) {
        val prefix: String = asNotErased(hasErasedSome = false) { ownedPrefixFor(userId) }
        val keys: List<String> = asNotErased(hasErasedSome = false) { keysUnder(prefix, depth = 0) }
        val failed: MutableList<String> = mutableListOf()
        val answers: List<DeleteAnswer> = keys.map { key: String ->
            recordEraser.forgetMarkUnlessRefused(userId) { delete(key, failed) }
        }
        val hasErasedSome: Boolean = answers.any { answer: DeleteAnswer -> answer != DeleteAnswer.Refused }
        if (failed.isNotEmpty()) throw notErased(failed, hasErasedSome)
        asNotErased(hasErasedSome = keys.isNotEmpty()) { refuseIfAnythingSurvives(prefix, keys.isNotEmpty()) }
    }

    @Suppress("TooGenericExceptionCaught")
    private suspend fun <T> asNotErased(hasErasedSome: Boolean, step: suspend () -> T): T = try {
        step()
    } catch (e: CancellationException) {
        throw e
    } catch (e: DomainException.BackupsNotErased) {
        throw e
    } catch (e: Exception) {
        throw DomainException.BackupsNotErased(
            failedCount = 0,
            hasErasedSome = hasErasedSome,
            message = e.message ?: SWEEP_BROKE,
            cause = e,
        )
    }

    private suspend fun ownedPrefixFor(userId: String): String {
        val prefix: String = storageCall(PREFIX_UNRESOLVED) { store.ownedPrefix() }
        val owner: String = ownerPrefixOf(userId)
        if (prefix != owner) throw ownerChanged(owner, prefix)
        return prefix
    }

    private suspend fun keysUnder(prefix: String, depth: Int): List<String> {
        if (depth > MAX_FOLDER_DEPTH) throw tooDeep(prefix)
        val listing: BucketListing = store.wholeBucket(prefix, LIST_FAILED, LISTING_NEVER_ENDED)
        val here: List<String> = listing.names.map { prefix + it }
        val nested: List<String> = listing.folders.flatMap { keysUnder(childPrefix(prefix, it), depth + 1) }
        return here + nested
    }

    @Suppress("TooGenericExceptionCaught")
    private suspend fun delete(key: String, failed: MutableList<String>): DeleteAnswer = try {
        store.delete(key)
        DeleteAnswer.Deleted
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        failed += "$key could not be deleted: ${e.message ?: e::class.simpleName}"
        e.toDeleteAnswer()
    }

    private suspend fun refuseIfAnythingSurvives(prefix: String, hasErasedSome: Boolean) {
        val page: ObjectPage = storageCall(SURVIVOR_CHECK_FAILED) { store.list(prefix, BACKUP_LIST_PAGE_SIZE, 0) }
        if (page.serverReturned != 0) throw survivorsRemain(page.serverReturned, hasErasedSome)
    }
}

private fun childPrefix(prefix: String, folder: String): String = prefix + folder.removeSuffix("/") + "/"

private fun notErased(failed: List<String>, hasErasedSome: Boolean): DomainException = DomainException.BackupsNotErased(
    failedCount = failed.size,
    hasErasedSome = hasErasedSome,
    cause = IllegalStateException(failed.joinToString(separator = "; ")),
)

private fun survivorsRemain(remaining: Int, hasErasedSome: Boolean): DomainException = DomainException.BackupsNotErased(
    failedCount = remaining,
    hasErasedSome = hasErasedSome,
    message = "$ERASE_FAILED $remaining objects were still listed under the account prefix once the " +
        "sweep finished, so the account was not deleted.",
)

private fun ownerChanged(owner: String, live: String): DomainException = DomainException.BackupsNotErased(
    failedCount = 0,
    hasErasedSome = false,
    message = "$OWNER_CHANGED it targets $owner and the live session owns $live, so nothing was listed or deleted.",
)

private fun tooDeep(prefix: String): DomainException = DomainException.BackupsNotErased(
    failedCount = 0,
    hasErasedSome = false,
    message = "$ERASE_FAILED $prefix nests deeper than $MAX_FOLDER_DEPTH folders, so the tree cannot be read " +
        "completely. Erasing a partial listing would report an empty prefix that is not empty, so nothing " +
        "was deleted.",
)

private const val MAX_FOLDER_DEPTH = 5

private const val ERASE_FAILED = "Account backup erase failed:"

private const val SWEEP_BROKE = "$ERASE_FAILED the sweep broke, so the account was not deleted."

private const val OWNER_CHANGED = "$ERASE_FAILED the signed-in account is not the one being deleted:"

private const val PREFIX_UNRESOLVED = "$ERASE_FAILED the owning prefix could not be resolved."

private const val LIST_FAILED = "$ERASE_FAILED the bucket could not be listed, so nothing was deleted."

private const val SURVIVOR_CHECK_FAILED =
    "$ERASE_FAILED the account prefix could not be listed again, so it cannot be shown to be empty."

private const val LISTING_NEVER_ENDED = "$ERASE_FAILED the listing never returned an empty page within " +
    "$BACKUP_LIST_MAX_PAGES pages of $BACKUP_LIST_PAGE_SIZE objects, so it cannot be read completely. " +
    "Erasing a partial listing would report an empty prefix that is not empty, so nothing was deleted."
