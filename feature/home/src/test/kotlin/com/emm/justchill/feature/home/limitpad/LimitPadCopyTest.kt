package com.emm.justchill.feature.home.limitpad

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.feature.home.DECEMBER
import kotlinx.datetime.Month
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LimitPadCopyTest {

    private val first: LimitRead.Answered =
        LimitRead.Answered(month = DECEMBER, limit = null, spentMonthBefore = Money.Zero)
    private val change: LimitRead.Answered = first.copy(limit = Money(180_000L))

    @Test
    fun `what was spent in the month before helps to choose`() {
        assertEquals("En noviembre gastaste S/\u00A01,590.00.", change.copy(spentMonthBefore = Money(159_000L)).hint())
    }

    @Test
    fun `a first limit is helped by the month before too`() {
        assertEquals("En noviembre gastaste S/\u00A01,590.00.", first.copy(spentMonthBefore = Money(159_000L)).hint())
    }

    @Test
    fun `January looks back at December`() {
        val january: LimitRead.Answered =
            change.copy(month = YearMonth(2027, Month.JANUARY), spentMonthBefore = Money(159_000L))

        assertEquals("En diciembre gastaste S/\u00A01,590.00.", january.hint())
    }

    @Test
    fun `a first limit with nothing spent before may wait`() {
        assertEquals(
            "Si no sabes cuánto, sigue sin límite: el próximo mes ya verás cuánto gastas.",
            first.hint(),
        )
    }

    @Test
    fun `a limit to change with nothing spent before has no hint`() {
        assertNull(change.hint())
    }

    @Test
    fun `a first limit says that it only informs`() {
        assertEquals("No bloquea nada ni te manda avisos.", first.note(LimitAttempt.None))
    }

    @Test
    fun `a limit to change says from when it holds`() {
        assertEquals("Vale desde diciembre. Los meses de antes no cambian.", change.note(LimitAttempt.None))
    }

    @Test
    fun `saving keeps the note`() {
        assertEquals(change.note(LimitAttempt.None), change.note(LimitAttempt.Running(LimitChange.Set)))
    }

    @Test
    fun `a first limit of zero is told why`() {
        assertEquals(
            "El límite empieza en S/\u00A01. Si no quieres uno, sigue sin límite.",
            first.note(LimitAttempt.Refused),
        )
    }

    @Test
    fun `a limit changed to zero is told why`() {
        assertEquals(
            "El límite empieza en S/\u00A01. Si ya no quieres uno, quítalo.",
            change.note(LimitAttempt.Refused),
        )
    }

    @Test
    fun `each change that fails says so`() {
        assertEquals(
            listOf("No se guardó. Prueba otra vez.", "No se quitó. Prueba otra vez."),
            LimitChange.entries.map { failed: LimitChange -> change.note(LimitAttempt.Failed(failed)) },
        )
    }
}
