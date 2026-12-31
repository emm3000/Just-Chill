package com.emm.justchill.core.domain.shared.backup

import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class DriveCopyNameTest {

    @Test
    fun `a copy is named after the phone and the second in UTC`() {
        val name = DriveCopyName(phoneCode = "3f2a-91bc", takenAt = Instant.parse("2026-12-30T15:00:00.789Z"))

        assertEquals("3f2a-91bc-2026-12-30T15:00:00Z.json.gz", name.text)
    }

    @Test
    fun `the name says again which phone and which second`() {
        assertEquals(
            DriveCopyName(phoneCode = "3f2a-91bc", takenAt = Instant.parse("2026-12-30T15:00:00Z")),
            DriveCopyName.parse("3f2a-91bc-2026-12-30T15:00:00Z.json.gz"),
        )
    }

    @Test
    fun `a name that is not of a copy is not read`() {
        val strangeNames: List<String> = listOf(
            "",
            "notes.txt",
            "3f2a-91bc.json.gz",
            "-2026-12-30T15:00:00Z.json.gz",
            "3f2a-91bc-2026-13-45T15:00:00Z.json.gz",
            "3f2a-91bc-2026-12-30T15:00:00Z.json",
            "3f2a-91bc-2026-12-30T15:00:00Z.json.gz.tmp",
        )

        strangeNames.forEach { name: String -> assertNull(DriveCopyName.parse(name), name) }
    }
}
