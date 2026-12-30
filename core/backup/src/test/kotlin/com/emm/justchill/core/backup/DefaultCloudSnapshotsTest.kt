package com.emm.justchill.core.backup

import com.emm.justchill.core.domain.shared.backup.DatedSnapshot
import com.emm.justchill.core.domain.shared.backup.cloud.CloudSnapshot
import com.emm.justchill.core.domain.shared.backup.cloud.VerifiedCloudSnapshot
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode
import com.emm.justchill.core.testing.EMPTY_LEDGER
import com.emm.justchill.core.testing.FakeSnapshotReader
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZoneContext
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Instant

class DefaultCloudSnapshotsTest {

    private val bucket = FakeCloudBucket()
    private val snapshots = DefaultCloudSnapshots(
        store = bucket,
        reader = DefaultSnapshotReader(),
        timeZone = TimeZoneContext.System.get("America/Lima"),
    )

    @Test
    fun `an account with no snapshots has an empty list`() = runTest {
        assertEquals(emptyList(), snapshots.newestFirst())
    }

    @Test
    fun `the list is ordered by moment whatever the version in the name`() = runTest {
        bucket.seedPair("backup-v6-2026-12-26T10-00-00Z.json")
        bucket.seedPair("backup-v5-2026-12-27T10-00-00Z.json")
        bucket.seedPair("backup-v6-2026-12-25T10-00-00Z.json")

        assertEquals(
            listOf(
                "backup-v5-2026-12-27T10-00-00Z.json",
                "backup-v6-2026-12-26T10-00-00Z.json",
                "backup-v6-2026-12-25T10-00-00Z.json",
            ),
            fileNames(),
        )
    }

    @Test
    fun `two snapshots of one day are both listed`() = runTest {
        bucket.seedPair("backup-v6-2026-12-27T10-00-00Z.json")
        bucket.seedPair("backup-v6-2026-12-27T18-30-00Z.json")

        assertEquals(
            listOf("backup-v6-2026-12-27T18-30-00Z.json", "backup-v6-2026-12-27T10-00-00Z.json"),
            fileNames(),
        )
    }

    @Test
    fun `the day is the reader's though the name says the next one`() = runTest {
        bucket.seedPair("backup-v6-2026-12-28T04-59-59Z.json")

        val listed: CloudSnapshot = snapshots.newestFirst().single()

        assertEquals(Instant.parse("2026-12-28T04:59:59Z"), listed.takenAt)
        assertEquals(LocalDateTime(2026, Month.DECEMBER, 27, 23, 59, 59), listed.takenAtLocalTime)
    }

    @Test
    fun `a name that is no snapshot is not listed`() = runTest {
        bucket.seedPair(FILE)
        bucket.seedPair("notes.json")
        bucket.seedPair("backup-v6-2026-13-45T10-00-00Z.json")

        assertEquals(listOf(FILE), fileNames())
    }

    @Test
    fun `a payload without its manifest is not listed`() = runTest {
        bucket.seedPair(FILE)
        bucket.objects["$PREFIX$OTHER_FILE"] = byteArrayOf(1)

        assertEquals(listOf(FILE), fileNames())
    }

    @Test
    fun `a manifest without its payload is not listed`() = runTest {
        bucket.seedPair(FILE)
        bucket.objects["$PREFIX$OTHER_FILE.manifest.json"] = byteArrayOf(1)

        assertEquals(listOf(FILE), fileNames())
    }

    @Test
    fun `the list goes on past the first page the server gives`() = runTest {
        bucket.pageSize = 2
        bucket.seedPair("backup-v6-2026-12-25T10-00-00Z.json")
        bucket.seedPair("backup-v6-2026-12-26T10-00-00Z.json")
        bucket.seedPair("backup-v6-2026-12-27T10-00-00Z.json")

        assertEquals(3, snapshots.newestFirst().size)
    }

    @Test
    fun `a list cut half way is a failure`() = runTest {
        bucket.pageSize = 2
        bucket.failListFrom = 2
        bucket.seedPair(FILE)
        bucket.seedPair(OTHER_FILE)

        assertFailsWith<DomainException.NetworkUnavailable> { snapshots.newestFirst() }
    }

