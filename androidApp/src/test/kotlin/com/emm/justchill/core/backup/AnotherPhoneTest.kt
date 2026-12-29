package com.emm.justchill.core.backup

import com.russhwolf.settings.MapSettings
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

class AnotherPhoneTest {

    private val settings = MapSettings()
    private val copyDecisions = DefaultCopyDecisionStore(settings)
    private val published =
        PublishedHealth(DefaultBackupMetadataStore(settings), copyDecisions, signedInUserId = { "ana" })
    private val anotherPhone = AnotherPhone(copyDecisions, published)
    private val firstUpload: Instant = Instant.parse("2026-12-27T09:00:00Z")

    @Test
    fun `an account forgotten before its copies are looked at keeps nothing`() {
        anotherPhone.startUpload("ana", firstUpload)
        val upload: UploadToAccount = anotherPhone.startUpload("ana", firstUpload + 24.hours)
        copyDecisions.clear("ana")

        anotherPhone.lookIn(listOf(firstUpload + 13.hours), upload)

        assertEquals(emptySet(), settings.keys)
    }
}
