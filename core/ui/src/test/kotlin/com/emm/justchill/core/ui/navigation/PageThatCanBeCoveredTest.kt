package com.emm.justchill.core.ui.navigation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.presentation.mvi.UiIntent
import com.emm.justchill.core.ui.atoms.EmmSheet
import com.emm.justchill.core.ui.theme.EmmTheme
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

private const val PAGE: String = "page"
private const val UNTIL_THE_SHEET_IS_UP_MILLIS: Long = 1_000L

private data object SheetTap : UiIntent

@RunWith(RobolectricTestRunner::class)
class PageThatCanBeCoveredTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private var isCovered: Boolean by mutableStateOf(false)
    private var isSheetOpen: Boolean by mutableStateOf(false)
    private var isSheetOpenedByTheSameTap: Boolean = false
    private var isWriting: Boolean by mutableStateOf(false)
    private var tapsHeard: Int = 0
    private var dismissals: Int = 0
    private lateinit var onSheetTap: (SheetTap) -> Unit

    @Before
    fun openThePage() {
        composeRule.setContent { EmmTheme { PageThatCanBeCovered(isCovered = { isCovered }) { ProbePage() } } }
        composeRule.waitForIdle()
    }

    @Test
    fun `a sheet is told once to close when a tap covers its page`() {
        openTheSheet()

        composeRule.onNodeWithTag(PAGE).performTouchInput { click() }
        composeRule.waitForIdle()

        assertEquals(1, dismissals)
    }

    @Test
    fun `a sheet asked for in the same frame as the page that covers it is told to close`() {
        isSheetOpenedByTheSameTap = true

        composeRule.onNodeWithTag(PAGE).performTouchInput { click() }
        composeRule.waitForIdle()

        assertEquals(1, dismissals)
    }

    @Test
    fun `a finger on the page since before the sheet came up closes it too`() {
        composeRule.onNodeWithTag(PAGE).performTouchInput { down(Offset(x = 10f, y = 10f)) }
        openTheSheet()
        composeRule.mainClock.advanceTimeBy(UNTIL_THE_SHEET_IS_UP_MILLIS)

        composeRule.onNodeWithTag(PAGE).performTouchInput { up() }
        composeRule.waitForIdle()

        assertEquals(1, dismissals)
    }

    @Test
    fun `a sheet with a write in flight is not told to close`() {
        isWriting = true
        openTheSheet()

        composeRule.onNodeWithTag(PAGE).performTouchInput { click() }
        composeRule.waitForIdle()

        assertEquals(0, dismissals)
    }

    @Test
    fun `a page covered with no tap on it keeps its sheet`() {
        openTheSheet()

        cover()

        assertEquals(0, dismissals)
    }

    @Test
    fun `a sheet that work opens on a covered page stays open`() {
        composeRule.onNodeWithTag(PAGE).performTouchInput { click() }
        composeRule.waitForIdle()

        openTheSheet()

        assertEquals(0, dismissals)
    }

    @Test
    fun `a tap on a covered page is dropped before the next frame`() {
        composeRule.runOnIdle {
            isCovered = true
            onSheetTap(SheetTap)
        }

        assertEquals(0, tapsHeard)
    }

    private fun openTheSheet() {
        composeRule.runOnIdle { isSheetOpen = true }
        composeRule.waitForIdle()
    }

    private fun cover() {
        composeRule.runOnIdle { isCovered = true }
        composeRule.waitForIdle()
    }

    @Composable
    private fun ProbePage() {
        onSheetTap = rememberTapsWhenResumed { tapsHeard++ }
        Box(Modifier.fillMaxSize().ignoreDoubleTapAcrossPages { PAGE }) {
            Box(
                Modifier.fillMaxSize().testTag(PAGE).clickable {
                    if (isSheetOpenedByTheSameTap) isSheetOpen = true
                    isCovered = true
                },
            )
        }
        if (isSheetOpen) {
            EmmSheet(
                onDismissRequest = {
                    dismissals++
                    isSheetOpen = false
                },
                isDismissible = !isWriting,
            ) {
                Box(Modifier.fillMaxWidth().height(200.dp))
            }
        }
    }
}
