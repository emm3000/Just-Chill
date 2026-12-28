package com.emm.justchill.feature.transaction.capture

import com.emm.justchill.core.domain.transaction.TransactionType
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TransactionDateStateTest {

    private val today = LocalDate(2026, Month.AUGUST, 10)

    @Test
    fun add_state_carries_the_selected_day_itself() {
        val state = AddTransactionUiState(today = today, date = LocalDate(2026, Month.MARCH, 4))

        assertEquals(LocalDate(2026, Month.MARCH, 4), state.date)
    }

    @Test
    fun add_state_label_is_derived_from_the_selected_day() {
        val state = AddTransactionUiState(today = today, date = today)

        assertEquals("Hoy", state.dateLabel)
        assertEquals("4 mar", state.copy(date = LocalDate(2026, Month.MARCH, 4)).dateLabel)
        assertEquals("Ayer", state.copy(date = LocalDate(2026, Month.AUGUST, 9)).dateLabel)
    }

    @Test
    fun add_state_label_follows_a_copy_of_the_value() {
        val state = AddTransactionUiState(today = today, date = today)

        assertEquals("Hoy", state.dateLabel)
        assertEquals("13 jun", state.copy(date = LocalDate(2026, Month.JUNE, 13)).dateLabel)
    }

    @Test
    fun add_state_day_is_unset_until_one_is_picked() {
        assertNull(AddTransactionUiState(today = today).date)
    }

    @Test
    fun add_state_reads_an_unset_day_as_Hoy_whatever_today_is() {
        assertEquals("Hoy", AddTransactionUiState(today = today).dateLabel)
        assertEquals("Hoy", AddTransactionUiState(today = LocalDate(2027, Month.JANUARY, 1)).dateLabel)
    }

    @Test
    fun add_state_picked_day_is_labelled_against_today() {
        val picked = AddTransactionUiState(today = today, date = today)

        assertEquals("Hoy", picked.dateLabel)
        assertEquals("Ayer", picked.copy(today = LocalDate(2026, Month.AUGUST, 11)).dateLabel)
        assertEquals(today, picked.copy(today = LocalDate(2026, Month.AUGUST, 11)).date)
    }

    @Test
    fun add_state_defaults_transactionType_to_Spend() {
        assertEquals(TransactionType.Spend, AddTransactionUiState(today = today).transactionType)
    }
}
