package com.emm.justchill.feature.profile

import com.emm.justchill.core.domain.shared.Money
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ProfileRowTextTest {

    @Test
    fun `the row of the file says how old the last one is`() {
        val lineByExport: Map<LastExportUi, String> = mapOf(
            LastExportUi.Never to "No tenemos registro de uno",
            LastExportUi.DaysAgo(0) to "La última vez, hoy",
            LastExportUi.DaysAgo(1) to "La última vez, ayer",
            LastExportUi.DaysAgo(3) to "La última vez, hace 3 días",
        )

        for ([export: LastExportUi, line: String] in lineByExport) {
            assertEquals(line, ProfileUiState(lastExport = export).exportLine)
        }
    }

    @Test
    fun `a file being prepared says so in its row`() {
        assertEquals("Preparando…", ProfileUiState(op = ProfileOp.Exporting).exportLine)
    }

    @Test
    fun `the row of a copy names where it can come from`() {
        assertEquals("Desde un archivo que guardaste", ProfileUiState(isCloudBackupAvailable = false).importLine)
        assertEquals("Desde tu cuenta o un archivo", ProfileUiState(isCloudBackupAvailable = true).importLine)
    }

    @Test
    fun `the row of the limit says it in whole soles`() {
        val state = ProfileUiState(monthlyLimit = MonthlyLimitUi.Answered(Money(180_000L)))

        assertEquals("S/\u00A01,800", state.limitLine)
    }

    @Test
    fun `whoever has no limit reads that there is none`() {
        assertEquals("Sin límite", ProfileUiState(monthlyLimit = MonthlyLimitUi.Answered(amount = null)).limitLine)
    }

    @Test
    fun `a limit still being read is not called none`() {
        assertNull(ProfileUiState().limitLine)
    }

    @Test
    fun `a limit that could not be read says so in its row`() {
        assertEquals("No pudimos leer tu límite", ProfileUiState(monthlyLimit = MonthlyLimitUi.Unreadable).limitLine)
    }

    @Test
    fun `the categories row counts them`() {
        val lineByCount: Map<Int, String> =
            mapOf(0 to "Todavía no tienes ninguna", 1 to "1 categoría", 2 to "2 categorías", 24 to "24 categorías")

        for ([count: Int, line: String] in lineByCount) {
            assertEquals(line, ProfileUiState(categoryCount = count).categoriesLine)
        }
    }

    @Test
    fun `categories still being read are not counted`() {
        assertNull(ProfileUiState().categoriesLine)
    }

    @Test
    fun `categories that could not be read say so in their row`() {
        assertEquals("No pudimos leer tus categorías", ProfileUiState(hasCategoryReadFailed = true).categoriesLine)
    }

    @Test
    fun `categories read once keep their count when a later read fails`() {
        assertEquals("24 categorías", ProfileUiState(categoryCount = 24, hasCategoryReadFailed = true).categoriesLine)
    }

    @Test
    fun `accounts still being read are not called none`() {
        assertNull(ProfileUiState().accountsLine)
    }

    @Test
    fun `accounts that could not be read say so in their row`() {
        assertEquals("No pudimos leer con qué pagas", ProfileUiState(hasAccountReadFailed = true).accountsLine)
    }

    @Test
    fun `accounts read once keep their names when a later read fails`() {
        val state = ProfileUiState(accountNames = listOf("Yape"), hasAccountReadFailed = true)

        assertEquals("Yape", state.accountsLine)
    }
}
