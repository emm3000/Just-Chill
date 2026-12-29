package com.emm.justchill.core.backup

import com.emm.justchill.core.domain.shared.backup.cloud.CopyOwnershipStore
import com.russhwolf.settings.MapSettings
import org.junit.Test
import kotlin.concurrent.thread
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

class AnotherPhoneTest {

    private val settings = MapSettings()
    private val copyOwnership = DefaultCopyOwnershipStore(settings)
    private val published = PublishedHealth(
        metadata = DefaultBackupMetadataStore(settings),
        copyDecisions = DefaultCopyDecisionStore(settings),
        copyOwnership = copyOwnership,
        account = SignedInAccount().apply { userId = "ana" },
    )
    private val anotherPhone = AnotherPhone(copyOwnership, published, recordLock = BackupRecordLock())
    private val firstUpload: Instant = Instant.parse("2026-12-27T09:00:00Z")

    @Test
    fun `an account forgotten before its copies are looked at keeps nothing`() {
        val upload: Instant = firstUpload + 24.hours
        anotherPhone.settleUntil("ana", firstUpload)
        anotherPhone.rememberUpload("ana", upload)
        copyOwnership.clear("ana")

        anotherPhone.lookIn(listOf(firstUpload + 13.hours), "ana", upload)

        assertEquals(emptySet(), settings.keys)
    }

    @Test
    fun `an account forgotten while its copies are looked at keeps nothing`() {
        val metadata = DefaultBackupMetadataStore(settings)
        val copyDecisions = DefaultCopyDecisionStore(settings)
        val recordLock = BackupRecordLock()
        val record = BackupRecord(
            metadata = metadata,
            copyDecisions = copyDecisions,
            copyOwnership = copyOwnership,
            owedRetries = OwedRetryStore(settings),
            published = published,
            anotherPhone = anotherPhone,
            lock = recordLock,
            clock = Clock.System,
        )
        val forgetting: Thread = thread(start = false) { record.forget("ana") }
        val forgottenMeanwhile: CopyOwnershipStore = object : CopyOwnershipStore by copyOwnership {
            override fun copiesSettledUntil(userId: String): Long? {
                forgetting.start()
                forgetting.join(LONGER_THAN_A_FORGET_MS)
                return copyOwnership.copiesSettledUntil(userId)
            }
        }
        val looking = AnotherPhone(forgottenMeanwhile, published, recordLock)
        looking.rememberUpload("ana", firstUpload)

        looking.lookIn(listOf(firstUpload), "ana", firstUpload)
        forgetting.join()

        assertEquals(emptySet(), settings.keys)
    }
}

private const val LONGER_THAN_A_FORGET_MS: Long = 300L
