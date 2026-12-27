package com.emm.justchill.feature.transaction.list

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.ui.theme.EmmTheme
import kotlinx.datetime.Month
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private val PHONE_WIDTH: Dp = 360.dp
private val PHONE_HEIGHT: Dp = 640.dp
private const val MOVEMENTS: Int = 28
private const val TITLE_TOP: Int = 2
private const val TITLE_BOTTOM: Int = 42
private const val TAP_STEP: Int = 8
private const val GAP_INSET: Float = 24f

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h640dp-mdpi")
class PinnedMonthTitleTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val openedMovements: MutableList<String> = mutableListOf()

    @Test
    fun `search stays in reach with the month scrolled down`() {
        scrollDown(monthOf(MOVEMENTS))

        composeRule.onNodeWithContentDescription("Buscar transacciones").assertIsDisplayed()
    }

    @Test
    fun `the filter stays in reach with the month scrolled down`() {
        scrollDown(monthOf(MOVEMENTS))

        composeRule.onNodeWithContentDescription("Filtrar movimientos").assertIsDisplayed()
    }

    @Test
    fun `the month stays named with its rows scrolled down`() {
        scrollDown(monthOf(MOVEMENTS))

        composeRule.onNode(hasText("Mayo") and isHeading()).assertIsDisplayed()
    }

    @Test
    fun `a tap on the gap before search opens no movement hidden behind`() {
        scrollDown(monthOf(MOVEMENTS))

        tapTheGapBeforeSearch()

        assertEquals(emptyList(), openedMovements)
    }

    @Test
    fun `the gap before search is nothing TalkBack can click`() {
        scrollDown(monthOf(MOVEMENTS))

        composeRule.onAllNodes(
            hasClickAction() and !hasText("Mayo") and !hasContentDescription("Pan", substring = true),
        )
            .assertCountEquals(2)
    }

    @Test
    fun `a drag that starts on the pinned title scrolls the month`() {
        scrollDown(monthOf(MOVEMENTS))
        val before: Float = scrolled()

        val gap: Offset = gapBeforeSearch()
        list().performTouchInput { swipe(start = gap, end = gap + Offset(0f, 200f)) }

        assertTrue(scrolled() < before, "the month stayed at $before")
    }

    @Test
    fun `the longest title at twice the font leaves three quarters of the screen to the rows`() {
        val september = YearMonth(2025, Month.SEPTEMBER)
        val state: SeeTransactionsUiState = monthOf(MOVEMENTS)
            .copy(month = september, currentMonth = FIXTURE_MONTH)

        scrollDown(state, fontScale = 2f)

        val title: DpRect = composeRule.onNode(hasText(state.monthTitle) and isHeading()).getUnclippedBoundsInRoot()
        val search: DpRect = composeRule.onNodeWithContentDescription("Buscar transacciones").getUnclippedBoundsInRoot()
        val pinnedHeight: Dp = maxOf(title.bottom, search.bottom) - minOf(title.top, search.top)
        assertTrue(
            pinnedHeight <= PHONE_HEIGHT / 4,
            "the pinned row measures $pinnedHeight: title $title, search $search",
        )
    }

    private fun tapTheGapBeforeSearch() {
        val gap: Offset = gapBeforeSearch()
        list().performTouchInput {
            (TITLE_TOP..TITLE_BOTTOM step TAP_STEP).forEach { y: Int -> click(gap.copy(y = y.toFloat())) }
        }
    }

    private fun gapBeforeSearch(): Offset {
        val search: DpRect = composeRule.onNodeWithContentDescription("Buscar transacciones").getUnclippedBoundsInRoot()
        return Offset(x = search.left.value - GAP_INSET, y = TITLE_BOTTOM.toFloat())
    }

    private fun list(): SemanticsNodeInteraction = composeRule.onNode(hasScrollToNodeAction())

    private fun scrolled(): Float =
        list().fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange].value()

    private fun scrollDown(state: SeeTransactionsUiState, fontScale: Float = 1f) {
        composeRule.setContent {
            val density: Density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                EmmTheme {
                    Box(Modifier.requiredSize(PHONE_WIDTH, PHONE_HEIGHT)) {
                        SeeTransactionsContent(state = state, onIntent = {}, navigateToEdit = openedMovements::add)
                    }
                }
            }
        }
        composeRule.onNode(
            hasScrollToNodeAction(),
        ).performScrollToNode(hasContentDescription("Pan 1,", substring = true))
        composeRule.onNode(hasContentDescription("Pan $MOVEMENTS,", substring = true)).assertDoesNotExist()
    }
}
