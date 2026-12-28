package com.emm.justchill.feature.transaction.capture

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val START_WITH_DRAWING: Float = 40f
private const val START_WITHOUT_DRAWING: Float = 16f
private const val ACCOUNT: String = "Billetera"
private const val DAY: String = "5 dic"
private const val NOTE: String = "Menú con Ana en el mercado"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w1000dp-h1000dp-mdpi")
class PadDetailsRowTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val window: PadWindow = PadWindow(composeRule)

    @Test
    fun `the three chips say what they are`() {
        window.state = padWith("Comida", note = "menú con Ana")
        window.show()

        listOf("Con qué: Yape", "Cuándo: hoy", "Nota: menú con Ana").forEach { spoken: String ->
            composeRule.onNodeWithContentDescription(spoken).assertIsDisplayed()
        }
    }

    @Test
    fun `each chip says what a press changes`() {
        window.state = padWith("Comida", note = "menú con Ana")
        window.show()

        val actions: Map<String, String?> =
            listOf("Con qué: Yape", "Cuándo: hoy", "Nota: menú con Ana").associateWith { spoken: String ->
                composeRule.onNodeWithContentDescription(spoken).fetchSemanticsNode()
                    .config[SemanticsActions.OnClick].label
            }

        val expected: Map<String, String?> = mapOf(
            "Con qué: Yape" to "Cambiar con qué",
            "Cuándo: hoy" to "Cambiar el día",
            "Nota: menú con Ana" to "Cambiar la nota",
        )
        assertEquals(expected, actions)
    }

    @Test
    fun `an empty note says it can be added`() {
        window.show()

        composeRule.onNodeWithContentDescription("Agregar una nota").performClick()

        assertEquals<AddTransactionIntent>(
            AddTransactionIntent.OnSheetRequested(AddTransactionSheet.Note),
            window.intents.last(),
        )
    }

    @Test
    fun `the row gives way in the order of the ticket, one step at a time`() {
        window.width = 600.dp
        window.state = padWith("Comida", accountName = ACCOUNT, note = NOTE)
            .copy(date = LocalDate(2026, Month.DECEMBER, 5))
        window.show()

        val steps: List<Step> = (600 downTo 230).map { width: Int ->
            window.width = width.dp
            composeRule.waitForIdle()
            assertFalse(window.isCut(DAY), "the day is cut at $width")
            stepNow()
        }

        assertEquals(Step.entries, steps.distinct())
        assertEquals(steps.sorted(), steps)
    }

    @Test
    fun `the drawings leave at the first dp that cannot hold them`() {
        window.width = 600.dp
        window.state = padWith("Comida", accountName = ACCOUNT, note = NOTE)
        window.show()
        val usedWidth: Int = rowWidth()

        window.width = (usedWidth + 40).dp
        composeRule.waitForIdle()
        assertEquals(Step.Whole, stepNow())

        window.width = (usedWidth + 39).dp
        composeRule.waitForIdle()
        assertEquals(Step.NoDrawings, stepNow())
    }

    @Test
    fun `the note is never narrower than its empty name`() {
        window.width = 240.dp
        window.state = padWith("Comida", accountName = ACCOUNT, note = NOTE)
        window.show()
        val cutNote: Float = widthOf(NOTE)

        window.width = 600.dp
        window.state = padWith("Comida", accountName = ACCOUNT)
        composeRule.waitForIdle()

        val drawing: Float = START_WITH_DRAWING - START_WITHOUT_DRAWING
        assertEquals(widthOf("Nota") - drawing, cutNote)
    }

    private enum class Step { Whole, NoDrawings, NoteCut, AccountCut }

    private fun stepNow(): Step {
        val starts: Set<Float> = setOf(startOfAccount(), window.startOf(NOTE))
        assertEquals(1, starts.size, "the drawings leave together")
        return when {
            window.isCut(ACCOUNT) -> Step.AccountCut
            window.isCut(NOTE) -> Step.NoteCut
            starts.single() == START_WITHOUT_DRAWING -> Step.NoDrawings
            else -> Step.Whole.also { assertEquals(START_WITH_DRAWING, starts.single()) }
        }
    }

    private fun startOfAccount(): Float = window.startOf(ACCOUNT)

    private fun rowWidth(): Int {
        val account: SemanticsNode = window.chipOf(window.label(ACCOUNT).fetchSemanticsNode())
        val note: SemanticsNode = window.chipOf(window.label(NOTE).fetchSemanticsNode())
        assertTrue(note.boundsInRoot.right > account.boundsInRoot.left)
        return (note.boundsInRoot.right - account.boundsInRoot.left).toInt()
    }

    private fun widthOf(text: String): Float = window.chipOf(window.label(text).fetchSemanticsNode()).boundsInRoot.width
}
