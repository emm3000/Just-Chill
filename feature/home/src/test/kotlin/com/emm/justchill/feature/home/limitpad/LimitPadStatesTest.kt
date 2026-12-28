package com.emm.justchill.feature.home.limitpad

import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.presentation.amount.TypedAmount
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.feature.home.DECEMBER
import com.emm.justchill.feature.home.ReadFailure
import com.emm.justchill.feature.home.assertShownWithNoTextCut
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertTrue

private const val WHY_NOT_ZERO: String = "El límite empieza en S/\u00A01. Si no quieres uno, sigue sin límite."
private const val HOLDS_FROM: String = "Vale desde diciembre. Los meses de antes no cambian."

private val WindowHeight: Dp = 640.dp

@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-xxhdpi", fontScale = 1.3f)
class LimitPadStatesTest(private val theme: String) {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val first: LimitPadUiState = LimitPadUiState(
        read = LimitRead.Answered(month = DECEMBER, limit = null, spentMonthBefore = Money.Zero),
        typed = TypedAmount("1800"),
    )
    private val change: LimitPadUiState = first.copy(
        read = LimitRead.Answered(
            month = DECEMBER,
            limit = Money(999_999_900L),
            spentMonthBefore = Money(999_999_999L),
        ),
        typed = TypedAmount("9999999"),
    )

    @Test
    fun `a first limit is whole`() {
        render(first)

        assertWhole(
            LIMIT_QUESTION,
            "Si no sabes cuánto, sigue sin límite: el próximo mes ya verás cuánto gastas.",
            "No bloquea nada ni te manda avisos.",
            "Usar este límite",
            "Seguir sin límite",
        )
    }

    @Test
    fun `the largest limit to change is whole`() {
        render(change)

        assertWhole(
            LIMIT_QUESTION,
            "En noviembre gastaste S/\u00A09,999,999.99.",
            HOLDS_FROM,
            "Usar este límite",
            "Quitar el límite",
        )
    }

    @Test
    fun `zero refused is whole`() {
        render(first.copy(typed = TypedAmount(), attempt = LimitAttempt.Refused, attemptCount = 1))

        assertWhole(LIMIT_QUESTION, WHY_NOT_ZERO, "Usar este límite", "Seguir sin límite")
    }

    @Test
    fun `a change that failed is whole`() {
        render(change.copy(attempt = LimitAttempt.Failed(LimitChange.Set), attemptCount = 1))

        assertWhole("No se guardó. Prueba otra vez.", "Usar este límite", "Quitar el límite")
    }

    @Test
    fun `a change being saved is whole`() {
        render(change.copy(attempt = LimitAttempt.Running(LimitChange.Set), attemptCount = 1))

        assertWhole(HOLDS_FROM, "Quitar el límite")
    }

    @Test
    fun `a limit that could not be read is whole`() {
        render(LimitPadUiState(read = LimitRead.Unreadable(ReadFailure())))

        assertWhole("No pudimos leer tu límite", "Reintentar")
    }

    @Test
    fun `the hint does not touch the amount`() {
        render(first)

        val hint: DpRect = composeRule.onNodeWithText("Si no sabes cuánto", substring = true).getUnclippedBoundsInRoot()
        val amount: DpRect = composeRule.onNodeWithContentDescription("S/\u00A01,800").getUnclippedBoundsInRoot()
        assertTrue(amount.top - hint.bottom >= 8.dp, "the hint ends at $hint and the amount is at $amount")
    }

    @Test
    fun `every key stays in the window`() {
        render(first.copy(typed = TypedAmount(), attempt = LimitAttempt.Refused, attemptCount = 1))

        KEY_NAMES.forEach { name: String ->
            val key: SemanticsNodeInteraction = composeRule.onNodeWithContentDescription(name).assertIsDisplayed()
            key.assertHeightIsAtLeast(48.dp)
        }
    }

    @Test
    fun `both actions stay in the window`() {
        render(first.copy(typed = TypedAmount(), attempt = LimitAttempt.Refused, attemptCount = 1))

        listOf("Usar este límite", "Seguir sin límite").forEach { label: String ->
            val action: DpRect =
                composeRule.onNode(hasText(label) and hasClickAction()).getUnclippedBoundsInRoot()
            assertTrue(action.top >= 0.dp && action.bottom <= WindowHeight, "$label is at $action")
        }
    }

    private fun assertWhole(vararg expected: String) {
        expected.forEach { text: String -> composeRule.assertShownWithNoTextCut(text) }
    }

    private fun render(state: LimitPadUiState) {
        composeRule.setContent {
            EmmTheme(isDark = theme == DARK) {
                LimitPadScreen(state = state, onIntent = {}, onBack = {})
            }
        }
        composeRule.waitForIdle()
    }

    companion object {
        private const val DARK: String = "Oscuro"
        private const val LIGHT: String = "Claro"

        private val KEY_NAMES: List<String> = (0..9).map(Int::toString) + "Borrar"

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun themes(): List<String> = listOf(DARK, LIGHT)
    }
}
