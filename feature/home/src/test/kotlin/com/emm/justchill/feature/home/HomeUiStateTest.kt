package com.emm.justchill.feature.home

import com.emm.justchill.core.domain.shared.YearMonth
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlin.test.Test
import kotlin.test.assertEquals

class HomeUiStateTest {

    @Test
    fun `the months go from the first of the ledger to the current one`() {
        val page: HomePage.Read = pageOfNewLedger(december(27), spend(LocalDate(2026, Month.OCTOBER, 31), 100L))

        assertEquals(listOf(YearMonth(2026, Month.OCTOBER), NOVEMBER, DECEMBER), stateOf(page).pickableMonths)
    }

    @Test
    fun `the months cross the year`() {
        val today = LocalDate(2027, Month.JANUARY, 1)
        val page: HomePage.Read = pageOfNewLedger(today, spend(december(31), 100L))

        assertEquals(listOf(DECEMBER, YearMonth(2027, Month.JANUARY)), stateOf(page).pickableMonths)
    }

    @Test
    fun `a ledger begun this month offers this month alone`() {
        assertEquals(listOf(DECEMBER), stateOf(firstMovementPage()).pickableMonths)
    }

    @Test
    fun `a ledger dated in a later month still offers this one`() {
        val page: HomePage.Read = pageOfNewLedger(december(27), spend(LocalDate(2027, Month.JANUARY, 5), 100L))

        assertEquals(listOf(DECEMBER), stateOf(page).pickableMonths)
    }

    @Test
    fun `the month shown is offered when the ledger now begins after it`() {
        val page: HomePage.Read = closedPage(spend(december(5), 100L))

        assertEquals(listOf(NOVEMBER, DECEMBER), stateOf(page).pickableMonths)
    }

    @Test
    fun `the page of another month is not shown under this one`() {
        assertEquals(HomePage.Loading, stateOf(comparedPage()).copy(month = NOVEMBER).page)
    }

    @Test
    fun `the place in a month is kept under a key that another process can find`() {
        assertEquals("2026-11-01", stateOf(comparedPage()).copy(month = NOVEMBER).placeKey)
    }
}
