package com.emm.justchill.feature.profile.drive

import com.emm.justchill.core.testing.FakeDriveCopies
import com.emm.justchill.core.testing.FakeDriveCopyMemory
import com.emm.justchill.core.testing.FakeTodayFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZoneContext
import kotlin.test.Test
import kotlin.test.assertEquals

class DriveCopyCatalogTest {

    private val drive = FakeDriveCopies()
    private val today = FakeTodayFlow(MutableStateFlow(LocalDate(2026, Month.DECEMBER, 30)))
    private val catalog =
        DriveCopyCatalog(drive, FakeDriveCopyMemory("this-phone"), today, TimeZoneContext.System.get("America/Lima"))

    @Test
    fun `every copy is told by its day and hour here, the newest first, whatever phone made it`() = runTest {
        keep("this-phone-2026-12-29T15:00:00Z.json.gz")
        keep("another-phone-2026-12-31T02:40:00Z.json.gz")
        keep("this-phone-2025-12-30T15:05:00Z.json.gz")

        val listed: List<Pair<String, Boolean>> =
            catalog.newestFirst().map { copy: ListedDriveCopy -> copy.moment to copy.isFromThisPhone }

        assertEquals(
            listOf("30 dic, 21:40" to false, "29 dic, 10:00" to true, "30 dic 2025, 10:05" to true),
            listed,
        )
    }

    @Test
    fun `a file whose name is not of a copy is left out`() = runTest {
        keep("notes.json.gz")

        assertEquals(emptyList(), catalog.newestFirst())
    }

    private suspend fun keep(name: String): Unit = drive.save(name, byteArrayOf())
}
