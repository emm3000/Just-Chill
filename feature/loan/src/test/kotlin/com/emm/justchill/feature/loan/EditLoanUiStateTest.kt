package com.emm.justchill.feature.loan

import com.emm.justchill.core.presentation.date.dateShortcutsOf
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import org.junit.Test
import kotlin.test.assertEquals

class EditLoanUiStateTest {

    @Test
    fun `the date sheet offers the shortcuts of the state's day`() {
        val today: LocalDate = LocalDate(2026, Month.AUGUST, 28)
        val state: EditLoanUiState = EditLoanUiState(today = today, date = LocalDate(2026, Month.AUGUST, 10))

        assertEquals(dateShortcutsOf(today), state.dateShortcuts)
    }

    @Test
    fun `the form offers at most the first three known people`() {
        val state: EditLoanUiState = EditLoanUiState(
            today = LocalDate(2026, Month.AUGUST, 28),
            personSuggestions = listOf("Ana", "Beto", "Carla", "Diego"),
        )

        assertEquals(listOf("Ana", "Beto", "Carla"), state.offeredPeople)
    }
}