    @Test
    fun `listing downloads nothing`() = runTest {
        bucket.seedPair(FILE)

        fileNames()

        assertEquals(emptyList(), bucket.downloads)
    }

    @Test
    fun `listing with no session asks to sign in`() = runTest {
        bucket.prefixFailure = DomainException.Unauthorized("nobody is signed in")

        assertFailsWith<DomainException.Unauthorized> { snapshots.newestFirst() }
    }

    @Test
    fun `a good snapshot is read with the moment and the rows of its file`() = runTest {
        bucket.seedPair(FILE)
        val listed: CloudSnapshot = snapshots.newestFirst().single()

        val verified: VerifiedCloudSnapshot = snapshots.verify(listed)

        assertEquals(VerifiedCloudSnapshot(listed, DefaultSnapshotReader().read(PAYLOAD)), verified)
    }

    @Test
    fun `a snapshot of the account says how many of its rows could not be read`() = runTest {
        val unread: String = """{"categoryId":"c","name":"Comida","icon":"food","color":"red","categoryType":"Both"}"""
        bucket.seedPair(FILE, payload = PAYLOAD.replace(""""categories":[]""", """"categories":[$unread]"""))

        assertEquals(1, snapshots.verify(LISTED).datedSnapshot.unreadRows)
    }

    @Test
    fun `a payload that is not the one its manifest describes is damaged`() = runTest {
        bucket.seedPair(FILE)
        bucket.objects["$PREFIX$FILE"] = PAYLOAD.replace("Billetera", "Cartera").encodeToByteArray()

        assertRefused(ValidationCode.BackupFileInvalid)
    }

    @Test
    fun `a manifest that cannot be read is damaged`() = runTest {
        bucket.seedPair(FILE, manifest = "{ broken")

        assertRefused(ValidationCode.BackupFileInvalid)
    }

    @Test
    fun `a manifest without its version is damaged`() = runTest {
        bucket.seedPair(FILE, manifest = """{"payloadSha256":"${digestOf(PAYLOAD)}","payloadSchemaVersion":6}""")

        assertRefused(ValidationCode.BackupFileInvalid)
    }

    @Test
    fun `a payload that matches its manifest but holds no snapshot is damaged`() = runTest {
        bucket.seedPair(FILE, payload = """{"schemaVersion":6}""")

        assertRefused(ValidationCode.BackupFileInvalid)
    }

    @Test
    fun `a snapshot of a newer app is refused by its manifest before it is downloaded`() = runTest {
        bucket.seedPair(FILE, manifest = manifestOf(PAYLOAD, schemaVersion = BACKUP_SCHEMA_VERSION + 1))

        assertRefused(ValidationCode.BackupVersionUnsupported)

        assertEquals(listOf("$PREFIX$FILE.manifest.json"), bucket.downloads)
    }

    @Test
    fun `a newer manifest is told from a damaged one though its shape is unknown`() = runTest {
        bucket.seedPair(FILE, manifest = """{"manifestVersion":${BACKUP_MANIFEST_VERSION + 1},"digest":"x"}""")

        assertRefused(ValidationCode.BackupVersionUnsupported)
    }

    @Test
    fun `a manifest that counts a table this app does not know comes from a newer app`() = runTest {
        val manifest: String = manifestOf(PAYLOAD, schemaVersion = BACKUP_SCHEMA_VERSION + 1)
            .replace(""""accounts":0""", """"accounts":0,"budgets":3""")
        bucket.seedPair(FILE, manifest = manifest)

        assertRefused(ValidationCode.BackupVersionUnsupported)
    }

    @Test
    fun `a newer payload under a manifest of this version is refused by the decoder`() = runTest {
        val newerPayload: String = PAYLOAD.replace(""""schemaVersion":6""", """"schemaVersion":7""")
        bucket.seedPair(FILE, payload = newerPayload, manifest = manifestOf(newerPayload, schemaVersion = 6))

        assertRefused(ValidationCode.BackupVersionUnsupported)
    }

    @Test
    fun `a download that breaks is a failure of the connection`() = runTest {
        bucket.seedPair(FILE)
        bucket.failDownloadOf = "$PREFIX$FILE"

        assertFailsWith<DomainException.NetworkUnavailable> { snapshots.verify(LISTED) }
    }

