package com.emm.justchill.feature.report.components

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.feature.report.MonthSpendUi
import com.emm.justchill.feature.report.MonthTiming
import com.emm.justchill.feature.report.december
import kotlin.test.Test
import kotlin.test.assertEquals

class LimitRunTest {

    private val formerLimit = Money(100_000L)
    private val newLimit = Money(200_000L)

    @Test
    fun `one limit is one line under every month that had it`() {
        assertEquals(
            listOf(LimitRun(firstBar = 0, lastBar = 2, fraction = 1f)),
            runsOf(listOf(newLimit, newLimit, newLimit)),
        )
    }

    @Test
    fun `a limit that changed is a line at each height`() {
        assertEquals(
            listOf(
                LimitRun(firstBar = 0, lastBar = 1, fraction = 0.5f),
                LimitRun(firstBar = 2, lastBar = 2, fraction = 1f),
            ),
            runsOf(listOf(formerLimit, formerLimit, newLimit)),
        )
    }

    @Test
    fun `a month with no limit breaks the line`() {
        assertEquals(
            listOf(
                LimitRun(firstBar = 0, lastBar = 0, fraction = 1f),
                LimitRun(firstBar = 2, lastBar = 2, fraction = 1f),
            ),
            runsOf(listOf(newLimit, null, newLimit)),
        )
    }

    @Test
    fun `months with no limit have no line`() {
        assertEquals(emptyList(), runsOf(listOf(null, null)))
    }

    private fun runsOf(limits: List<Money?>): List<LimitRun> {
        val months: List<MonthSpendUi> = YearMonth.windowEndingAt(december, limits.size)
            .zip(limits) { month: YearMonth, limit: Money? -> MonthSpendUi(month, Money(50_000L), limit) }
        return limitRuns(monthBars(months, MonthTiming.Current))
    }
}
