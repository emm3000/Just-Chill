package com.emm.justchill.feature.loan

import com.emm.justchill.core.presentation.date.dateShortcutsOf
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import org.junit.Test
import kotlin.test.assertEquals

class AddEditLoanUiStateTest {

    @Test
    fun `the date sheet offers the shortcuts of the state's day`() {
        val today: LocalDate = LocalDate(2026, Month.AUGUST, 28)
        val state: AddEditLoanUiState = AddEditLoanUiState(today = today, date = LocalDate(2026, Month.AUGUST, 10))

        assertEquals(dateShortcutsOf(today), state.dateShortcuts)
    }

    @Test
    fun `the form offers the first three known people and leaves the rest to typing`() {
        val state: AddEditLoanUiState = AddEditLoanUiState(
            today = LocalDate(2026, Month.AUGUST, 28),
            personSuggestions = listOf("Ana", "Beto", "Carla", "Diego"),
        )

        assertEquals(listOf("Ana", "Beto", "Carla"), state.offeredPeople)
    }
}
