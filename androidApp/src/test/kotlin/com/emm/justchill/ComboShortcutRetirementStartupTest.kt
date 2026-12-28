package com.emm.justchill

import org.junit.Test
import java.io.File
import kotlin.test.assertTrue

class ComboShortcutRetirementStartupTest {

    private val source: String = File("src/main/kotlin/com/emm/justchill/EmmApp.kt").readText()

    @Test
    fun `onCreate retires the combo shortcuts`() {
        val onCreate: String = source.substringAfter("override fun onCreate()").substringBefore("private fun")

        assertTrue(onCreate.contains("retireComboShortcuts(koinApp.koin)"), "A pinned combo is never disabled")
    }

    @Test
    fun `the combo shortcuts are retired away from the main thread`() {
        val retirement: String = source.substringAfter("private fun retireComboShortcuts(")

        assertTrue(RETIRED_ON_IO.containsMatchIn(retirement), retirement)
    }

    private companion object {
        val RETIRED_ON_IO: Regex =
            Regex("""^[^}]*startupScope\.launch \{\s+withContext\(ioDispatcher\) \{\s+.*\.retire\(\)""")
    }
}
