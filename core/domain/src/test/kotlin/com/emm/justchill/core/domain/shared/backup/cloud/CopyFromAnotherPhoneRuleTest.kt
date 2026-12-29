package com.emm.justchill.core.domain.shared.backup.cloud

import org.junit.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class CopyFromAnotherPhoneRuleTest {

    private val settled: Instant = Instant.parse("2026-12-28T09:00:00.750Z")
    private val itsOwnCopy: Instant = settled - 750.milliseconds

    @Test
    fun `a copy later than what is settled is from another phone`() {
        assertTrue(listOf(itsOwnCopy, itsOwnCopy + 1.seconds).isFromAnotherPhone(settled.toEpochMilliseconds()))
    }

    @Test
    fun `a copy whose name drops the milliseconds is still this phone's`() {
        assertFalse(listOf(itsOwnCopy).isFromAnotherPhone(settled.toEpochMilliseconds()))
        assertTrue(itsOwnCopy.isCopyTakenAt(settled.toEpochMilliseconds()))
    }

    @Test
    fun `with nothing settled no copy is said to be from another phone`() {
        assertFalse(listOf(itsOwnCopy + 1.seconds).isFromAnotherPhone(settledUntil = null))
    }

    @Test
    fun `a later copy that this phone uploaded is its own`() {
        val upload: Instant = settled + 1.days

        val isFromAnother: Boolean = listOf(upload - 750.milliseconds).hasCopyFromAnotherPhone(
            settledUntil = settled.toEpochMilliseconds(),
            unsettledUploads = setOf(upload.toEpochMilliseconds()),
        )

        assertFalse(isFromAnother)
    }

    private fun List<Instant>.isFromAnotherPhone(settledUntil: Long?): Boolean =
        hasCopyFromAnotherPhone(settledUntil, unsettledUploads = emptySet())
}
