package com.emm.justchill.feature.home

import com.emm.justchill.core.domain.shared.Money
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val TOP: Float = 20f
private const val BASELINE: Float = 150f
private const val DOT_RADIUS: Float = 10f
private const val LINE_RADIUS: Float = 4f
private const val NEAR: Float = 0.1f

class LimitLineShapeTest {

    private val frame: ChartFrame = ChartFrame(
        width = 330f,
        height = 160f,
        topInset = TOP,
        bottomInset = 10f,
        endInset = 20f,
        gapBeforeDot = 21f,
    )

    @Test
    fun `a limit not reached is the top of the chart`() {
        val shape: MonthLineShape = shapeOf(comparedPage(limit = Money(180_000L)).answer)

        assertEquals(TOP, limitOf(shape).y, NEAR)
        assertTrue(shape.dot.y > TOP)
    }

    @Test
    fun `half the limit stands at half its height`() {
        val answer: MonthAnswer = answerOn(december(27), spend(december(3), 5_000L), limit = Money(10_000L))

        assertEquals((TOP + BASELINE) / 2, shapeOf(answer).dot.y, NEAR)
    }

    @Test
    fun `over the limit what was spent is the top`() {
        val shape: MonthLineShape = shapeOf(overLimit())

        assertEquals(TOP, shape.dot.y, NEAR)
        assertEquals((TOP + BASELINE) / 2, limitOf(shape).y, NEAR)
    }

    @Test
    fun `a limit takes the place of the month before`() {
        assertTrue(shapeOf(comparedAnswer()).monthBefore.isNotEmpty())

        assertEquals(emptyList(), shapeOf(comparedPage(limit = Money(180_000L)).answer).monthBefore)
    }

    @Test
    fun `without a limit there is no dotted line`() {
        assertNull(shapeOf(comparedAnswer()).limit)
    }

    @Test
    fun `the line parts where it crosses the limit`() {
        val shape: MonthLineShape = shapeOf(overLimit())
        val limitY: Float = limitOf(shape).y

        assertEquals(shape.line.last(), shape.lineOverLimit.first())
        assertEquals(limitY, shape.lineOverLimit.first().y, NEAR)
        assertTrue(shape.line.all { point: ChartPoint -> point.y >= limitY })
        assertTrue(shape.lineOverLimit.all { point: ChartPoint -> point.y <= limitY })
    }

    @Test
    fun `a line at the limit has no part over it`() {
        val answer: MonthAnswer = answerOn(december(27), spend(december(3), 5_000L), limit = Money(5_000L))
        val shape: MonthLineShape = shapeOf(answer)

        assertTrue(shape.line.isNotEmpty())
        assertEquals(emptyList(), shape.lineOverLimit)
    }

    @Test
    fun `a closed month over its limit has one line`() {
        val shape: MonthLineShape = shapeOf(closedNovember(limit = Money(100_000L)).answer)

        assertTrue(shape.dot.y < limitOf(shape).y)
        assertEquals(emptyList(), shape.lineOverLimit)
    }

    @Test
    fun `the first day of the ledger with a limit is a dot alone`() {
        val answer: MonthAnswer =
            answerOfNewLedger(december(27), spend(december(27), 1_200L), limit = Money(180_000L))
        val shape: MonthLineShape = shapeOf(answer)

        assertNotNull(shape.limit)
        assertEquals(emptyList(), shape.line + shape.lineOverLimit + shape.ground)
    }

    @Test
    fun `the first day over the limit keeps the dot under the top`() {
        val answer: MonthAnswer = answerOfNewLedger(december(27), spend(december(27), 1_200L), limit = Money(1_100L))

        assertTrue(shapeOf(answer).dot.y > TOP + 40f)
        assertFalse(limitOf(shapeOf(answer)).isTop)
    }

    @Test
    fun `the first day of the ledger is a dot alone when the limit could not be read`() {
        val shape: MonthLineShape = shapeOf(firstMovementPage().withUnreadableLimit().answer)

        assertNull(shape.limit)
        assertTrue(shape.dot.y > TOP + 40f)
        assertEquals(emptyList(), shape.line + shape.ground)
    }

    @Test
    fun `a line under the limit is clear of its name`() {
        assertTrue(isClearOfName(shapeOf(comparedPage(limit = Money(180_000L)).answer)))
    }

    @Test
    fun `a line that crosses the limit after its name is clear of it`() {
        val answer: MonthAnswer =
            answerOn(december(27), spend(december(2), 3_000L), spend(december(24), 7_000L), limit = Money(5_000L))

        assertTrue(isClearOfName(shapeOf(answer)))
    }

    @Test
    fun `a line that crosses the limit under its name touches it`() {
        val answer: MonthAnswer = answerOn(december(27), spend(december(2), 10_000L), limit = Money(5_000L))

        assertFalse(isClearOfName(shapeOf(answer)))
    }

    @Test
    fun `a dot that reaches the limit under its name touches it`() {
        val atTheLimit: MonthAnswer = answerOn(december(2), spend(december(2), 5_000L), limit = Money(5_000L))
        val farUnder: MonthAnswer = answerOn(december(2), spend(december(2), 1_000L), limit = Money(5_000L))

        assertFalse(isClearOfName(shapeOf(atTheLimit)))
        assertTrue(isClearOfName(shapeOf(farUnder)))
    }

    private fun overLimit(): MonthAnswer =
        answerOn(december(27), spend(december(3), 5_000L), spend(december(20), 5_000L), limit = Money(5_000L))

    private fun isClearOfName(shape: MonthLineShape): Boolean = shape.isClearOf(
        name = NameCorner(end = 120f, bottom = limitOf(shape).y - 5f),
        dotRadius = DOT_RADIUS,
        lineRadius = LINE_RADIUS,
    )

    private fun limitOf(shape: MonthLineShape): LimitMark = assertNotNull(shape.limit)

    private fun shapeOf(answer: MonthAnswer): MonthLineShape = monthLineShape(answer, frame)
}
