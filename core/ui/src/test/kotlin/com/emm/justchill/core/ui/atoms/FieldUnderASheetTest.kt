package com.emm.justchill.core.ui.atoms

import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.ui.theme.EmmTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.util.ReflectionHelpers
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

private const val ROW: String = "row"

@RunWith(RobolectricTestRunner::class)
class FieldUnderASheetTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private var isSheetOpen: Boolean by mutableStateOf(false)
    private var keyboardRequests: Int = 0

    @Test
    fun `a sheet that closes leaves a page with nothing to type in`() {
        render()
        val page: View = pageView()
        field().performClick()
        assertTrue(page.onCheckIsTextEditor())

        openSheetOver(page, keyboardOf(page))
        closeSheetOver(page)

        assertFalse(page.onCheckIsTextEditor(), "Android can show the keyboard by itself")
        assertEquals(1, keyboardRequests)
    }

    @Test
    fun `a tap brings the keyboard back after the sheet`() {
        render()
        val page: View = pageView()
        field().performClick()
        openSheetOver(page, keyboardOf(page))
        closeSheetOver(page)

        field().performClick()

        field().assertIsFocused()
        assertEquals(2, keyboardRequests)
    }

    @Test
    fun `a field that asks for the focus under a sheet does not keep it`() {
        isSheetOpen = true
        render()

        field().requestFocus()
        composeRule.waitForIdle()

        field().assertIsNotFocused()
    }

    @Test
    fun `what opened the sheet keeps the focus`() {
        render()
        row().requestFocus()

        isSheetOpen = true
        composeRule.waitForIdle()
        isSheetOpen = false
        composeRule.waitForIdle()

        row().assertIsFocused()
    }

    private fun openSheetOver(page: View, keyboard: InputConnection) {
        isSheetOpen = true
        composeRule.waitForIdle()
        tellTheWindowItsFocus(page, hasFocus = false)
        composeRule.runOnUiThread { keyboard.closeConnection() }
        composeRule.waitForIdle()
    }

    private fun closeSheetOver(page: View) {
        isSheetOpen = false
        composeRule.waitForIdle()
        tellTheWindowItsFocus(page, hasFocus = true)
    }

    private fun tellTheWindowItsFocus(page: View, hasFocus: Boolean) {
        composeRule.runOnUiThread {
            ReflectionHelpers.callInstanceMethod<Unit>(
                page.viewTreeObserver,
                "dispatchOnWindowFocusChange",
                ReflectionHelpers.ClassParameter.from(Boolean::class.javaPrimitiveType, hasFocus),
            )
        }
        composeRule.waitForIdle()
    }

    private fun keyboardOf(page: View): InputConnection =
        assertNotNull(composeRule.runOnUiThread { page.onCreateInputConnection(EditorInfo()) })

    private fun pageView(): View = (field().fetchSemanticsNode().root as ViewRootForTest).view

    private fun field(): SemanticsNodeInteraction = composeRule.onNode(hasSetTextAction())

    private fun row(): SemanticsNodeInteraction = composeRule.onNodeWithTag(ROW)

    private fun render() {
        composeRule.setContent {
            CountKeyboardRequests {
                EmmTheme {
                    Column {
                        Box(modifier = Modifier.testTag(ROW).size(48.dp).focusable())
                        EmmTextField(
                            label = "Nombre",
                            typed = rememberTypedText(recordId = "", startingText = "", onTextChange = {}),
                            isUnderASheet = isSheetOpen,
                        )
                    }
                    if (isSheetOpen) EmmSheet(onDismissRequest = {}) { Text(text = "Parte") }
                }
            }
        }
        composeRule.waitForIdle()
    }

    @OptIn(ExperimentalComposeUiApi::class)
    @Composable
    private fun CountKeyboardRequests(content: @Composable () -> Unit) {
        InterceptPlatformTextInput(
            interceptor = { request, nextHandler ->
                keyboardRequests++
                nextHandler.startInputMethod(request)
            },
            content = content,
        )
    }
}