    @Test
    fun `a snapshot of another account is refused before anything is downloaded`() = runTest {
        bucket.seedPair(FILE)

        assertFailsWith<DomainException.Unauthorized> { snapshots.verify(LISTED.copy(userId = "somebody-else")) }

        assertEquals(emptyList(), bucket.downloads)
    }

    @Test
    fun `the payload is read as text by the reader of files`() = runTest {
        val read = DatedSnapshot(Instant.parse("2026-12-27T10:00:00Z"), EMPTY_LEDGER, unreadRows = 0)
        bucket.seedPair(FILE, payload = "any text")
        val withFakeReader = DefaultCloudSnapshots(bucket, FakeSnapshotReader(read), TimeZoneContext.System.get("UTC"))

        assertEquals(read, withFakeReader.verify(LISTED).datedSnapshot)
    }

    private suspend fun fileNames(): List<String> = snapshots.newestFirst().map { it.fileName }

    private suspend fun assertRefused(code: ValidationCode) {
        val refusal: DomainException.ValidationError =
            assertFailsWith<DomainException.ValidationError> { snapshots.verify(LISTED) }
        assertEquals(code, refusal.code)
    }
}

private class FakeCloudBucket : BackupObjectStore {

    val objects: MutableMap<String, ByteArray> = sortedMapOf()
    val downloads: MutableList<String> = mutableListOf()
    var pageSize: Int = Int.MAX_VALUE
    var failListFrom: Int = Int.MAX_VALUE
    var failDownloadOf: String? = null
    var prefixFailure: DomainException? = null

    fun seedPair(
        fileName: String,
        payload: String = PAYLOAD,
        manifest: String = manifestOf(payload, schemaVersion = BACKUP_SCHEMA_VERSION),
    ) {
        objects["$PREFIX$fileName"] = payload.encodeToByteArray()
        objects["$PREFIX$fileName.manifest.json"] = manifest.encodeToByteArray()
    }

    override suspend fun ownedPrefix(): String {
        prefixFailure?.let { failure: DomainException -> throw failure }
        return PREFIX
    }

    override suspend fun download(key: String): ByteArray {
        if (key == failDownloadOf) throw DomainException.NetworkUnavailable(IllegalStateException("cut"))
        downloads += key
        return objects.getValue(key)
    }

    override suspend fun list(prefix: String, limit: Int, offset: Int): ObjectPage {
        if (offset >= failListFrom) throw DomainException.NetworkUnavailable(IllegalStateException("cut"))
        val names: List<String> = objects.keys.map { it.removePrefix(prefix) }.drop(offset).take(minOf(limit, pageSize))
        return ObjectPage(names = names, serverReturned = names.size)
    }

    override suspend fun upload(key: String, bytes: ByteArray): Unit = error("reading an account uploads nothing")

    override suspend fun delete(key: String): Unit = error("reading an account deletes nothing")
}

private const val USER_ID: String = "5f1a2b3c-0000-4000-8000-000000000003"
private const val PREFIX: String = "$USER_ID/"
private const val FILE: String = "backup-v6-2026-12-27T10-00-00Z.json"
private const val OTHER_FILE: String = "backup-v6-2026-12-26T10-00-00Z.json"
private const val PAYLOAD: String = """{"schemaVersion":6,"exportedAt":1798365600000,"appVersion":"3.0.0",""" +
    """"accounts":[{"accountId":"wallet","name":"Billetera","type":"Cash"}],"categories":[],"transactions":[],""" +
    """"recurringMovements":[],"loans":[],"loanPayments":[],"monthlyLimits":[]}"""

private val LISTED = CloudSnapshot(
    userId = USER_ID,
    fileName = FILE,
    takenAt = Instant.parse("2026-12-27T10:00:00Z"),
    takenAtLocalTime = LocalDateTime(2026, Month.DECEMBER, 27, 5, 0),
)

private fun digestOf(payload: String): String = sha256Hex(payload.encodeToByteArray())

private fun manifestOf(payload: String, schemaVersion: Int): String =
    """{"manifestVersion":$BACKUP_MANIFEST_VERSION,"fileName":"$FILE","payloadSha256":"${digestOf(payload)}",""" +
        """"payloadSchemaVersion":$schemaVersion,"rowCounts":{"accounts":0,"categories":0,"transactions":0,""" +
        """"recurringMovements":0}}"""
