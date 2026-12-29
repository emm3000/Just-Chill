package com.emm.justchill.shell

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.domain.limit.MonthlyLimitRepository
import com.emm.justchill.core.testing.FakeMonthlyLimits
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertTrue

private const val LONGER_THAN_THE_RETRIES_MILLIS: Long = 10_000L
private const val PAST_THE_END: Float = 10_000f
private val WINDOW_HEIGHT: Dp = 640.dp

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-mdpi", fontScale = 1.3f)
class LimitClearOfTheBarTest {

    private val limits: FakeMonthlyLimits = FakeMonthlyLimits()

    @get:Rule(order = 0)
    val host: AppHostRule = AppHostRule(overrides = module { factory<MonthlyLimitRepository> { limits } })

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `the notice of a limit that could not be read is above the bar`() {
        limits.isReadable = false
        openInicio(shows = "No pudimos leer tu límite")

        assertAboveTheBar("Reintentar")
    }

    @Test
    fun `the whole offer can be brought above the bar`() {
        openInicio(shows = "¿Quieres saber cuánto te queda?")

        composeRule.onNode(hasScrollToNodeAction())
            .performSemanticsAction(SemanticsActions.ScrollBy) { scrollBy -> assertTrue(scrollBy(0f, PAST_THE_END)) }
        composeRule.waitForIdle()

        assertAboveTheBar("Poner un límite")
        assertAboveTheBar("Ahora no")
    }

    @Test
    fun `the limit pad has no bar over its button`() {
        openInicio(shows = "¿Quieres saber cuánto te queda?")
        composeRule.onNode(hasScrollToNodeAction())
            .performSemanticsAction(SemanticsActions.ScrollBy) { scrollBy -> assertTrue(scrollBy(0f, PAST_THE_END)) }
        composeRule.onNodeWithText("Poner un límite").performClick()

        composeRule.waitUntilDrawn(hasText("Usar este límite"))
        composeRule.waitForIdle()

        composeRule.tab("Inicio").assertDoesNotExist()
        val button: DpRect = composeRule.onNodeWithText("Usar este límite").getUnclippedBoundsInRoot()
        assertTrue(button.bottom <= WINDOW_HEIGHT, "$button")
    }

    private fun openInicio(shows: String) {
        host.saveASpend()
        composeRule.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
        composeRule.waitUntil(timeoutMillis = LONGER_THAN_THE_RETRIES_MILLIS) {
            composeRule.onAllNodesWithText(shows).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.tab("Inicio").assertExists()
    }

    private fun assertAboveTheBar(label: String) {
        val bar: DpRect = composeRule.tab("Inicio").getUnclippedBoundsInRoot()
        val shown: DpRect = composeRule.onNodeWithText(label).getUnclippedBoundsInRoot()
        assertTrue(shown.top >= 0.dp && shown.bottom <= bar.top, "$label at $shown, the bar at $bar")
    }
}
