package com.emm.justchill.feature.transaction.split

import android.view.ViewConfiguration
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.feature.transaction.isTextCut
import kotlinx.coroutines.test.advanceTimeBy
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val PAGE_DP: Int = 568
private const val PAGE_OVER_THE_KEYBOARD_DP: Int = 316
private const val TARGET_DP: Float = 48f

internal class SplitWindow(private val composeRule: ComposeContentTestRule) {

    val intents: MutableList<SplitSpendIntent> = mutableListOf()
    var saves: Int = 0
        private set
    var exits: Int = 0
        private set
    var page: SplitSpendPage by mutableStateOf(populatedSplitPage())
    private var heightDp: Int by mutableIntStateOf(PAGE_DP)
    private var isDark: Boolean by mutableStateOf(true)

    fun show(shown: SplitSpendPage = page) {
        page = shown
        composeRule.setContent {
            EmmTheme(isDark = isDark) {
                Box(modifier = Modifier.height(heightDp.dp)) {
                    SplitSpendScreen(
                        state = SplitSpendUiState(page),
                        onIntent = { intents += it },
                        onSave = { saves++ },
                        onBack = { exits++ },
                    )
                }
            }
        }
        composeRule.waitForIdle()
    }

    fun openKeyboard() {
        composeRule.onNode(hasSetTextAction()).performScrollTo().performClick()
        heightDp = PAGE_OVER_THE_KEYBOARD_DP
        composeRule.waitForIdle()
    }

    fun letADoubleTapPass() {
        composeRule.mainClock.advanceTimeBy(ViewConfiguration.getDoubleTapTimeout() + 1L)
        composeRule.waitForIdle()
    }

    fun inBothThemes(check: () -> Unit) {
        listOf(true, false).forEach { dark: Boolean ->
            isDark = dark
            composeRule.waitForIdle()
            check()
        }
    }

    fun assertWhole(text: String) {
        val node: SemanticsNodeInteraction = composeRule.onNodeWithText(text, useUnmergedTree = true)
        node.assertIsDisplayed()
        assertFalse(node.isTextCut(), "$text is cut, dark is $isDark")
        assertInsideThePage(text, node)
    }

    fun assertIsATarget(name: String, control: SemanticsNodeInteraction) {
        val height: Float = control.fetchSemanticsNode().boundsInRoot.height / composeRule.density.density
        assertTrue(height >= TARGET_DP, "$name shows $height dp, dark is $isDark")
        assertInsideThePage(name, control)
    }

    private fun assertInsideThePage(name: String, control: SemanticsNodeInteraction) {
        val drawn: DpRect = control.getBoundsInRoot()
        assertEquals(control.getUnclippedBoundsInRoot(), drawn, "$name is not whole, dark is $isDark")
        assertTrue(drawn.bottom <= heightDp.dp, "$name ends at ${drawn.bottom}, dark is $isDark")
    }
}
