package com.emm.justchill.core.presentation.format

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class WrittenDayTest {

    private val today: LocalDate = LocalDate.parse("2026-12-27")

    @Test
    fun `the day is written against today`() {
        val written: Map<String, String> = mapOf(
            "2026-12-27" to "Hoy",
            "2026-12-26" to "Ayer",
            "2026-12-25" to "Viernes 25 de diciembre",
            "2026-01-01" to "Jueves 1 de enero",
            "2025-12-31" to "Miércoles 31 de diciembre de 2025",
        )

        written.forEach { [day: String, words: String] ->
            assertEquals(words, LocalDate.parse(day).writtenDay(today))
        }
    }
}
