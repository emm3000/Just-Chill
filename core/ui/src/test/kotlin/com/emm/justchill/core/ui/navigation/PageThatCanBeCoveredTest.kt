package com.emm.justchill.core.ui.navigation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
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

private data object SheetTap : UiIntent

@RunWith(RobolectricTestRunner::class)
class PageThatCanBeCoveredTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private var isCovered: Boolean by mutableStateOf(false)
    private var shortcutsOpened: Int by mutableIntStateOf(0)
    private var isSheetOpen: Boolean by mutableStateOf(false)
    private var isSheetOpenedByTheSameTap: Boolean = false
    private var isWriting: Boolean by mutableStateOf(false)
    private var tapsHeard: Int = 0
    private var dismissals: Int = 0
    private lateinit var onSheetTap: (SheetTap) -> Unit
    private lateinit var openPageOverTheSheet: (() -> Boolean) -> Boolean

    @Before
    fun openThePage() {
        composeRule.setContent {
            EmmTheme {
                PageThatCanBeCovered(isCovered = { isCovered }, shortcutsOpened = { shortcutsOpened }) { ProbePage() }
            }
        }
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
    fun `a sheet with a write in flight is not told to close`() {
        isWriting = true
        openTheSheet()

        composeRule.onNodeWithTag(PAGE).performTouchInput { click() }
        composeRule.waitForIdle()

        assertEquals(0, dismissals)
    }

    @Test
    fun `a page that a shortcut covers keeps its sheet`() {
        openTheSheet()

        composeRule.runOnIdle {
            shortcutsOpened++
            isCovered = true
        }
        composeRule.waitForIdle()

        assertEquals(0, dismissals)
    }

    @Test
    fun `a shortcut that covered nothing does not keep the sheet of a later page`() {
        composeRule.runOnIdle { shortcutsOpened++ }
        openTheSheet()

        composeRule.onNodeWithTag(PAGE).performTouchInput { click() }
        composeRule.waitForIdle()

        assertEquals(1, dismissals)
    }

    @Test
    fun `a page that a sheet opens keeps that sheet, and the next page does not`() {
        openTheSheet()

        composeRule.runOnIdle { openPageOverTheSheet { true.also { isCovered = true } } }
        composeRule.waitForIdle()
        val whileItsPageIsOpen: Int = dismissals
        composeRule.runOnIdle { isCovered = false }
        composeRule.waitForIdle()
        composeRule.runOnIdle { isCovered = true }
        composeRule.waitForIdle()

        assertEquals(listOf(0, 1), listOf(whileItsPageIsOpen, dismissals))
    }

    @Test
    fun `a tap outside a sheet that opened a page does not close it`() {
        openTheSheet()

        composeRule.runOnIdle { openPageOverTheSheet { true.also { isCovered = true } } }
        tapOutsideTheSheet()

        assertEquals(0, dismissals)
    }

    @Test
    fun `a tap outside a sheet closes it once the page that it opened is gone`() {
        openTheSheet()
        composeRule.runOnIdle { openPageOverTheSheet { true.also { isCovered = true } } }
        composeRule.waitForIdle()

        composeRule.runOnIdle { isCovered = false }
        tapOutsideTheSheet()

        assertEquals(1, dismissals)
    }

    @Test
    fun `a tap outside a sheet under a shortcut closes it`() {
        openTheSheet()

        composeRule.runOnIdle {
            shortcutsOpened++
            isCovered = true
        }
        tapOutsideTheSheet()

        assertEquals(1, dismissals)
    }

    @Test
    fun `a page that a sheet could not open does not keep the sheet`() {
        openTheSheet()

        composeRule.runOnIdle { openPageOverTheSheet { false } }
        composeRule.runOnIdle { isCovered = true }
        composeRule.waitForIdle()

        assertEquals(1, dismissals)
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

    private fun tapOutsideTheSheet() {
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Cerrar hoja").performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitForIdle()
    }

    @Composable
    private fun ProbePage() {
        openPageOverTheSheet = rememberPageOpenerOfASheet()
        onSheetTap = rememberTapsWhenResumed { tapsHeard++ }
        Box(Modifier.fillMaxSize()) {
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
