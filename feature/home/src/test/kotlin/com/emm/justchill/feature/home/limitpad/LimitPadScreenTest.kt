package com.emm.justchill.feature.home.limitpad

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.presentation.amount.KeypadKey
import com.emm.justchill.core.presentation.amount.TypedAmount
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.feature.home.DECEMBER
import com.emm.justchill.feature.home.ReadFailure
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals

private const val LONG_ENOUGH_TO_BE_TOLD_MS: Long = 1_000L

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h640dp-xxhdpi")
class LimitPadScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val first: LimitPadUiState = LimitPadUiState(
        read = LimitRead.Answered(month = DECEMBER, limit = null, spentMonthBefore = Money.Zero),
        typed = TypedAmount("1800"),
    )
    private val change: LimitPadUiState = first.copy(
        read = LimitRead.Answered(month = DECEMBER, limit = Money(180_000L), spentMonthBefore = Money.Zero),
    )
    private var state: LimitPadUiState by mutableStateOf(first)
    private val intents: MutableList<LimitPadIntent> = mutableListOf()
    private var backs: Int = 0

    @Test
    fun `the keys have no point`() {
        render(first)

        composeRule.onNodeWithContentDescription("0").assertExists()
        composeRule.onNodeWithContentDescription("Punto decimal").assertDoesNotExist()
    }

    @Test
    fun `a key types its digit`() {
        render(first)

        composeRule.onNodeWithContentDescription("7").performClick()

        assertEquals(listOf<LimitPadIntent>(LimitPadIntent.KeyPressed(KeypadKey.Digit(7))), intents)
    }

    @Test
    fun `the main button uses the limit`() {
        render(first)

        composeRule.onNodeWithText("Usar este límite").performClick()

        assertEquals(listOf<LimitPadIntent>(LimitPadIntent.UseLimitClicked), intents)
    }

    @Test
    fun `the main button can be pressed with nothing typed`() {
        render(first.copy(typed = TypedAmount()))

        composeRule.onNodeWithText("Usar este límite").assertIsEnabled()
    }

    @Test
    fun `going on without a limit leaves the pad`() {
        render(first)

        composeRule.onNodeWithText("Seguir sin límite").performClick()

        assertEquals(1, backs)
        assertEquals(emptyList(), intents)
    }

    @Test
    fun `quitting the limit asks nothing`() {
        render(change)

        composeRule.onNodeWithText("Quitar el límite").performClick()

        assertEquals(listOf<LimitPadIntent>(LimitPadIntent.RemoveLimitClicked), intents)
        composeRule.onNode(isDialog()).assertDoesNotExist()
    }

    @Test
    fun `the arrow leaves the pad`() {
        render(first)

        composeRule.onNodeWithContentDescription("Volver").performClick()

        assertEquals(1, backs)
    }

    @Test
    fun `no key can be pressed while saving`() {
        render(change)
        composeRule.onNodeWithContentDescription("7").assertIsEnabled()

        state = change.copy(attempt = LimitAttempt.Running(LimitChange.Set), attemptCount = 1)

        composeRule.onNodeWithContentDescription("7").assertIsNotEnabled()
    }

    @Test
    fun `the main button is off while the limit is quitted`() {
        render(change)
        composeRule.onNodeWithText("Usar este límite").assertIsEnabled()

        state = change.copy(attempt = LimitAttempt.Running(LimitChange.Remove), attemptCount = 1)

        composeRule.onNodeWithText("Usar este límite").assertIsNotEnabled()
    }

    @Test
    fun `the limit cannot be quitted while it is saved`() {
        render(change)
        composeRule.onNodeWithText("Quitar el límite").assertIsEnabled()

        state = change.copy(attempt = LimitAttempt.Running(LimitChange.Set), attemptCount = 1)

        composeRule.onNodeWithText("Quitar el límite").assertIsNotEnabled()
    }

    @Test
    fun `TalkBack is told why zero is refused`() {
        render(first.copy(typed = TypedAmount()))

        state = state.copy(attempt = LimitAttempt.Refused, attemptCount = 1)
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(LONG_ENOUGH_TO_BE_TOLD_MS)

        composeRule.onNodeWithContentDescription("El límite empieza en", substring = true)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
    }

    @Test
    fun `the question is a heading`() {
        render(first)

        composeRule.onNode(isHeading() and hasText(LIMIT_QUESTION)).assertExists()
    }

    @Test
    fun `a limit that could not be read shows no amount`() {
        render(change)
        composeRule.onNodeWithContentDescription("S/\u00A01,800").assertExists()

        state = LimitPadUiState(read = LimitRead.Unreadable(ReadFailure()))

        composeRule.onNodeWithText("No pudimos leer tu límite").assertExists()
        composeRule.onNodeWithContentDescription("S/", substring = true).assertDoesNotExist()
    }

    @Test
    fun `a failure can be tried again`() {
        render(LimitPadUiState(read = LimitRead.Unreadable(ReadFailure())))

        composeRule.onNodeWithText("Reintentar").performClick()

        assertEquals(listOf<LimitPadIntent>(LimitPadIntent.RetryClicked), intents)
    }

    private fun render(shown: LimitPadUiState) {
        state = shown
        composeRule.setContent {
            EmmTheme {
                LimitPadScreen(state = state, onIntent = { intents += it }, onBack = { backs++ })
            }
        }
        composeRule.waitForIdle()
    }
}
