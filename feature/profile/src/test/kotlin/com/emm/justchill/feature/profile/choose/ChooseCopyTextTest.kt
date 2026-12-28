package com.emm.justchill.feature.profile.choose

import com.emm.justchill.core.domain.shared.backup.cloud.CloudSnapshot
import com.emm.justchill.core.testing.cloudSnapshotTakenAt
import com.emm.justchill.feature.profile.cloud.CopyMoment
import com.emm.justchill.feature.profile.cloud.dec27
import com.emm.justchill.feature.profile.cloud.decemberAt
import com.emm.justchill.feature.profile.cloud.momentOn
import com.emm.justchill.feature.profile.identity.SessionUiState
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ChooseCopyTextTest {

    private val newest: CloudSnapshot = cloudSnapshotTakenAt(decemberAt(day = 27))

    @Test
    fun `each copy is named by its day`() {
        val titles: List<String> = listOf(
            decemberAt(day = 27),
            decemberAt(day = 26),
            decemberAt(day = 25),
            LocalDateTime(2025, Month.NOVEMBER, 30, 23, 14),
        ).map { takenAt: LocalDateTime -> cloudSnapshotTakenAt(takenAt).dayTitle(dec27) }

        assertEquals(
            listOf("Hoy", "Ayer", "Viernes 25 de diciembre", "Domingo 30 de noviembre de 2025"),
            titles,
        )
    }

    @Test
    fun `the hour keeps two digits for its minutes`() {
        assertEquals(listOf("9:05", "21:40"), listOf(decemberAt(1, 9, 5), decemberAt(1, 21, 40)).map { it.hourText() })
    }

    @Test
    fun `a copy of seven days ago is no longer of this week`() {
        val sixDaysAgo: CloudSnapshot = cloudSnapshotTakenAt(decemberAt(day = 21))
        val sevenDaysAgo: CloudSnapshot = cloudSnapshotTakenAt(decemberAt(day = 20))

        val sections: List<CopySection> = listOf(newest, sixDaysAgo, sevenDaysAgo).toSections(dec27)

        assertEquals(
            listOf("Esta semana" to listOf(newest, sixDaysAgo), "Antes" to listOf(sevenDaysAgo)),
            sections.map { section: CopySection -> section.title to section.copies },
        )
    }

    @Test
    fun `a section with no copies is not named`() {
        assertEquals(listOf("Esta semana"), listOf(newest).toSections(dec27).map(CopySection::title))
    }

    @Test
    fun `a damaged copy names the one to try`() {
        assertEquals(
            "Lo de este teléfono no cambió. Prueba con la de antes, del 24 de diciembre.",
            refusal(CopyRefusal.Damaged, before = momentOn(day = 24)).explanation(),
        )
        assertEquals("Elegir otra copia", refusal(CopyRefusal.Damaged).wayOut().label)
    }

    @Test
    fun `the oldest copy damaged sends to any other`() {
        assertEquals("Lo de este teléfono no cambió. Prueba con otra.", refusal(CopyRefusal.Damaged).explanation())
    }

    @Test
    fun `the only copy damaged offers no other`() {
        val refused: RefusedCopy = refusal(CopyRefusal.Damaged, hasOthers = false)

        assertEquals("Lo de este teléfono no cambió. Es la única que hay en tu cuenta.", refused.explanation())
        assertEquals("Entendido", refused.wayOut().label)
    }

    @Test
    fun `a copy of a newer app sends to the update`() {
        val refused: RefusedCopy = refusal(CopyRefusal.FromANewerApp)

        assertEquals("Esa copia es de una versión más nueva", refused.reason.title())
        assertEquals("Actualizar JustChill", refused.wayOut().label)
    }

    @Test
    fun `every refusal says the phone did not change`() {
        for (reason: CopyRefusal in CopyRefusal.entries) {
            assertTrue("Lo de este teléfono no cambió." in refusal(reason).explanation(), "$reason")
            assertTrue("Lo de este teléfono no cambió." in reason.whyCopiesWereNotRead(), "$reason")
        }
    }

    @Test
    fun `only a lost connection blames the internet`() {
        val blaming: List<CopyRefusal> =
            CopyRefusal.entries.filter { reason: CopyRefusal -> "internet" in reason.whyCopiesWereNotRead() }

        assertEquals(listOf(CopyRefusal.NoConnection), blaming)
    }

    @Test
    fun `an account with no copies asks about another email`() {
        assertEquals(
            "Entraste con ana@example.com. ¿Las guardaste con otro correo?",
            noCopiesText(SessionUiState.SignedIn("ana@example.com")),
        )
    }

    private fun refusal(reason: CopyRefusal, before: CopyMoment? = null, hasOthers: Boolean = true): RefusedCopy =
        RefusedCopy(copy = newest, reason = reason, before = before, hasOthers = hasOthers)
}
