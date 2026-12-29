package com.emm.justchill.core.ui.atoms

import android.view.View
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.emm.justchill.core.ui.theme.EmmTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowDialog
import kotlin.test.Test
import kotlin.test.assertEquals

private const val CONTENT: String = "content"
private const val STATUS_BAR_PX: Int = 72
private const val KEYBOARD_PX: Int = 900
private const val WINDOW_HEIGHT_PX: Float = 1920f

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h640dp-xxhdpi")
class TallSheetTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `the handle of a sheet taller than the screen starts where the status bar ends`() {
        render(contentHeight = 2_000.dp)

        assertEquals(STATUS_BAR_PX.toFloat(), handle().bounds().top)
    }

    @Test
    fun `the keyboard does not push the handle into the status bar`() {
        render(contentHeight = 500.dp, keyboard = KEYBOARD_PX)

        assertEquals(STATUS_BAR_PX.toFloat(), handle().bounds().top)
    }

    @Test
    fun `a short sheet ends at the bottom with no room for the status bar`() {
        render(contentHeight = 200.dp)

        val content: Rect = composeRule.onNodeWithTag(CONTENT).bounds()
        assertEquals(WINDOW_HEIGHT_PX, content.bottom)
        assertEquals(content.top, handle().bounds().bottom)
    }

    private fun handle(): SemanticsNodeInteraction =
        composeRule.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.Dismiss))

    private fun SemanticsNodeInteraction.bounds(): Rect = fetchSemanticsNode().boundsInRoot

    private fun render(contentHeight: Dp, keyboard: Int = 0) {
        composeRule.setContent {
            EmmTheme {
                EmmSheet(onDismissRequest = {}) {
                    Box(modifier = Modifier.testTag(CONTENT).fillMaxWidth().height(contentHeight))
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.runOnUiThread { tellTheInsets(keyboard) }
        composeRule.waitForIdle()
    }

    private fun tellTheInsets(keyboard: Int) {
        val window: View = checkNotNull(ShadowDialog.getLatestDialog().window).decorView
        val insets: WindowInsetsCompat = WindowInsetsCompat.Builder()
            .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, STATUS_BAR_PX, 0, 0))
            .setInsets(WindowInsetsCompat.Type.ime(), Insets.of(0, 0, 0, keyboard))
            .setVisible(WindowInsetsCompat.Type.ime(), keyboard > 0)
            .build()
        val _: WindowInsetsCompat = ViewCompat.dispatchApplyWindowInsets(window, insets)
    }
}
