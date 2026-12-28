package com.emm.justchill.feature.home

import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlin.math.hypot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val DAY_WIDTH: Float = 10f
private const val TOP: Float = 20f
private const val BASELINE: Float = 150f
private const val GAP: Float = 21f
private const val NEAR: Float = 0.1f

class MonthLineShapeTest {

    private val frame: ChartFrame = ChartFrame(
        width = 330f,
        height = 160f,
        topInset = TOP,
        bottomInset = 10f,
        endInset = 20f,
        gapBeforeDot = GAP,
    )

    @Test
    fun `the dot stands on today`() {
        assertEquals(27 * DAY_WIDTH, shapeOf(comparedAnswer()).today.x, NEAR)
    }

    @Test
    fun `the dot of the last day keeps clear of the edge`() {
        val answer: MonthAnswer = answerOn(december(31), spend(december(5), 1_000L))

        assertEquals(frame.width - frame.endInset, shapeOf(answer).today.x, NEAR)
    }

    @Test
    fun `the line starts on the baseline at the edge`() {
        assertEquals(ChartPoint(0f, BASELINE), shapeOf(comparedAnswer()).line.first())
    }

    @Test
    fun `the line ends before the dot`() {
        val shape: MonthLineShape = shapeOf(comparedAnswer())

        assertEquals(GAP, shape.line.last().distanceTo(shape.today), 1f)
    }

    @Test
    fun `the line never goes down`() {
        val line: List<ChartPoint> = shapeOf(comparedAnswer()).line

        assertTrue(line.size > 100, "${line.size} points")
        assertEquals(emptyList(), line.zipWithNext().filter { (before, after) -> after.y > before.y + NEAR })
    }

    @Test
    fun `the line of the month before never goes down`() {
        val line: List<ChartPoint> = shapeOf(comparedAnswer()).monthBefore

        assertTrue(line.size > 100, "${line.size} points")
        assertEquals(emptyList(), line.zipWithNext().filter { (before, after) -> after.y > before.y + NEAR })
    }

    @Test
    fun `the line of the month before ends on its own last day`() {
        assertEquals(30 * DAY_WIDTH, shapeOf(comparedAnswer()).monthBefore.last().x, NEAR)
    }

    @Test
    fun `a longer month before stays inside the chart`() {
        val february = YearMonth(2027, Month.FEBRUARY)
        val answer: MonthAnswer = answerOn(
            LocalDate(february.year, february.month, 28),
            *everyDayOf(february.previous()),
            *everyDayOf(february),
        )

        assertEquals(frame.width - frame.endInset, shapeOf(answer).monthBefore.last().x, NEAR)
    }

    @Test
    fun `the higher of the two lines reaches the top`() {
        val shape: MonthLineShape = shapeOf(comparedAnswer())

        assertEquals(TOP, shape.monthBefore.last().y, NEAR)
        assertTrue(shape.today.y > TOP)
    }

    @Test
    fun `this month reaches the top when it spent more`() {
        val answer: MonthAnswer = answerOn(december(27), spend(november(3), 500L), spend(december(3), 1_000L))

        assertEquals(TOP, shapeOf(answer).today.y, NEAR)
    }

    @Test
    fun `both lines share one scale`() {
        val answer: MonthAnswer = answerOn(december(27), spend(november(3), 1_000L), spend(december(3), 500L))

        assertEquals((TOP + BASELINE) / 2, shapeOf(answer).today.y, NEAR)
    }

    @Test
    fun `no line leaves the chart on any day of the month`() {
        (1..31).forEach { day: Int ->
            val shape: MonthLineShape =
                shapeOf(answerOn(december(day), *everyDayOf(NOVEMBER), *everyDayOf(DECEMBER)))
            val points: List<ChartPoint> = shape.line + shape.monthBefore + shape.today

            assertTrue(shape.today.y < BASELINE, "$day")
            assertEquals(emptyList(), points.filterNot(::isInsideTheChart), "$day")
        }
    }

    @Test
    fun `a month with nothing spent lies on the baseline`() {
        val shape: MonthLineShape = shapeOf(answerOn(december(27)))

        assertEquals(ChartPoint(27 * DAY_WIDTH, BASELINE), shape.today)
        assertEquals(setOf(BASELINE), shape.line.map(ChartPoint::y).toSet())
    }

    @Test
    fun `the first day has no room for a line before its dot`() {
        val shape: MonthLineShape = shapeOf(answerOn(december(1), spend(november(3), 1_000L)))

        assertEquals(ChartPoint(DAY_WIDTH, BASELINE), shape.today)
        assertEquals(emptyList(), shape.line)
        assertEquals(emptyList(), shape.ground)
    }

    @Test
    fun `the ground runs under the line up to today`() {
        val shape: MonthLineShape = shapeOf(comparedAnswer())

        assertEquals(shape.today, shape.ground.last())
    }

    @Test
    fun `a month before that spent nothing in the days drawn has no line`() {
        val answer: MonthAnswer = answerOn(
            LocalDate(2027, Month.FEBRUARY, 27),
            spend(LocalDate(2027, Month.JANUARY, 31), 9_000L),
            spend(LocalDate(2027, Month.FEBRUARY, 3), 1_000L),
        )

        assertEquals(emptyList(), shapeOf(answer).monthBefore)
    }

    @Test
    fun `the first movement ever is a dot alone`() {
        val shape: MonthLineShape = shapeOf(firstMovementAnswer())

        assertEquals(27 * DAY_WIDTH, shape.today.x, NEAR)
        assertEquals(emptyList(), shape.line + shape.ground + shape.monthBefore)
    }

    @Test
    fun `the dot of the first movement stands between the baseline and the top`() {
        assertTrue(shapeOf(firstMovementAnswer()).today.y in TOP + 40f..BASELINE - 40f)
    }

    private fun shapeOf(answer: MonthAnswer): MonthLineShape = monthLineShape(answer, frame)

    private fun everyDayOf(month: YearMonth): Array<TransactionWithCategory> =
        month.dates().map { date: LocalDate -> spend(date, 1_000L) }.toTypedArray()

    private fun isInsideTheChart(point: ChartPoint): Boolean =
        point.x in 0f..frame.width - frame.endInset + NEAR && point.y in TOP - NEAR..BASELINE + NEAR

    private fun ChartPoint.distanceTo(other: ChartPoint): Float = hypot(x - other.x, y - other.y)
}
