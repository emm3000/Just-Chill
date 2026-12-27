package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import com.emm.justchill.core.ui.isTextCut
import com.emm.justchill.core.ui.theme.EmmTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val REFUSAL: String = "Esta cuenta tiene movimientos. Bórralos o muévelos antes de eliminarla"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xxhdpi")
class EmmSnackbarFitTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `two sentences are whole`() {
        assertWhole()
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `two sentences are whole at font scale 1_3`() {
        assertWhole()
    }

    @Test
    @Config(fontScale = 2f)
    fun `two sentences are whole at the largest font`() {
        assertWhole()
    }

    @Test
    @Config(fontScale = 2f)
    fun `a message with no end takes at most half the window`() {
        render(REFUSAL.repeat(10))

        val scroller: SemanticsNodeInteraction = composeRule.onNode(hasScrollAction())
        assertTrue(scroller.getUnclippedBoundsInRoot().height <= 400.dp)
    }

    private fun assertWhole() {
        render(REFUSAL)

        composeRule.onNodeWithText(REFUSAL).assertIsDisplayed()
        assertFalse(composeRule.onNodeWithText(REFUSAL).isTextCut())
    }

    private fun render(message: String) {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            val hostState: SnackbarHostState = remember { SnackbarHostState() }
            LaunchedEffect(Unit) { hostState.showEmmSnackbar(message = message, tone = EmmSnackbarTone.Error) }
            EmmTheme {
                Box(modifier = Modifier.fillMaxSize()) {
                    EmmSnackbarHost(hostState = hostState, modifier = Modifier.align(Alignment.BottomCenter))
                }
            }
        }
        composeRule.mainClock.advanceTimeBy(1_000L)
    }
}
