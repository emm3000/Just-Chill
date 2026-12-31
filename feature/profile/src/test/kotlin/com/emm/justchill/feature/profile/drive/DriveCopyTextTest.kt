package com.emm.justchill.feature.profile.drive

import com.emm.justchill.core.domain.shared.backup.DriveCopyFailure
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DriveCopyTextTest {

    @Test
    fun `only a page with nothing missing says that it is up to date`() {
        val pages: List<DriveCopyPage.On> = listOf(
            DriveCopyPage.NothingToKeep(lastCopy = null),
            DriveCopyPage.Copying("30 dic, 21:40"),
            waiting(isUpToDate = false, failure = null),
            waiting(isUpToDate = true, failure = null),
        )

        assertEquals(listOf(pages.last()), pages.filter { page: DriveCopyPage.On -> page.title() == "Al día" })
    }

    @Test
    fun `a failure that is not of the person promises another try only while something is missing`() {
        for (failure: DriveCopyFailure in listOf(DriveCopyFailure.NoNetwork, DriveCopyFailure.Unknown)) {
            assertTrue("otra vez" in waiting(isUpToDate = false, failure).failureLine().orEmpty(), "$failure")
            assertFalse("otra vez" in waiting(isUpToDate = true, failure).failureLine().orEmpty(), "$failure")
        }
    }

    @Test
    fun `a failure with nothing missing says that the last copy holds everything`() {
        val withACopy: List<DriveCopyFailure> = DriveCopyFailure.entries - DriveCopyFailure.AccessLost

        for (failure: DriveCopyFailure in withACopy) {
            assertTrue("ya tiene todo" in waiting(isUpToDate = true, failure).failureLine().orEmpty(), "$failure")
        }
    }

    @Test
    fun `each of the four failures has a line of its own`() {
        val lines: List<String?> = DriveCopyFailure.entries
            .map { failure: DriveCopyFailure -> waiting(isUpToDate = false, failure).failureLine() }

        assertEquals(DriveCopyFailure.entries.size, lines.filterNotNull().distinct().size)
    }

    @Test
    fun `the question counts the copies until a deletion stops half way`() {
        val question = DriveCopyDeletion(copyCount = 12)

        assertEquals("¿Borrar tus 12 copias?", question.title())
        assertEquals("¿Borrar tu única copia?", question.copy(copyCount = 1).title())
        assertEquals("¿Borrar las que faltan?", question.copy(failure = "No terminamos").title())
    }

    private fun waiting(isUpToDate: Boolean, failure: DriveCopyFailure?): DriveCopyPage.Waiting =
        DriveCopyPage.Waiting("30 dic, 21:40", isUpToDate, failure)
}
